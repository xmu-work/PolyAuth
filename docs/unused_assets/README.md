# 图片/SVG 资源归档

本目录集中存放 `docs/` 的全部图片、SVG 与 UML 源文件（包括原先 `docs/概要设计图/` 下的 12 个概要设计 SVG），避免图片散落在文档根目录。

文档中的引用路径已同步更新：
- `01_需求规格说明书.adoc`、`03_数据库设计.adoc`、`05_ER图实体说明.adoc`、`07_概要设计说明书.html` → `unused_assets/ER图.png`
- `02_详细设计说明书.adoc` → `:imagesdir: unused_assets`（引用 `详设_*.png`）
- `结构化与面向对象后端对比.md` → `unused_assets/类图_*.png`、`顺序图_*.png`、`包图_双后端.png`、`RBAC_UML.drawio`
- `07_概要设计说明书.html` → `unused_assets/fig*.svg`

图片生成脚本（`docs/diagram-src/`、`docs/tools/render_previews.py`）的输出目录也已指向本目录。
