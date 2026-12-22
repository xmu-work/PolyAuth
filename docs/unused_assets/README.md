# 图片/SVG 资源归档

本目录集中存放 `docs/` 的全部图片、SVG 与 UML 源文件（包括原先 `docs/概要设计图/` 下的 12 个概要设计 SVG），避免图片散落在文档根目录。

文档中的引用路径已同步更新：
- `01_需求规格说明书.adoc`、`03_数据库设计.adoc`、`05_ER图实体说明.adoc`、`07_概要设计说明书.html` → `unused_assets/ER图.png`
- `02_详细设计说明书.adoc` → `:imagesdir: unused_assets`（引用 `详设_*.png`）
- `结构化与面向对象后端对比.md` → `unused_assets/类图_*.png`、`顺序图_*.png`、`包图_双后端.png`、`RBAC_UML.drawio`
- `07_概要设计说明书.html` → `unused_assets/fig*.svg`

图片生成脚本（`docs/diagram-src/`、`docs/tools/render_previews.py`）的输出目录也已指向本目录。

三模型对比分析文档 `12_问题整合与三模型对比分析.md` 新增/复用的 UML：
- 新增 `三模型对比_类图_Fullpower_权限查询.png/.svg`、`三模型对比_顺序图_结构化_权限查询.png/.svg`、`三模型对比_顺序图_DDD_权限查询.png/.svg`、`三模型对比_顺序图_Fullpower_权限查询.png/.svg`，均由 `docs/diagram-src/model_comparison_diagrams.py` 生成。
- 复用 `类图_结构化后端_权限决策.png`、`类图_面向对象后端_权限决策.png`、`顺序图_结构化后端_角色权限授予.png`、`顺序图_面向对象后端_角色权限授予.png`、`详设_时序_M04_授予正常.png`、`详设_时序_M04_互斥异常.png`。
