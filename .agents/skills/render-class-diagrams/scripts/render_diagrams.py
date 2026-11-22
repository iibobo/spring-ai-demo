#!/usr/bin/env python3
"""Render Markdown class diagrams as a portable offline HTML viewer (Python 3.9+)."""
import argparse
import html
import json
from pathlib import Path
import re
import shutil
from urllib.parse import quote

SKILL_ROOT = Path(__file__).resolve().parents[1]
ASSETS = SKILL_ROOT / 'assets'
RUNTIME_FILES = ('mermaid-12.3.0.min.js', 'class-diagram-layout.js', 'mermaid-LICENSE')


def extract_diagrams(markdown):
    diagrams = []
    for match in re.finditer(r'^```mermaid[^\S\n]*\n(.*?)\n```[ \t]*$', markdown, re.M | re.S):
        source = match[1]
        if not re.match(r'\s*classDiagram\b', source):
            continue
        headings = re.findall(r'^#{1,6}[ \t]+(.+?)\s*$', markdown[:match.start()], re.M)
        title = headings[-1] if headings else f'类图 {len(diagrams) + 1}'
        for line in source.splitlines():
            if re.match(r'^\s*[\w$]+\s+(?:<\|--|<\|\.\.|\.\.>|-->|o--|\*--|--\*|--o)', line):
                if not re.search(r':\s*\S', line):
                    raise ValueError(f'{title}: relationship needs a label: {line.strip()}')
        diagrams.append({'title': title, 'source': source})
    if not diagrams:
        raise ValueError('No fenced Mermaid classDiagram blocks found.')
    return diagrams


def replace_once(pattern, replacement, content):
    result, count = re.subn(pattern, lambda _: replacement, content, count=1, flags=re.S)
    if count != 1:
        raise ValueError(f'Template structure changed; expected pattern: {pattern}')
    return result


def generate(source, output, title=None, subtitle='类与接口关系图 · 主要职责与核心方法', overwrite=False):
    source, output = Path(source).resolve(), Path(output).resolve()
    if output.is_relative_to(SKILL_ROOT):
        raise ValueError('Output must be outside the skill directory.')
    if output == source:
        raise ValueError('HTML output must differ from Markdown source.')
    resource_dir = output.with_name(output.stem + '.assets')
    if not overwrite and (output.exists() or resource_dir.exists()):
        raise ValueError(f'Output or resources already exist: {output}; use --overwrite.')
    required = ('viewer.html',) + RUNTIME_FILES
    for name in required:
        if not (ASSETS / name).is_file():
            raise ValueError(f'Skill package is incomplete: missing assets/{name}')
    markdown = source.read_text(encoding='utf-8')
    diagrams = extract_diagrams(markdown)
    if not title:
        match = re.search(r'^#[ \t]+(.+?)\s*$', markdown, re.M)
        title = match[1] if match else source.stem
    content = (ASSETS / 'viewer.html').read_text(encoding='utf-8')
    content = replace_once(r'<title>.*?</title>', '<title>' + html.escape(title) + '</title>', content)
    resource_url = quote(resource_dir.name, safe='')
    link = html.escape(resource_url + '/source.md', quote=True)
    header = f'<div class="header-copy"><h1>{html.escape(title)}</h1><p>{html.escape(subtitle)} <a href="{link}">阅读完整指南</a></p></div>'
    content = replace_once(r'<div class="header-copy">.*?</div>', header, content)
    data = json.dumps(diagrams, ensure_ascii=False).replace('<', '\\u003c')
    content = replace_once(r'<script id="diagram-data" type="application/json">.*?</script>',
                           '<script id="diagram-data" type="application/json">' + data + '</script>', content)
    for name in RUNTIME_FILES[:2]:
        original = f'src="{name}"'
        if content.count(original) != 1:
            raise ValueError(f'Template must reference {name} exactly once.')
        content = content.replace(original, 'src="' + resource_url + '/' + name + '"')
    output.parent.mkdir(parents=True, exist_ok=True)
    resource_dir.mkdir(exist_ok=True)
    files = list(RUNTIME_FILES)
    if (ASSETS / 'mermaid-third-party-LICENSE.txt').is_file():
        files.append('mermaid-third-party-LICENSE.txt')
    for name in files:
        shutil.copyfile(ASSETS / name, resource_dir / name)
    (resource_dir / 'source.md').write_text(markdown, encoding='utf-8')
    output.write_text(content, encoding='utf-8')
    return len(diagrams)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path, help='Markdown containing Mermaid class diagrams')
    parser.add_argument('--output', type=Path, help='Default: same filename with .html extension')
    parser.add_argument('--title', help='Default: Markdown H1')
    parser.add_argument('--subtitle', default='类与接口关系图 · 主要职责与核心方法')
    parser.add_argument('--overwrite', action='store_true')
    args = parser.parse_args()
    try:
        source = args.source.resolve()
        output = (args.output or source.with_suffix('.html')).resolve()
        count = generate(source, output, args.title, args.subtitle, args.overwrite)
    except (ValueError, OSError) as error:
        parser.exit(1, f'Error: {error}\n')
    print(f'Generated {output} ({count} class diagrams).')
    print(f'Offline resources: {output.stem}.assets/; keep this folder beside the HTML.')


if __name__ == '__main__':
    main()
