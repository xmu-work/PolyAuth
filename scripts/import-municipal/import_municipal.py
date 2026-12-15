#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""市政公司示例数据导入脚本（虚构演示数据）。

从两份 xlsx 读取部门信息与员工信息，生成符合后端加密/签名规范的 MySQL 导入 SQL：

- 组织：111 个节点（总公司 1 + 总公司职能部门 11 + 分公司 9 + 分公司下属部门/项目经理部 90），
  复用已有根节点“总公司”（iam_org.id=1），其余 110 个节点以显式 id 写入 iam_org；
- 员工：10000 名员工（user_no=SG000001~SG010000）写入 iam_user，并绑定到内置「普通员工」角色（EMPLOYEE，id=5）；
- 为「普通员工」角色补授管理后台登录权限（ADMIN_LOGIN）与全部只读菜单权限，使员工账号可直接登录管理后台查看数据（写操作按钮不授予）；
- 字段处理与后端 CryptoComponent 完全一致：
  姓名/电话 AES-256-GCM（v1:Base64(IV||密文||Tag)）加密，HMAC-SHA256 生成检索哈希，
  SignatureSpec.user 规范串 + HMAC-SHA256 生成完整性签名；
- 姓名/电话均按 application.yml 默认密钥加密；默认初始密码 Admin@123（BCrypt）。

依赖：
    pip install openpyxl bcrypt cryptography

用法（在仓库根目录执行）：
    python scripts/import-municipal/import_municipal.py --out import_municipal.sql
    mysql --default-character-set=utf8mb4 -u root -p iam_platform < import_municipal.sql
    # 或生成后直接导入：
    python scripts/import-municipal/import_municipal.py --apply

数据库连接取环境变量（与后端 application.yml 默认值一致）：
    DB_HOST=127.0.0.1  DB_PORT=3306  DB_USERNAME=root  DB_PASSWORD=root  DB_NAME=iam_platform
    MYSQL_BIN=mysql（可指定 mysql 可执行文件路径）
密钥与初始密码也可通过环境变量覆盖：
    AES_KEY / HMAC_KEY / IAM_DEFAULT_PASSWORD
"""
import argparse
import base64
import hashlib
import hmac
import os
import subprocess
import sys
from datetime import datetime
from pathlib import Path

import bcrypt
import openpyxl
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

BASE_DIR = Path(__file__).resolve().parent

AES_KEY = os.environ.get("AES_KEY", "iam-aes-256-key-please-change-in-production")
HMAC_KEY = os.environ.get("HMAC_KEY", "iam-hmac-key-please-change-in-production")
DEFAULT_PASSWORD = os.environ.get("IAM_DEFAULT_PASSWORD", "Admin@123")

MYSQL_BIN = os.environ.get("MYSQL_BIN", "mysql")
DB_HOST = os.environ.get("DB_HOST", "127.0.0.1")
DB_PORT = os.environ.get("DB_PORT", "3306")
DB_USER = os.environ.get("DB_USERNAME", "root")
DB_PASSWORD = os.environ.get("DB_PASSWORD", "root")
DB_NAME = os.environ.get("DB_NAME", "iam_platform")

DEPT_FILE = BASE_DIR / "市政公司部门信息表.xlsx"
EMP_FILE = BASE_DIR / "市政公司员工信息表.xlsx"

ROOT_ID = 1            # 已存在的“总公司”（seed.sql 写入）
FIRST_NEW_ORG_ID = 3   # id=2 已被“信息中心”占用
FIRST_NEW_USER_ID = 3
BATCH = 250

EMPLOYEE_ROLE_ID = 5
# 普通员工角色：登录权限 + 管理后台全部只读菜单（写操作按钮权限不授予）
EMPLOYEE_ROLE_PERMISSIONS = [
    (10000, "ALL"),   # ADMIN_LOGIN
    (10001, "VIEW"),  # MENU_HOME
    (10002, "VIEW"),  # MENU_ORGANIZATION
    (10003, "VIEW"),  # MENU_USER
    (10004, "VIEW"),  # MENU_ROLE
    (10005, "VIEW"),  # MENU_GRANT
    (10006, "VIEW"),  # MENU_PERMISSION
    (10008, "VIEW"),  # MENU_LOG
]


def esc(value):
    if value is None:
        return "NULL"
    s = str(value).replace("\\", "\\\\").replace("'", "\\'")
    return "'" + s + "'"


def aes_encrypt(plain):
    key = hashlib.sha256(AES_KEY.encode("utf-8")).digest()
    iv = os.urandom(12)
    ct = AESGCM(key).encrypt(iv, plain.encode("utf-8"), None)
    return "v1:" + base64.b64encode(iv + ct).decode("ascii")


def hmac_hex(value):
    return hmac.new(HMAC_KEY.encode("utf-8"), value.encode("utf-8"), hashlib.sha256).hexdigest()


def canon(*parts):
    """后端 SignatureSpec 规范串：每段后追加 \\x1f 分隔符。"""
    return "".join(("" if p is None else str(p)) + "\x1f" for p in parts)


def sign_user(uid, user_no, name_enc, phone_enc, org_id, post, status, deleted):
    """与后端 SignatureSpec.user 一致的规范串；每段后追加 \\x1f 分隔符。"""
    parts = ["USER", uid, user_no, name_enc, phone_enc, org_id, post, status, deleted]
    canon = "".join(("" if p is None else str(p)) + "\x1f" for p in parts)
    return hmac_hex(canon)


def load_depts(path):
    wb = openpyxl.load_workbook(path, data_only=True)
    out = []
    for row in wb.active.iter_rows(min_row=2, values_only=True):
        if row is None or all(c is None for c in row):
            continue
        name, mgr, parent = [str(c).strip() if c is not None else None for c in row[:3]]
        out.append((name, mgr, parent))
    return out


def load_emps(path):
    wb = openpyxl.load_workbook(path, data_only=True)
    out = []
    for row in wb.active.iter_rows(min_row=2, values_only=True):
        if row is None or all(c is None for c in row):
            continue
        out.append(tuple(str(c).strip() if c is not None else None for c in row[:6]))
    return out


def mysql_args():
    return [MYSQL_BIN, f"-h{DB_HOST}", f"-P{DB_PORT}", f"-u{DB_USER}",
            "--default-character-set=utf8mb4"]


def mysql_env():
    env = dict(os.environ)
    if DB_PASSWORD:
        env["MYSQL_PWD"] = DB_PASSWORD
    else:
        env.pop("MYSQL_PWD", None)
    return env


def db_query(sql):
    cmd = mysql_args() + ["-N", "-B", "-e", sql, DB_NAME]
    out = subprocess.check_output(cmd, env=mysql_env(), text=True, encoding="utf-8")
    return [line.split("\t") for line in out.strip().splitlines() if line]


def apply_sql(sql_path):
    with open(sql_path, "rb") as f:
        subprocess.run(mysql_args() + [DB_NAME], stdin=f, env=mysql_env(), check=True)


def main():
    parser = argparse.ArgumentParser(description="导入市政公司示例组织与员工数据")
    parser.add_argument("--dept-file", default=str(DEPT_FILE), help="部门信息表 xlsx 路径")
    parser.add_argument("--emp-file", default=str(EMP_FILE), help="员工信息表 xlsx 路径")
    parser.add_argument("--out", default="import_municipal.sql", help="输出 SQL 文件路径")
    parser.add_argument("--apply", action="store_true", help="生成后立即导入数据库")
    args = parser.parse_args()

    depts = load_depts(args.dept_file)
    emps = load_emps(args.emp_file)
    if len(depts) != 111:
        sys.exit(f"ABORT: 部门信息表应有 111 行，实际 {len(depts)}")
    if len(emps) != 10000:
        sys.exit(f"ABORT: 员工信息表应有 10000 行，实际 {len(emps)}")
    dept_map = {d[0]: d for d in depts}

    has_children = {d[2] for d in depts if d[2]}
    hq_depts = [d for d in depts if d[2] == "总公司" and d[0] not in has_children]
    branches = [d for d in depts if d[2] == "总公司" and d[0] in has_children]
    branch_names = [b[0] for b in branches]
    branch_kids_by_branch = {b: [d for d in depts if d[2] == b] for b in branch_names}
    if len(hq_depts) != 11 or len(branches) != 9 or sum(len(v) for v in branch_kids_by_branch.values()) != 90:
        sys.exit("ABORT: 部门层级结构与预期不符")

    # ---- 数据库前置检查：避免重复导入/覆盖已有数据 ----
    if int(db_query("SELECT COUNT(*) FROM iam_user WHERE user_no LIKE 'SG%'")[0][0]) > 0:
        sys.exit("ABORT: 已存在 SG 开头员工账号，拒绝重复导入")
    if int(db_query("SELECT COALESCE(MAX(id),0) FROM iam_org")[0][0]) >= FIRST_NEW_ORG_ID:
        sys.exit(f"ABORT: iam_org 已有 id>={FIRST_NEW_ORG_ID} 的数据，拒绝覆盖")
    if int(db_query("SELECT COALESCE(MAX(id),0) FROM iam_user")[0][0]) >= FIRST_NEW_USER_ID:
        sys.exit(f"ABORT: iam_user 已有 id>={FIRST_NEW_USER_ID} 的数据，拒绝覆盖")
    existing_root = db_query("SELECT org_name FROM iam_org WHERE id=1")
    if not existing_root or existing_root[0][0] != "总公司":
        sys.exit("ABORT: iam_org id=1 不是预期中的“总公司”，请先执行 schema.sql + seed.sql")
    role_row = db_query("SELECT role_code FROM iam_role WHERE id=5")
    if not role_row or role_row[0][0] != "EMPLOYEE":
        sys.exit("ABORT: iam_role id=5 不是预期中的“EMPLOYEE”角色，请先执行 seed.sql")
    existing_codes = {r[0] for r in db_query("SELECT org_code FROM iam_org")}

    # ---- 组织：建树 + 显式 ID ----
    orgs = []
    next_id = FIRST_NEW_ORG_ID
    for idx, (name, mgr, parent) in enumerate(hq_depts):
        code = f"HQ_DEPT_{idx + 1:02d}"
        orgs.append(dict(id=next_id, parent_id=ROOT_ID, ancestors="0,1", code=code,
                         name=name, type="DEPT", level=3, sort_no=idx + 2, mgr=mgr))
        next_id += 1
    branch_org = {}
    for idx, (name, mgr, parent) in enumerate(branches):
        code = f"BR_{idx + 1:02d}"
        o = dict(id=next_id, parent_id=ROOT_ID, ancestors="0,1", code=code,
                 name=name, type="BRANCH", level=2, sort_no=idx + 13, mgr=mgr)
        orgs.append(o)
        branch_org[name] = o
        next_id += 1
    for bname in branch_names:
        b = branch_org[bname]
        dept_seq = proj_seq = 0
        for kid in branch_kids_by_branch[bname]:
            kname = kid[0]
            short = kname[len(bname) + 1:] if kname.startswith(bname + "-") else kname
            if "项目经理部" in short:
                proj_seq += 1
                code = f"{b['code']}_PROJ_{proj_seq:02d}"
                otype, level = "PROJECT", 4
            else:
                dept_seq += 1
                code = f"{b['code']}_DEPT_{dept_seq:02d}"
                otype, level = "DEPT", 3
            orgs.append(dict(id=next_id, parent_id=b["id"], ancestors=f"0,1,{b['id']}",
                             code=code, name=kname, type=otype, level=level,
                             sort_no=dept_seq + proj_seq, mgr=kid[1]))
            next_id += 1
    if len(orgs) != 110 or next_id != 113:
        sys.exit("ABORT: 生成的组织节点数量异常")
    if any(o["code"] in existing_codes for o in orgs):
        sys.exit("ABORT: 组织编码与已有数据冲突")

    org_id_by_name = {o["name"]: o["id"] for o in orgs}
    org_id_by_name["总公司"] = ROOT_ID

    # ---- 员工 -> 组织映射 ----
    hq_dept_names = {d[0] for d in hq_depts}
    org_of_emp = {}
    for e in emps:
        name, uno, branch, dept, post, phone = e
        if branch == "总公司":
            if dept not in hq_dept_names:
                sys.exit(f"ABORT: 无法映射员工 {uno} 的部门 {dept}")
            org_of_emp[uno] = org_id_by_name[dept]
        elif dept == branch:
            org_of_emp[uno] = org_id_by_name[branch]
        else:
            full = f"{branch}-{dept}"
            if full not in org_id_by_name:
                sys.exit(f"ABORT: 无法映射员工 {uno} 的部门 {full}")
            org_of_emp[uno] = org_id_by_name[full]

    # ---- 部门经理 -> leader_user_id ----
    emp_by_org = {}
    emp_by_name = {}
    for idx, e in enumerate(emps):
        uid = FIRST_NEW_USER_ID + idx
        emp_by_org.setdefault(org_of_emp[e[1]], []).append((e, uid))
        emp_by_name.setdefault(e[0], []).append((e, uid))

    def resolve_leader(org_name, mgr):
        cands = [uid for (e, uid) in emp_by_org.get(org_id_by_name[org_name], []) if e[0] == mgr]
        if len(cands) == 1:
            return cands[0]
        if len(cands) == 0:
            cands = [uid for (e, uid) in emp_by_name.get(mgr, [])]
            if len(cands) == 1:
                return cands[0]
        raise AssertionError(f"无法唯一确定负责人: org={org_name} mgr={mgr} cands={cands}")

    leader_updates = {ROOT_ID: resolve_leader("总公司", dept_map["总公司"][1])}
    for o in orgs:
        leader_updates[o["id"]] = resolve_leader(o["name"], o["mgr"])

    # ---- 员工字段加密 / 哈希 / 签名 ----
    pwd_hash = bcrypt.hashpw(DEFAULT_PASSWORD.encode("utf-8"), bcrypt.gensalt(rounds=12)).decode("ascii")
    user_rows = []
    for idx, e in enumerate(emps):
        name, uno, branch, dept, post, phone = e
        uid = FIRST_NEW_USER_ID + idx
        org_id = org_of_emp[uno]
        name_enc = aes_encrypt(name)
        phone_enc = aes_encrypt(phone)
        sig = sign_user(uid, uno, name_enc, phone_enc, org_id, post, "NORMAL", 0)
        user_rows.append(dict(id=uid, user_no=uno, password_hash=pwd_hash,
                              name_enc=name_enc, name_hash=hmac_hex(name),
                              phone_enc=phone_enc, phone_hash=hmac_hex(phone),
                              org_id=org_id, post=post, account_status="NORMAL",
                              is_deleted=0, signature=sig))

    # ---- 生成 SQL ----
    now = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    now_iso = now.replace(" ", "T")
    lines = ["SET NAMES utf8mb4;", "START TRANSACTION;"]
    col_org = ("(id, parent_id, ancestors, org_code, org_name, org_type, org_level, "
               "leader_user_id, sort_no, status, is_deleted, created_at, updated_at, version)")
    org_vals = []
    for o in orgs:
        org_vals.append("(" + ",".join([
            str(o["id"]), str(o["parent_id"]), esc(o["ancestors"]), esc(o["code"]),
            esc(o["name"]), esc(o["type"]), str(o["level"]), str(leader_updates[o["id"]]),
            str(o["sort_no"]), "'ACTIVE'", "0", esc(now), esc(now), "0"]) + ")")
    lines.append(f"INSERT INTO iam_org {col_org} VALUES\n" + ",\n".join(org_vals) + ";")
    lines.append(f"UPDATE iam_org SET leader_user_id = {leader_updates[ROOT_ID]}, "
                 f"updated_at = {esc(now)} WHERE id = {ROOT_ID};")

    col_user = ("(id, user_no, password_hash, name_enc, name_hash, phone_enc, phone_hash, "
                "org_id, post, account_status, is_deleted, signature, created_at, updated_at, version)")

    def user_tuple(u):
        return "(" + ",".join([
            str(u["id"]), esc(u["user_no"]), esc(u["password_hash"]), esc(u["name_enc"]),
            esc(u["name_hash"]), esc(u["phone_enc"]), esc(u["phone_hash"]), str(u["org_id"]),
            esc(u["post"]), esc(u["account_status"]), str(u["is_deleted"]),
            esc(u["signature"]), esc(now), esc(now), "0"]) + ")"

    for i in range(0, len(user_rows), BATCH):
        chunk = user_rows[i:i + BATCH]
        lines.append(f"INSERT INTO iam_user {col_user} VALUES\n" + ",\n".join(user_tuple(u) for u in chunk) + ";")

    # ---- 普通员工角色：补授登录与只读菜单权限 ----
    existing_rp = {(int(r[0]), int(r[1])) for r in db_query(
        "SELECT role_id, permission_id FROM iam_role_permission")}
    rp_vals = []
    for pid, action in EMPLOYEE_ROLE_PERMISSIONS:
        if (EMPLOYEE_ROLE_ID, pid) in existing_rp:
            continue
        sig = hmac_hex(canon("ROLE_PERMISSION", EMPLOYEE_ROLE_ID, pid, action))
        rp_vals.append(f"({EMPLOYEE_ROLE_ID},{pid},{esc(action)},{esc(sig)},1,{esc(now)})")
    if rp_vals:
        lines.append(
            "INSERT INTO iam_role_permission (role_id, permission_id, allowed_action, signature, created_by, created_at) VALUES\n"
            + ",\n".join(rp_vals) + ";")

    # ---- 将全部员工绑定到普通员工角色 ----
    ur_vals = []
    for idx in range(len(user_rows)):
        uid = FIRST_NEW_USER_ID + idx
        sig = hmac_hex(canon("USER_ROLE", uid, EMPLOYEE_ROLE_ID, "ACTIVE", now_iso, None))
        ur_vals.append(
            f"({uid},{EMPLOYEE_ROLE_ID},{esc(now)},NULL,1,{esc('示例数据登录授权')},'ACTIVE',{esc(sig)},{esc(now)},{esc(now)},0)")
    for i in range(0, len(ur_vals), BATCH):
        chunk = ur_vals[i:i + BATCH]
        lines.append(
            "INSERT INTO iam_user_role (user_id, role_id, effective_time, expire_time, grant_by, grant_reason, status, signature, created_at, updated_at, version) VALUES\n"
            + ",\n".join(chunk) + ";")
    lines.append("COMMIT;")

    out_path = Path(args.out)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    with open(out_path, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")

    print(f"已生成 SQL: {out_path}（{out_path.stat().st_size} 字节）")
    print(f"组织 {len(orgs)} 个（+ 复用根节点 1 个，原有“信息中心”保留）；员工 {len(user_rows)} 名")
    print(f"初始密码: {DEFAULT_PASSWORD}；负责人已关联 {len(leader_updates)} 个组织")
    print(f"员工角色: EMPLOYEE(id={EMPLOYEE_ROLE_ID}) 已授予登录与只读菜单权限，并绑定全部员工")

    if args.apply:
        apply_sql(out_path)
        print("已导入数据库")


if __name__ == "__main__":
    main()
