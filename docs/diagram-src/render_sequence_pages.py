"""按结构化/面向对象成对渲染顺序图 SVG 与 PNG。

用法：``python docs/diagram-src/render_sequence_pages.py``。
几何检查由 ``DrawioSequence.to_canvas`` 负责；PNG 使用本机 Edge/Chrome。
"""
from __future__ import annotations

from pathlib import Path

import build_drawio_uml as catalog
from uml_render import sequence_svg, svg_to_png

OUT = Path(__file__).resolve().parents[1] / "unused_assets"

PAGES = (
    ("oop_login_sequence", "顺序图_面向对象后端_登录"),
    ("oop_role_permission_sequence", "顺序图_面向对象后端_角色权限授予"),
)


def main() -> None:
    for function_name, file_stem in PAGES:
        sequence = getattr(catalog, function_name)()
        svg_path = OUT / f"{file_stem}.svg"
        png_path = OUT / f"{file_stem}.png"
        svg_path.write_text(sequence_svg(sequence), encoding="utf-8")
        if not svg_to_png(svg_path, png_path):
            raise SystemExit(f"PNG 渲染失败: {file_stem}")
        print(f"generated {svg_path.relative_to(OUT.parent)} and PNG")


if __name__ == "__main__":
    main()
