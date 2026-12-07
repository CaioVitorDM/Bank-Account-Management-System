#!/usr/bin/env bash
# Verificação estática (ESC) do escopo JML deste projeto.
#
#   bash verify.sh                             -> verifica os 11 arquivos do escopo
#   bash verify.sh src/models/Account.java     -> verifica só o que você passar
#   bash verify.sh --method=withdraw src/models/CheckingAccount.java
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

"$OPENJML" --esc --progress \
  --source-path src \
  --fpreal \
  "${ALVOS[@]}"
# ↑ a única linha que faz trabalho. Em partes:
#
#   --esc             verificação estática. É o modo do trabalho.
#   --progress        imprime o avanço método a método. Sem isso, uma prova
#                     lenta parece travamento e você mata o processo sem precisar.
#   --source-path src onde achar as classes referenciadas. OBRIGATÓRIO aqui:
#                     este projeto não usa o layout src/main/java do Maven.
#   --fpreal          troca a teoria SMT usada para double/float: em vez do
#                     modelo bit-a-bit IEEE754 (FloatingPoint), usa reais
#                     exatos. Sem isso, qualquer requires/ensures que compare
#                     dois "double" simbólicos (ex.: balance - monthlyFee >
#                     Double.NEGATIVE_INFINITY) pode fazer o z3 travar por
#                     minutos ou dar timeout; com --fpreal a mesma prova
#                     sai em frações de segundo. Veja --help para o detalhe
#                     de precisão que isso troca (NaN/infinitos continuam
#                     modelados, só a aritmética interna muda).
#   "${ALVOS[@]}"     expande o array em argumentos separados. As aspas com
#                     [@] é o que preserva cada item como um argumento só.
#   A barra \ no fim da linha é continuação: quebra visual, um comando só.