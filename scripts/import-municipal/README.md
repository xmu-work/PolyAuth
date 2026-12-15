# 市政公司示例数据导入

将两份 xlsx 中的虚构示例数据导入 `iam_platform` 数据库：

| 文件 | 内容 |
| --- | --- |
| `市政公司部门信息表.xlsx` | 111 个组织节点（总公司、总公司职能部门 11 个、分公司 9 个、分公司下属部门与项目经理部 90 个），含部门经理与上级部门 |
| `市政公司员工信息表.xlsx` | 10000 名员工（账号 `SG000001`~`SG010000`），含姓名、分公司、部门、岗位、电话号码 |
| `import_municipal.py` | 读取 xlsx 生成加密、带签名的 MySQL 导入 SQL |

> 以上数据均为虚构演示数据，仅用于需求验证与规模演示。

## 前置条件

1. 已按根目录 README 初始化数据库（`schema.sql` + `seed.sql`，库内需已存在 `iam_org.id=1` 的“总公司”）。
2. 安装 Python 依赖：

   ```bash
   pip install openpyxl bcrypt cryptography
   ```

3. 本机可执行 `mysql` 客户端（可通过 `MYSQL_BIN` 指定完整路径）。

## 使用方式

在仓库根目录执行：

```bash
# 生成导入 SQL（默认输出到当前目录 import_municipal.sql）
python scripts/import-municipal/import_municipal.py --out import_municipal.sql

# 导入数据库
mysql --default-character-set=utf8mb4 -u root -p iam_platform < import_municipal.sql
```

也可以生成后直接导入：

```bash
python scripts/import-municipal/import_municipal.py --apply
```

数据库连接通过环境变量配置（默认与后端 `application.yml` 一致）：

| 变量 | 默认值 |
| --- | --- |
| `DB_HOST` | `127.0.0.1` |
| `DB_PORT` | `3306` |
| `DB_USERNAME` | `root` |
| `DB_PASSWORD` | `root` |
| `DB_NAME` | `iam_platform` |
| `MYSQL_BIN` | `mysql` |

## 字段处理规则

- `user_no` = 用户名，`post` = 岗位，`account_status` = `NORMAL`。
- 姓名、电话使用与后端 `CryptoComponent` 一致的算法：
  - AES-256-GCM 加密（密钥为 `SHA-256(AES_KEY)`，密文格式 `v1:Base64(IV‖密文‖Tag)`）；
  - HMAC-SHA256 生成 `name_hash` / `phone_hash` 供检索；
  - 按 `SignatureSpec.user` 规范串计算 `signature`，确保后端签名校验通过。
- 组织归属：
  - 总公司员工 → 总公司下属部门（如“公司领导”“综合办公室”）；
  - 分公司机关人员（部门 = 分公司名）→ 分公司节点本身；
  - 其他分公司员工 → 「分公司-部门」节点（如 `道路工程分公司-第一项目经理部`）。
- 部门负责人 `leader_user_id` 优先按“同组织内同名员工”匹配，找不到时退回全局唯一同名员工。
- 初始密码为 `Admin@123`（BCrypt）。
- 全部员工自动绑定内置「普通员工」角色（EMPLOYEE，id=5）；脚本会为该角色补授管理后台登录权限
  `ADMIN_LOGIN` 与全部只读菜单权限（首页/组织/用户/角色/授权/功能权限/日志审计），并写入对应的
  HMAC 签名。员工登录后可在管理后台只读浏览数据，不显示新建、编辑、授权、封存等写操作按钮。

## 环境变量覆盖

若部署环境修改了默认密钥或初始密码，请通过环境变量覆盖后再运行脚本：

- `AES_KEY`（默认 `iam-aes-256-key-please-change-in-production`）
- `HMAC_KEY`（默认 `iam-hmac-key-please-change-in-production`）
- `IAM_DEFAULT_PASSWORD`（默认 `Admin@123`）

## 幂等与安全检查

脚本执行前会检查数据库：若已存在 `SG%` 账号、或 `iam_org` / `iam_user` 已有超出初始种子数据的记录，会直接中止，避免重复导入或覆盖现有数据。
