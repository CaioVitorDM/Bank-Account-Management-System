# Contratos das consultas de TransactionManager

As consultas têm `assignable \nothing`: não alteram históricos, transações ou
contas preexistentes. As listas retornadas são novas e contêm as instâncias
originais de Transaction. O histórico considerado é o da chave consultada;
modificar posteriormente o número de uma conta não reindexa o cadastro.

## Conteúdo e multiplicidades

`getTransactionsByAccount` e `getTransactionsByAccountSortedByAmount` preservam
cada ocorrência do histórico, incluindo inserções repetidas da mesma instância.
A igualdade de identificadores ou de atributos não elimina ocorrências.

`TransactionQueryResult` estende ArrayList e contém apenas metadados adicionais
`ghost`, usados pelo JML e ausentes na compilação Java normal:

- `input`: sequência de referências do histórico na entrada da consulta.
- `sourceIndex[j]`: posição de origem do elemento na posição j do resultado.
- `resultIndex[k]`: posição de saída da ocorrência k, ou -1 quando não selecionada.

O predicado de modelo `matches` exige que os índices sejam inversos nas posições
selecionadas e que a referência retornada seja a da posição de origem. Assim,
nenhuma ocorrência selecionada pode faltar, ser repetida ou ser substituída.
Os índices distinguem até duas ocorrências da mesma referência. As consultas sem
filtro também garantem explicitamente o mesmo tamanho do histórico.

A propriedade vale no retorno da consulta. Alterar a lista retornada depois não
altera o cadastro nem mantém necessariamente esse certificado de conteúdo.

## Ordenação

A implementação usa inserção por trocas adjacentes sobre a lista nova. Cada troca
preserva o certificado de ocorrências; os invariantes dos laços estabelecem a
ordem entre posições adjacentes. A prova inclui o método de troca e o lema de
totalidade da comparação, sem `assume` ou `skipesc` novos.

- Datas: ordem decrescente de `dateOrder`, calculado por `LocalDate.toEpochDay`
  no construtor de Transaction.
- Valores: ordem decrescente equivalente à comparação de Double: NaN antes dos
  demais, infinito positivo no topo dos valores numéricos, e +0.0 antes de -0.0.
- Empates preservam a ordem de entrada na implementação. Os testes verificam
  estabilidade; a pós-condição de ordenação garante a ordem não crescente.

Foi preservado o comportamento para data nula: uma lista com uma única transação
sem data pode retornar normalmente; duas ou mais transações selecionadas com
alguma data nula causam NullPointerException na ordenação por data. A ordenação
por valor não exige datas. Os contratos de conteúdo e ordenação se aplicam ao
retorno normal.

## Filtros

O certificado exige que cada posição de entrada seja selecionada se, e somente
se, satisfizer o predicado do filtro. Isso garante completude, exclusão de
transações indevidas e multiplicidades corretas.

- Tipo: igualdade com o TransactionType solicitado, incluindo tipo nulo.
- Valor: limites inclusivos; intervalos invertidos ou com limite NaN selecionam
  nenhuma transação. Uma transação com valor NaN também não passa pelo intervalo.
- Ambos os filtros retornam os elementos em ordem decrescente de data.
- Uma chave ausente, inclusive nula sem histórico, retorna uma lista vazia.

## Total por tipo

`isAccumulation` define o resultado pela existência de um vetor de somas parciais.
Cada posição mantém a soma anterior se o tipo não corresponder; caso corresponda,
acrescenta o valor da transação. A primeira soma parte de 0.0 e a última coincide
com o retorno. O laço constrói esse vetor `ghost` e prova a recorrência a cada
passo. Esse vetor não é alocado na execução Java normal.

Isso especifica históricos vazios e não vazios, respeitando a ordem de cadastro,
sem ordenar as transações antes da soma. Chave ausente retorna 0.0. NaN é tratado
explicitamente na comparação entre os valores especificados e calculados; não
se promete total finito. A igualdade numérica do contrato não distingue os sinais
de zero, mas os testes também comparam os bits dos totais esperados.

## Dependências e limites

A prova usa o modo `--fpreal` já adotado no projeto. Não é uma prova universal do
arredondamento IEEE 754; os testes complementam a análise com cancelamento,
overflow, infinitos e NaN. A verificação é sequencial e não cobre alterações
concorrentes do histórico ou das transações.

A especificação local de `ArrayList.set` garante a substituição da posição
indicada e a preservação das demais. É uma fronteira confiável do JDK, descrita
em [specs/README.md](../specs/README.md). A ordenação de TransactionManager é
verificada na implementação do projeto; não depende do contrato de ArrayList.sort.

## Checklist e validação

- [x] Preservar todas e somente as transações de cada conta, incluindo multiplicidades.
- [x] Especificar e provar ordenação por data e valor, preservando os elementos.
- [x] Garantir filtros completos e corretos por tipo e intervalo de valor.
- [x] Especificar o total para históricos vazios e não vazios.

`bash verify.sh`, OpenJML 21.0.29: **154 válidos, 0 inválidos, 0 timeouts,
0 erros e 33 ignorados**. Os cinco avisos preexistentes nesta etapa permanecem:
três sobre `Account.getAccountNumber` e dois diagnósticos internos na análise
de `AccountManager.transfer`. Não foram introduzidos novos avisos, `assume`
ou `skipesc`. As novas definições de modelo são predicados matemáticos por
contrato, e não implementações Java cuja prova tenha sido dispensada.

Passaram **52 testes** em seis classes, incluindo os 9 testes novos em
`TransactionManagerQueryTest`. A execução foi feita numa cópia temporária do
projeto porque os testes antigos de TransactionManager gravam arquivos:

```sh
mvn -q -Dtest=TransactionManagerTest,TransactionManagerQueryTest,AccountManagerQueryTest,TransferContractTest,TransactionContractTest,SavingsAccountContractTest test
```

O relatório está em `reports/jml-verification-report.html`. Nenhum arquivo de
dados do projeto original foi usado para as gravações dos testes antigos.

## Cadastro e estados

A revisão posterior também especifica append com multiplicidades, preservação
dos outros históricos e contador, rejeição de registros sem conta e estado em
memória após falha de gravação. A política de null, valores históricos e estados
terminais está em [JML_COMPLETION.md](JML_COMPLETION.md). A validação consolidada
está na [checklist](JML_ROADMAP_CHECKLIST.md); os números anteriores nesta
documentação registram somente a etapa original de consultas.

A ordenação agora separa a inserção de uma ocorrência do laço externo. A seleção
verifica os invariantes de cada transação e os mantém como invariantes de laço,
para satisfazer as pré-condições dos auxiliares. A ordenação numérica é definida
por um helper no_state com corpo verificado. Não são hipóteses assume nem
exclusões de métodos da prova; todos esses auxiliares entram no ESC.
