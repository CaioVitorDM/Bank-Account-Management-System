#!/usr/bin/env python3
"""Build a human-readable HTML summary from OpenJML's ESC output."""

from __future__ import annotations

import argparse
import html
import re
from collections import Counter, defaultdict
from datetime import datetime
from pathlib import Path


SUMMARY_KEYS = ("Valid", "Invalid", "Infeasible", "Timeout", "Error", "Skipped")
CLAUSES = {
    "invariant": r"\binvariant\b",
    "requires": r"\brequires\b",
    "ensures": r"\bensures\b",
    "assignable": r"\bassignable\b",
    "signals": r"\bsignals\b",
    "signals_only": r"\bsignals_only\b",
    "loop_invariant": r"\bloop_invariant\b",
    "decreases": r"\bdecreases\b",
}

JML_COMMENT = re.compile(r"//(?:@|\+ESC@|-RAC@)[^\n]*|/\*@.*?\*/", re.DOTALL)
STARTING_PROOF = re.compile(r"Starting proof of (.+?) with prover")
SKIPPING_PROOF = re.compile(r"Skipping proof of (.+?) \(Skipping proof")
PROVING_CLASS = re.compile(r"Proving methods in (.+)")
DIAGNOSTIC = re.compile(
    r"^(.*?\.java):(\d+):\s+(verify|warning|error):\s+(.*)$", re.IGNORECASE
)


def esc(value: object) -> str:
    return html.escape(str(value), quote=True)


def parse_summary(log: str) -> dict[str, object]:
    summary: dict[str, object] = {key: 0 for key in SUMMARY_KEYS}
    summary["total_methods"] = 0
    summary["classes_proved"] = None
    summary["classes_total"] = None
    summary["duration"] = None

    if "Summary:" not in log:
        return summary

    block = log.rsplit("Summary:", 1)[-1]
    for key in SUMMARY_KEYS:
        match = re.search(rf"^\s*{key}:\s+(\d+)\s*$", block, re.MULTILINE)
        if match:
            summary[key] = int(match.group(1))

    match = re.search(r"^\s*TOTAL METHODS:\s+(\d+)\s*$", block, re.MULTILINE)
    if match:
        summary["total_methods"] = int(match.group(1))

    match = re.search(
        r"^\s*Classes:\s+(\d+)\s+proved of\s+(\d+)\s*$", block, re.MULTILINE
    )
    if match:
        summary["classes_proved"] = int(match.group(1))
        summary["classes_total"] = int(match.group(2))

    match = re.search(r"^\s*DURATION:\s+(.+?)\s*$", block, re.MULTILINE)
    if match:
        summary["duration"] = match.group(1)
    return summary


def method_class(method_name: str) -> str:
    qualified_method = method_name.split("(", 1)[0]
    return qualified_method.rsplit(".", 1)[0] if "." in qualified_method else "(classe não identificada)"


def parse_methods(log: str) -> tuple[dict[str, dict[str, str]], set[str]]:
    methods: dict[str, dict[str, str]] = {}
    classes: set[str] = set()
    current_method: str | None = None

    for line in log.splitlines():
        class_match = PROVING_CLASS.search(line)
        if class_match:
            classes.add(class_match.group(1).strip())

        start_match = STARTING_PROOF.search(line)
        if start_match:
            current_method = start_match.group(1).strip()
            methods[current_method] = {
                "class": method_class(current_method),
                "status": "Sem resultado explícito",
            }
            classes.add(methods[current_method]["class"])
            continue

        skip_match = SKIPPING_PROOF.search(line)
        if skip_match:
            skipped_method = skip_match.group(1).strip()
            methods[skipped_method] = {
                "class": method_class(skipped_method),
                "status": "Skipped",
            }
            classes.add(methods[skipped_method]["class"])
            continue

        if current_method:
            lowered = line.lower()
            if "method assertions are validated" in lowered:
                methods[current_method]["status"] = "Valid"
            elif "method assertions are invalid" in lowered:
                methods[current_method]["status"] = "Invalid"
            elif "method assertions are infeasible" in lowered:
                methods[current_method]["status"] = "Infeasible"
            elif "method assertions are unknown" in lowered:
                methods[current_method]["status"] = "Unknown"

        completed_match = re.search(r"Completed proof of (.+?) -", line)
        if completed_match:
            completed_method = completed_match.group(1).strip()
            if completed_method in methods and methods[completed_method]["status"] == "Sem resultado explícito":
                methods[completed_method]["status"] = "Sem resultado explícito"
            if current_method == completed_method:
                current_method = None

    return methods, classes


def parse_diagnostics(log: str) -> tuple[list[dict[str, str]], list[str]]:
    diagnostics: list[dict[str, str]] = []
    general_messages: list[str] = []
    for line in log.splitlines():
        match = DIAGNOSTIC.match(line)
        if match:
            diagnostics.append(
                {
                    "file": match.group(1),
                    "line": match.group(2),
                    "kind": match.group(3).lower(),
                    "message": match.group(4),
                }
            )
        elif line.startswith(("Note:", "warning:", "error:")):
            general_messages.append(line)
    return diagnostics, general_messages


def target_files(targets_file: Path, project_root: Path) -> list[dict[str, object]]:
    entries = [line.strip() for line in targets_file.read_text(encoding="utf-8").splitlines()]
    files: list[dict[str, object]] = []

    for entry in entries:
        if not entry.endswith(".java"):
            continue
        file_path = Path(entry)
        if not file_path.is_absolute():
            file_path = project_root / file_path

        display_path = str(file_path)
        try:
            display_path = str(file_path.resolve().relative_to(project_root.resolve()))
        except ValueError:
            pass

        counts = Counter({name: 0 for name in CLAUSES})
        exists = file_path.is_file()
        if exists:
            source = file_path.read_text(encoding="utf-8", errors="replace")
            annotation_text = "\n".join(JML_COMMENT.findall(source))
            for name, pattern in CLAUSES.items():
                counts[name] = len(re.findall(pattern, annotation_text))

        files.append(
            {
                "path": display_path,
                "exists": exists,
                "counts": counts,
                "total": sum(counts.values()),
            }
        )
    return files


def status_class(status: str) -> str:
    return {
        "Valid": "valid",
        "Invalid": "invalid",
        "Infeasible": "infeasible",
        "Timeout": "timeout",
        "Error": "error",
        "Skipped": "skipped",
        "Unknown": "unknown",
        "verify": "invalid",
        "warning": "warning",
    }.get(status, "pending")


def render_report(args: argparse.Namespace) -> str:
    log = Path(args.log).read_text(encoding="utf-8", errors="replace")
    summary = parse_summary(log)
    methods, classes = parse_methods(log)
    diagnostics, general_messages = parse_diagnostics(log)
    root = Path(__file__).resolve().parent.parent
    files = target_files(Path(args.targets), root)

    clauses_total = sum(int(item["total"]) for item in files)
    files_with_jml = sum(1 for item in files if item["total"] > 0)
    classes_to_methods: dict[str, list[tuple[str, str]]] = defaultdict(list)
    class_counts: dict[str, Counter[str]] = defaultdict(Counter)
    for method_name, result in methods.items():
        class_name = result["class"]
        classes.add(class_name)
        classes_to_methods[class_name].append((method_name, result["status"]))
        class_counts[class_name][result["status"]] += 1

    summary_rows = "".join(
        f'<div class="metric"><span>{esc(key)}</span><strong>{esc(summary[key])}</strong></div>'
        for key in SUMMARY_KEYS
    )

    file_rows = []
    for item in files:
        counts = item["counts"]
        clauses = " · ".join(f"{esc(name)}: {counts[name]}" for name in CLAUSES)
        file_rows.append(
            "<tr>"
            f"<td><code>{esc(item['path'])}</code></td>"
            f"<td>{'Encontrado' if item['exists'] else 'Não encontrado'}</td>"
            f"<td>{esc(item['total'])}</td>"
            f"<td class=\"clauses\">{clauses}</td>"
            "</tr>"
        )

    class_rows = []
    for class_name in sorted(classes):
        counts = class_counts[class_name]
        class_methods = len(classes_to_methods[class_name])
        per_status = " · ".join(
            f"{esc(status)}: {counts[status]}"
            for status in ("Valid", "Invalid", "Infeasible", "Timeout", "Error", "Skipped", "Unknown", "Sem resultado explícito")
            if counts[status]
        ) or "Nenhum método reportado"
        class_rows.append(
            "<tr>"
            f"<td><code>{esc(class_name)}</code></td>"
            f"<td>{class_methods}</td>"
            f"<td>{per_status}</td>"
            "</tr>"
        )

    method_rows = []
    for method_name in sorted(methods):
        result = methods[method_name]
        status = result["status"]
        method_rows.append(
            "<tr>"
            f"<td><code>{esc(result['class'])}</code></td>"
            f"<td><code>{esc(method_name)}</code></td>"
            f"<td><span class=\"badge {status_class(status)}\">{esc(status)}</span></td>"
            "</tr>"
        )

    diagnostic_rows = []
    for item in diagnostics:
        diagnostic_rows.append(
            "<tr>"
            f"<td><code>{esc(item['file'])}:{esc(item['line'])}</code></td>"
            f"<td><span class=\"badge {status_class(item['kind'].capitalize())}\">{esc(item['kind'])}</span></td>"
            f"<td>{esc(item['message'])}</td>"
            "</tr>"
        )

    if general_messages:
        general_html = "<ul>" + "".join(f"<li><code>{esc(message)}</code></li>" for message in general_messages) + "</ul>"
    else:
        general_html = "<p class=\"muted\">Nenhuma mensagem geral adicional.</p>"

    total_methods = summary["total_methods"]
    summary_available = int(total_methods) > 0
    classes_result = ""
    if summary["classes_total"] is not None:
        classes_result = f" · Classes comprovadas: {summary['classes_proved']} / {summary['classes_total']}"

    summary_note = (
        f"Métodos processados pelo OpenJML: {total_methods}{classes_result}."
        if summary_available
        else "O OpenJML não produziu um bloco Summary nesta execução. Consulte os diagnósticos abaixo."
    )

    no_files = '<tr><td colspan="4" class="muted">Nenhum arquivo Java alvo identificado.</td></tr>'
    no_classes = '<tr><td colspan="3" class="muted">Nenhuma classe reportada.</td></tr>'
    no_methods = '<tr><td colspan="3" class="muted">Nenhum resultado por método reportado.</td></tr>'
    no_diagnostics = '<tr><td colspan="3" class="muted">Nenhum diagnóstico de verificação encontrado no log.</td></tr>'

    return f"""<!doctype html>
<html lang="pt-BR">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Relatório de verificação JML</title>
  <style>
    :root {{ color-scheme: light; --ink:#172033; --muted:#64748b; --line:#dbe3ee; --panel:#fff; --bg:#f4f7fb; --blue:#2458a6; }}
    * {{ box-sizing:border-box; }}
    body {{ margin:0; background:var(--bg); color:var(--ink); font:15px/1.5 -apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif; }}
    main {{ max-width:1200px; margin:0 auto; padding:32px 20px 56px; }}
    h1 {{ margin:0 0 8px; font-size:28px; }} h2 {{ margin:0 0 14px; font-size:19px; }}
    section {{ background:var(--panel); border:1px solid var(--line); border-radius:12px; padding:20px; margin-top:18px; box-shadow:0 2px 8px #1720330a; }}
    .muted,.meta {{ color:var(--muted); }} .meta {{ margin:4px 0; }}
    .metrics {{ display:grid; grid-template-columns:repeat(auto-fit,minmax(110px,1fr)); gap:10px; margin-top:20px; }}
    .metric {{ background:#f8fafc; border:1px solid var(--line); border-radius:9px; padding:12px; display:flex; flex-direction:column; gap:4px; }}
    .metric span {{ color:var(--muted); font-size:13px; }} .metric strong {{ font-size:22px; }}
    .summary-note {{ margin:14px 0 0; }}
    .callout {{ border-left:4px solid #d99c18; background:#fff9e8; padding:12px 14px; border-radius:5px; }}
    table {{ width:100%; border-collapse:collapse; }} th,td {{ text-align:left; vertical-align:top; border-bottom:1px solid var(--line); padding:10px 9px; }}
    th {{ color:var(--muted); font-size:12px; text-transform:uppercase; letter-spacing:.04em; }}
    code {{ font-family:ui-monospace,SFMono-Regular,Menlo,monospace; font-size:13px; overflow-wrap:anywhere; }}
    .clauses {{ min-width:300px; color:var(--muted); font-size:13px; }}
    .badge {{ display:inline-block; border-radius:99px; padding:2px 9px; font-size:12px; font-weight:650; white-space:nowrap; }}
    .valid {{ background:#dcfce7; color:#166534; }} .invalid,.error {{ background:#fee2e2; color:#991b1b; }}
    .infeasible,.timeout,.unknown,.warning {{ background:#fef3c7; color:#92400e; }} .skipped,.pending {{ background:#e2e8f0; color:#334155; }}
    .table-wrap {{ overflow-x:auto; }} .footer {{ margin-top:18px; font-size:12px; color:var(--muted); }}
    @media(max-width:700px) {{ main {{ padding:20px 12px 36px; }} section {{ padding:15px; }} }}
  </style>
</head>
<body>
<main>
  <h1>Relatório de verificação JML</h1>
  <p class="meta">Gerado em {esc(datetime.now().astimezone().strftime('%d/%m/%Y %H:%M:%S %Z'))}</p>
  <p class="meta">OpenJML: {esc(args.version)} · Código de saída: {esc(args.exit_code)} · Duração do processo: {esc(args.duration)} s</p>
  <p class="meta">Comando: <code>{esc(args.command)}</code></p>

  <section>
    <h2>Resultado da verificação</h2>
    <div class="metrics">{summary_rows}</div>
    <p class="summary-note">{esc(summary_note)}</p>
  </section>

  <section>
    <h2>Mapa de especificação explícita</h2>
    <p>{files_with_jml} de {len(files)} arquivos alvo contêm ao menos uma cláusula JML reconhecida; foram encontradas {clauses_total} ocorrências de cláusulas.</p>
    <p class="callout">Essa contagem é um indicador textual de progresso, não uma medida de cobertura nem de completude. Ela não informa, por si só, se todos os métodos relevantes têm contrato.</p>
    <div class="table-wrap"><table>
      <thead><tr><th>Arquivo alvo</th><th>Leitura</th><th>Cláusulas</th><th>Contagem por tipo</th></tr></thead>
      <tbody>{''.join(file_rows) if file_rows else no_files}</tbody>
    </table></div>
  </section>

  <section>
    <h2>Resumo por classe carregada</h2>
    <div class="table-wrap"><table>
      <thead><tr><th>Classe</th><th>Métodos no log</th><th>Resultados</th></tr></thead>
      <tbody>{''.join(class_rows) if class_rows else no_classes}</tbody>
    </table></div>
  </section>

  <section>
    <h2>Resultado por método</h2>
    <div class="table-wrap"><table>
      <thead><tr><th>Classe</th><th>Método</th><th>Status</th></tr></thead>
      <tbody>{''.join(method_rows) if method_rows else no_methods}</tbody>
    </table></div>
  </section>

  <section>
    <h2>Diagnósticos</h2>
    <div class="table-wrap"><table>
      <thead><tr><th>Local</th><th>Tipo</th><th>Mensagem</th></tr></thead>
      <tbody>{''.join(diagnostic_rows) if diagnostic_rows else no_diagnostics}</tbody>
    </table></div>
    <h3>Mensagens gerais</h3>
    {general_html}
  </section>

  <p class="footer">“Valid” indica que o ESC não encontrou violação das obrigações sob as especificações usadas nesta execução. O resultado pode corresponder a contratos explícitos ou às especificações padrão do OpenJML; revise os contratos para garantir que representam as regras de negócio desejadas.</p>
</main>
</body>
</html>
"""


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--log", required=True)
    parser.add_argument("--targets", required=True)
    parser.add_argument("--report", required=True)
    parser.add_argument("--version", required=True)
    parser.add_argument("--exit-code", required=True)
    parser.add_argument("--duration", required=True)
    parser.add_argument("--command", required=True)
    args = parser.parse_args()

    output = Path(args.report)
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(render_report(args), encoding="utf-8")


if __name__ == "__main__":
    main()
