"""Build the A4-landscape PDF with a Chinese academic-style TOC.

Asciidoctor's HTML TOC has no page numbers, so this script:
1. renders the body PDF without the built-in TOC;
2. locates every level-1/2/3 heading in the body PDF;
3. renders a TOC HTML/PDF with 黑体/宋体, 1.5 line spacing, indents,
   dotted leaders and right-aligned page numbers;
4. merges cover + TOC + body and writes the final PDF.

Run with the Anaconda Python that has PyMuPDF installed:
    "C:/Users/27871/anaconda3/python.exe" docs/diagram-src/build_pdf_with_toc.py
"""
from __future__ import annotations

import html
import re
import shutil
import subprocess
from pathlib import Path

import fitz

ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / "docs"
ADOC = DOCS / "02_详细设计说明书.adoc"
FINAL = DOCS / "02_详细设计说明书_A4_压缩定稿.pdf"
EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
NPX = shutil.which("npx.cmd") or shutil.which("npx") or "npx.cmd"


def run(command: list[str]) -> None:
    result = subprocess.run(command, cwd=ROOT, capture_output=True, text=True)
    if result.returncode != 0:
        raise SystemExit(
            f"command failed ({result.returncode}): {' '.join(command)}\n"
            f"{result.stdout}\n{result.stderr}"
        )


def render_body() -> Path:
    body_html = DOCS / "_body.html"
    body_pdf = DOCS / "_body.pdf"
    for path in (body_html, body_pdf):
        path.unlink(missing_ok=True)
    run([
        NPX, "--yes", "@asciidoctor/cli", "-a", "toc!",
        "-a", "linkcss", "-o", str(body_html), str(ADOC),
    ])
    run([
        EDGE, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
        f"--print-to-pdf={body_pdf}", body_html.as_uri(),
    ])
    return body_pdf


def headings() -> list[tuple[int, str]]:
    result: list[tuple[int, str]] = []
    for line in ADOC.read_text(encoding="utf-8").splitlines():
        match = re.match(r"^(={2,4})\s+(.+?)\s*$", line)
        if not match:
            continue
        level = len(match.group(1)) - 1  # == -> 1, === -> 2, ==== -> 3
        title = match.group(2).strip()
        if title in {"摘要", "Abstract"}:
            continue
        if level <= 3:
            result.append((level, title))
    return result


def normalize(value: str) -> str:
    return re.sub(r"\s+", "", value)


def locate(body: fitz.Document, items: list[tuple[int, str]]) -> list[int]:
    pages = [normalize(body[i].get_text("text")) for i in range(len(body))]
    result: list[int] = []
    cursor = 1  # skip the cover page
    for _level, title in items:
        needle = normalize(title)
        found = None
        for index in range(cursor, len(pages)):
            if needle and needle in pages[index]:
                found = index + 1  # 1-based body page
                cursor = index
                break
        if found is None:
            # Retry without the leading numbering, then globally.
            plain = normalize(re.sub(r"^[\dA-Za-z.\s、]+", "", title))
            for index in range(len(pages)):
                if plain and plain in pages[index]:
                    found = index + 1
                    break
        result.append(found or (result[-1] if result else 1))
    return result


def toc_html(items: list[tuple[int, str]], pages: list[int]) -> str:
    rows: list[str] = []
    for (level, title), page in zip(items, pages):
        rows.append(
            f'<div class="toc-row level-{level}">'
            f'<span class="toc-title">{html.escape(title)}</span>'
            f'<span class="toc-dots"></span>'
            f'<span class="toc-page">{page}</span>'
            f"</div>"
        )
    return f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8">
<style>
@page {{ size: A4 landscape; margin: 14mm 16mm; }}
html, body {{ margin: 0; padding: 0; }}
body {{
  font-family: "SimSun", "宋体", serif;
  font-size: 12pt;
  line-height: 1.5;
  color: #000;
}}
.toc-heading {{
  font-family: "SimHei", "黑体", sans-serif;
  font-size: 16pt;
  font-weight: 700;
  text-align: center;
  margin: 0 0 24pt 0;
  letter-spacing: 2pt;
}}
.toc-row {{
  display: flex;
  align-items: baseline;
  width: 100%;
  box-sizing: border-box;
  line-height: 1.5;
  margin: 0;
}}
.toc-row.level-1 {{
  font-family: "SimHei", "黑体", sans-serif;
  font-size: 12pt;
  margin-top: 2pt;
}}
.toc-row.level-2 {{
  font-family: "SimSun", "宋体", serif;
  font-size: 12pt;
  padding-left: 24pt; /* 2 characters at 12pt */
}}
.toc-row.level-3 {{
  font-family: "SimSun", "宋体", serif;
  font-size: 12pt;
  padding-left: 48pt; /* 4 characters at 12pt */
}}
.toc-title {{ flex: 0 1 auto; }}
.toc-dots {{
  flex: 1 1 auto;
  margin: 0 5pt 4pt 5pt;
  border-bottom: 1px dotted #000;
  min-width: 12pt;
}}
.toc-page {{
  flex: 0 0 3.5em;
  text-align: right;
}}
</style></head><body>
<div class="toc-heading">目录</div>
{''.join(rows)}
</body></html>"""


def render_toc(items: list[tuple[int, str]], pages: list[int], path: Path) -> int:
    html_path = DOCS / "_toc.html"
    html_path.write_text(toc_html(items, pages), encoding="utf-8")
    path.unlink(missing_ok=True)
    run([
        EDGE, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
        f"--print-to-pdf={path}", html_path.as_uri(),
    ])
    with fitz.open(path) as doc:
        return len(doc)


def main() -> None:
    body_path = render_body()
    body = fitz.open(body_path)
    items = headings()
    body_pages = locate(body, items)

    # Probe the TOC page count, then use it to offset body pages.
    toc_pages = 0
    for _ in range(3):
        probe = DOCS / "_toc_probe.pdf"
        count = render_toc(items, [p + toc_pages for p in body_pages], probe)
        if count == toc_pages:
            break
        toc_pages = count
    # Final TOC with stable page numbers.
    toc_path = DOCS / "_toc.pdf"
    render_toc(items, [p + toc_pages for p in body_pages], toc_path)
    toc = fitz.open(toc_path)
    if len(toc) != toc_pages:
        raise SystemExit(f"TOC page count changed: {len(toc)} != {toc_pages}")

    # Body pages 1..front_end are cover + 摘要 + Abstract; the first TOC
    # heading (版本变更记录) starts at front_end + 1.
    front_end = max(1, body_pages[0] - 1) if body_pages else 1
    out = fitz.open()
    out.insert_pdf(body, from_page=0, to_page=0)              # cover
    if front_end > 1:
        out.insert_pdf(body, from_page=1, to_page=front_end - 1)  # 摘要/Abstract
    out.insert_pdf(toc)                                       # TOC
    if len(body) > front_end:
        out.insert_pdf(body, from_page=front_end, to_page=len(body) - 1)
    out.set_metadata({
        "title": "统一应用软件权限管理系统 详细设计说明书",
        "author": "统一应用软件权限管理系统项目组",
        "subject": "RBAC 统一身份与权限平台详细设计",
        "creator": "Asciidoctor + PyMuPDF",
    })
    out.save(FINAL, garbage=3, deflate=True)
    out.close()
    body.close()
    toc.close()
    print(f"wrote {FINAL} ({len(fitz.open(FINAL))} pages, TOC {toc_pages} pages)")
    for path in (DOCS / "_body.html", DOCS / "_body.pdf", DOCS / "_toc.html",
                 DOCS / "_toc.pdf", DOCS / "_toc_probe.pdf"):
        path.unlink(missing_ok=True)


if __name__ == "__main__":
    main()
