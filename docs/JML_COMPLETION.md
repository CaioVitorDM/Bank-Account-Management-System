# Revisão final dos contratos JML

## Clientes e contas

Os construtores de RegularCustomer, PremiumCustomer e ManagerCustomer delimitam
os efeitos ao contador de clientes. Uma construção válida incrementa o contador
uma vez e estabelece os campos recebidos e o papel correto. Idade fora de
18–120 lança IllegalArgumentException sem alterar estado preexistente. Os
argumentos String são não nulos por contrato; o caso de construção válida exige
espaço no contador inteiro. Não se promete unicidade global dos IDs depois de
alterações manuais ou reinicialização dos contadores.

Os getters de Customer e CheckingAccount retornam exatamente os campos ou a
classificação correspondente. CheckingAccount rejeita saques NaN com
InvalidAmountException e preserva o saldo. Os contratos não impõem uma política
nova de valores finitos a todas as operações financeiras. As mensagens de
Account e CheckingAccount usam Locale.US para manter a formatação monetária
consistente com SavingsAccount e independente do locale padrão.

## Estados e cadastro de transações

Transaction nasce PENDING. Nesse estado, aceita PENDING, COMPLETED ou FAILED;
null lança IllegalArgumentException sem mudar o estado. COMPLETED e FAILED são
terminais: qualquer chamada posterior a setStatus lança IllegalStateException,
inclusive uma tentativa de atribuir o mesmo estado ou null.

O construtor de registros históricos continua aceitando conta, tipo, ID e data
nulos, além de valores double não finitos. Essa decisão preserva a interface
existente: criar um registro histórico e cadastrá-lo são operações distintas.
O cadastro em TransactionManager rejeita transação nula ou sem conta e exige
que a conta associada satisfaça seus invariantes.

No cadastro válido, uma cópia do histórico recebe exatamente uma nova ocorrência.
O contrato preserva todas as anteriores, inclusive duplicatas, as outras chaves,
as contas e os clientes. O contador avança uma vez, preservando a regra existente
de overflow de int para Integer.MIN_VALUE após Integer.MAX_VALUE. A atualização em memória precede a
gravação opcional. Se a gravação lançar RuntimeException, a nova ocorrência e o
contador permanecem confirmados em memória. Isso não é uma transação atômica de
arquivo; a implementação de I/O permanece fora da prova.

## Entradas e consultas

A validação de inteiros corresponde a Integer.parseInt(texto.trim(), 10),
representada pelo modelo Integer.parseable da distribuição do OpenJML. Null,
texto inválido e valores fora do intervalo de int são rejeitados. Isso inclui os
dígitos Unicode aceitos pelo parser, sem substituir sua regra por uma expressão
regular mais restrita.

getConfirmation reconhece somente Y, sem distinguir maiúsculas/minúsculas e
após trim, na linha lida do Scanner. O contrato relaciona o resultado à última
linha consumida e limita os efeitos ao estado do Scanner e à saída de console;
fim de entrada e Scanner fechado continuam podendo lançar exceção. Testes também verificam que a próxima linha permanece disponível.

AccountManager especifica substituição de uma associação sem alterar as demais,
contagem exata por tipo e acesso por índice na sequência encontrada no mapa.
Os contratos completos das consultas estão em
[ACCOUNT_QUERY_CONTRACTS.md](ACCOUNT_QUERY_CONTRACTS.md) e
[TRANSACTION_QUERY_CONTRACTS.md](TRANSACTION_QUERY_CONTRACTS.md).

## Limites e reprodução

As provas são sequenciais, relativas às pré-condições, aos invariantes e aos
contratos locais do JDK. Não demonstram concorrência, durabilidade nem atomicidade
de arquivos. O modo --fpreal não é uma prova completa da aritmética IEEE 754;
testes complementam zeros com sinal, arredondamento e valores não finitos.
Não foi acrescentado assume nem skipesc nesta revisão.

Execute bash verify.sh com OpenJML 21.0.29 no PATH. O script verifica todas as
partições indicadas por split e gera reports/jml-verification-report.html.
Os testes Maven devem ser executados em uma cópia temporária do projeto: alguns
testes antigos escrevem os arquivos de dados. O resultado consolidado está na
[JML_ROADMAP_CHECKLIST.md](JML_ROADMAP_CHECKLIST.md).
