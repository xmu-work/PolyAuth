"""生成 PolyAuth 单后端模块（共享 API/端口 + 双 Service 实现）包图。"""
from __future__ import annotations

import argparse
import subprocess
from pathlib import Path
from xml.sax.saxutils import escape

from svglib import Svg


ROOT = Path(__file__).resolve().parents[2]
SCRIPT_DIR = Path(__file__).resolve().parent
OUT = ROOT / "docs" / "unused_assets"
SVG_PATH = OUT / "包图_双后端.svg"
PNG_PATH = OUT / "包图_双后端.png"
RENDER_SH = SCRIPT_DIR / "render.sh"


def package_parts(
    svg: Svg,
    x: int,
    y: int,
    width: int,
    height: int,
    name: str,
    children: list[str],
    color: str,
) -> dict[str, int]:
    """绘制 UML 包框（左上标签 tab + 主体矩形），返回各边几何坐标。"""
    tab_height = 34
    tab_width = min(300, max(136, len(name) * 11 + 36))
    svg.raw(
        f'<path d="M{x},{y} H{x + tab_width - 12} '
        f'Q{x + tab_width},{y} {x + tab_width},{y + 12} '
        f'V{y + tab_height} H{x} Z" '
        f'fill="{color}" stroke="#29445f" stroke-width="1.7"/>'
    )
    svg.raw(
        f'<rect x="{x}" y="{y + tab_height}" width="{width}" '
        f'height="{height - tab_height}" rx="6" fill="#ffffff" '
        f'stroke="#29445f" stroke-width="1.7"/>'
    )
    svg.text(
        x + tab_width / 2,
        y + 23,
        name,
        15.5,
        "#172033",
        weight="bold",
        bg=False,
    )
    start_y = y + tab_height + 16
    row_height = 28
    row_step = 36
    for index, child in enumerate(children):
        rect_y = start_y + index * row_step
        svg.raw(
            f'<rect x="{x + 18}" y="{rect_y}" width="{width - 36}" '
            f'height="{row_height}" rx="4" fill="#f7fafc" '
            f'stroke="#d5dee8" stroke-width="1"/>'
        )
        svg.raw(
            f'<text x="{x + 30}" y="{rect_y + 19}" font-size="13.5" '
            f'fill="#25384d">{escape(child)}</text>'
        )
    return {
        "left": x,
        "right": x + width,
        "cx": x + width // 2,
        "top": y,
        "body_top": y + tab_height,
        "bottom": y + height,
        "body_mid_y": y + tab_height + (height - tab_height) // 2,
    }


def dependency(
    svg: Svg,
    points: list[tuple[int, int]],
    labels: list[tuple[int, int, str, str]],
) -> None:
    """绘制 UML 依赖：虚线 + 开放箭头。"""
    path = "M" + " L".join(f"{x},{y}" for x, y in points)
    svg.raw(
        f'<path d="{path}" fill="none" stroke="#5b6f86" stroke-width="1.9" '
        f'stroke-dasharray="8,5" marker-end="url(#package-arrow)"/>'
    )
    for lx, ly, text, anchor in labels:
        svg.text(lx, ly, text, 13, "#45586d", anchor=anchor, bg=False)


def build_svg() -> None:
    width, height = 1600, 980
    svg = Svg(width, height, "PolyAuth 后端包图（单模块、双 Service 实现）")
    svg.raw(
        "<defs>"
        '<marker id="package-arrow" markerWidth="14" markerHeight="14" '
        'refX="11" refY="7" orient="auto" markerUnits="userSpaceOnUse">'
        '<path d="M2,2 L11,7 L2,12" fill="none" stroke="#5b6f86" '
        'stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></marker>'
        "</defs>"
    )

    svg.text(
        width / 2,
        48,
        "PolyAuth 后端：单 Spring Boot 模块，共享 api / service.port / infrastructure，双 Service 实现",
        18,
        "#1f4e8c",
        weight="bold",
    )
    svg.text(
        width / 2,
        78,
        "启动时通过 app.backend-strategy=structured|ddd 选择 service.structured 或 service.ddd",
        13.5,
        "#526579",
    )

    api = package_parts(
        svg,
        180,
        116,
        1240,
        132,
        "api（共享 HTTP 层）",
        [
            "admin / identity / openapi：Controller、入站 DTO、出站 VO、参数校验与统一响应 Result",
            "shared：AuthInterceptor、OpenApiAuthInterceptor、IdempotencyFilter、RequestIdFilter、GlobalExceptionHandler",
        ],
        "#dceaf8",
    )
    port = package_parts(
        svg,
        180,
        286,
        1240,
        126,
        "service.port（共享用例契约）",
        [
            "各业务模块的 UseCase 接口、Command、Result 与分页模型",
            "Controller 只依赖端口；两套 Service 实现不得互相调用",
        ],
        "#e8f1fc",
    )
    structured = package_parts(
        svg,
        180,
        450,
        590,
        286,
        "service.structured（事务脚本实现）",
        [
            "account / auth / organization：账号、认证与组织过程",
            "role / permission / api / system：角色、权限、接口与系统",
            "decision / identity / log / openapi：判定、统一身份与审计",
            "expiration / idempotency：到期清理与幂等控制",
        ],
        "#d9ecdf",
    )
    ddd = package_parts(
        svg,
        830,
        450,
        590,
        286,
        "service.ddd（DDD 实现）",
        [
            "application：应用服务、Command / Result 编排与事务入口",
            "domain：聚合、领域服务、领域仓储端口与不变量",
            "adapter：领域对象到共享端口的适配器",
            "application 不依赖 JPA Entity、Spring Data Repository 或 infrastructure",
        ],
        "#f1e8fb",
    )
    infra = package_parts(
        svg,
        180,
        780,
        1240,
        148,
        "infrastructure（共享基础设施）",
        [
            "persistence：按策略只装载一套 Entity/Repository（structured 或 ddd），含 Mapper 与多继承边",
            "cache / crypto / logging / scheduling / security：Redis、加解密、切面日志、到期扫描与 JWT",
        ],
        "#f8eddc",
    )

    dependency(svg, [(api["cx"], api["bottom"]), (port["cx"], port["top"])],
               [(api["cx"] + 14, (api["bottom"] + port["top"]) // 2, "调用 UseCase", "start")])
    dependency(svg, [(port["cx"] - 220, port["bottom"]), (structured["cx"], structured["top"])],
               [(port["cx"] - 230, (port["bottom"] + structured["top"]) // 2, "实现", "end")])
    dependency(svg, [(port["cx"] + 220, port["bottom"]), (ddd["cx"], ddd["top"])],
               [(port["cx"] + 230, (port["bottom"] + ddd["top"]) // 2, "实现", "start")])
    dependency(svg, [(structured["cx"], structured["bottom"]), (structured["cx"], infra["top"])],
               [(structured["cx"] + 14, (structured["bottom"] + infra["top"]) // 2, "依赖", "start")])
    dependency(svg, [(ddd["cx"], ddd["bottom"]), (ddd["cx"], infra["top"])],
               [(ddd["cx"] + 14, (ddd["bottom"] + infra["top"]) // 2, "依赖", "start")])

    svg.text(
        120,
        962,
        "约束：api → service.port；structured/ddd → service.port + infrastructure；infrastructure 不依赖 api，也不决定策略；"
        "两套实现共享 OpenAPI 契约、数据库表结构与黑盒契约测试。",
        13,
        "#25384d",
        anchor="start",
        bg=False,
    )

    OUT.mkdir(parents=True, exist_ok=True)
    svg.save(SVG_PATH)
    print(f"generated {SVG_PATH.relative_to(ROOT)}")


def render_png() -> None:
    if RENDER_SH.exists():
        subprocess.run(["zsh", str(RENDER_SH), str(SVG_PATH), str(PNG_PATH)], check=False)


def main() -> None:
    parser = argparse.ArgumentParser(description="生成 PolyAuth 后端包图 SVG/PNG")
    parser.add_argument("--svg-only", action="store_true", help="仅生成 SVG，不导出 PNG")
    args = parser.parse_args()
    build_svg()
    if not args.svg_only:
        render_png()


if __name__ == "__main__":
    main()
