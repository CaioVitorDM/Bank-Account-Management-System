#!/usr/bin/env bash
# Verificação estática (ESC) do escopo JML deste projeto.
#
#   bash verify.sh                             -> verifica os 11 arquivos do escopo
#   bash verify.sh src/models/Account.java     -> verifica só o que você passar
#   bash verify.sh --method=withdraw src/models/CheckingAccount.java
#
# O relatório HTML padrão é reports/jml-verification-report.html.
# Para alterar o destino: JML_REPORT_PATH=/caminho/relatorio.html bash verify.sh
#
# Qualquer argumento é repassado ao openjml, então opções como
# --method=, --timeout= ou -code-math=java funcionam direto.

set -u
# ↑ aborta se você usar uma variável que não existe.

cd "$(dirname "$0")" || exit 1
# ↑ entra na pasta DESTE script ($0 é o caminho dele).
#   É isso que permite escrever "src/models/Account.java" logo abaixo
#   em vez do caminho absoluto: os caminhos passam a ser relativos à
#   raiz do projeto, não a de onde você chamou o script.

# openjml vem do PATH. Se não estiver lá, tenta o local padrão de
# instalação antes de desistir com uma mensagem útil.
if command -v openjml >/dev/null 2>&1; then
  OPENJML=openjml
elif [ -x "$HOME/tools/openjml/openjml" ]; then
  OPENJML="$HOME/tools/openjml/openjml"
else
  echo "erro: openjml não encontrado no PATH nem em ~/tools/openjml" >&2
  exit 1
fi

# Escopo verificável. Ficam de fora de propósito:
#   controllers/           -> Scanner e menus interativos
#   FileOperations         -> I/O; JML não modela sistema de arquivos
#   StatementGenerator     -> só formatação de saída
#   ConcurrentTransactions -> concorrência é tópico avançado
# Enums e exceções não entram na lista porque não têm lógica:
# o --source-path os carrega quando necessário.
ESCOPO=(
  src/models/Account.java
  src/models/CheckingAccount.java
  src/models/SavingsAccount.java
  src/models/Customer.java
  src/models/RegularCustomer.java
  src/models/PremiumCustomer.java
  src/models/ManagerCustomer.java
  src/models/Transaction.java
  src/utils/ValidationUtils.java
  src/services/AccountManager.java
  src/services/TransactionManager.java
)

# Sem argumentos, usa o escopo completo.
if [ "$#" -eq 0 ]; then
  ALVOS=("${ESCOPO[@]}")
else
  ALVOS=("$@")
fi

SCRIPT_DIR="$PWD"
REPORT_PATH="${JML_REPORT_PATH:-reports/jml-verification-report.html}"
case "$REPORT_PATH" in
  /*) ;;
  *) REPORT_PATH="$SCRIPT_DIR/$REPORT_PATH" ;;
esac

mkdir -p "$(dirname "$REPORT_PATH")"
RUN_LOG="$(mktemp)"
TARGETS_FILE="$(mktemp)"
trap 'rm -f "$RUN_LOG" "$TARGETS_FILE"' EXIT
printf '%s\n' "${ALVOS[@]}" > "$TARGETS_FILE"

OPENJML_VERSION="$("$OPENJML" --version 2>&1 | grep -m1 -E '^openjml ' || true)"
if [ -z "$OPENJML_VERSION" ]; then
  OPENJML_VERSION="versão não identificada"
fi

SECONDS=0
# --esc faz a verificação estática; --progress imprime o avanço método a método.
# --source-path src localiza classes do projeto, que não usa src/main/java.
"$OPENJML" --esc --progress --split= \
  --source-path src \
  "--specs-path=$SCRIPT_DIR/specs:\$SY" \
  --fpreal \
  "${ALVOS[@]}" 2>&1 | tee "$RUN_LOG"
OPENJML_EXIT="${PIPESTATUS[0]}"
RUN_DURATION="$SECONDS"
OPENJML_COMMAND="openjml --esc --progress --split= --source-path src --specs-path '$SCRIPT_DIR/specs:\$SY' --fpreal"
printf -v ARGUMENTS_DISPLAY ' %q' "${ALVOS[@]}"
OPENJML_COMMAND+="$ARGUMENTS_DISPLAY"

if ! python3 "$SCRIPT_DIR/scripts/generate_jml_report.py" \
  --log "$RUN_LOG" \
  --targets "$TARGETS_FILE" \
  --report "$REPORT_PATH" \
  --version "$OPENJML_VERSION" \
  --exit-code "$OPENJML_EXIT" \
  --duration "$RUN_DURATION" \
  --command "$OPENJML_COMMAND"; then
  echo "erro: não foi possível gerar o relatório HTML" >&2
  exit 1
fi

echo "Relatório HTML: $REPORT_PATH"
exit "$OPENJML_EXIT"
