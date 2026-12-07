# Contratos das consultas de AccountManager

O cadastro associa chaves não nulas a contas válidas não nulas. A mesma instância
pode estar associada a mais de uma chave; cada associação participa das consultas.
Inserir outra conta sob uma chave existente substitui o valor daquela chave.

- `getTotalBalance`: dobra sequencialmente os saldos, começando em 0.0, na ordem
  de encontro dos valores do HashMap. `balancePrefix` é a definição recursiva
  matemática dessa dobra, não uma implementação Java recursiva. A rotina Java
  usa um laço, sem risco adicional de estouro de pilha.
- `getAverageBalance`: zero no cadastro vazio; caso contrário, o total dividido
  pelo número de associações. Não muda a ordem ou o tipo das operações double.
- Filtros por tipo de conta e tipo de cliente: o resultado contém uma conta se,
  e somente se, ela pertence ao cadastro e satisfaz a comparação sem distinguir
  maiúsculas/minúsculas. Os argumentos String devem ser não nulos. A ordem de
  saída por chave de cadastro foi preservada.
- Filtro por saldo: limites inclusivos. Intervalos invertidos ou com NaN não
  selecionam contas. A saída continua ordenada por saldo decrescente. O contrato
  de conteúdo se refere ao estado de entrada da consulta.
- Maior/menor saldo: resultado nulo exatamente quando o cadastro está vazio;
  caso contrário, retorna uma conta cadastrada cujo saldo é >=/<= ao de todas
  as demais. Empates permitem qualquer conta empatada; a implementação mantém
  a primeira na ordem de encontro.
- `getAllAccounts`: lista nova com a sequência completa dos valores do cadastro,
  incluindo repetições por chaves distintas. É uma cópia rasa: a lista pode ser
  alterada sem modificar o cadastro, mas seus elementos são as contas originais.

Cada filtro devolve uma AccountQueryResult nova. Seus índices ghost ligam cada
ocorrência de saída a uma única associação de entrada e vice-versa, quando
selecionada. Assim, duas chaves que apontam para a mesma conta geram duas
ocorrências, sem perdas nem duplicações extras. A seleção é definida para cada
posição de entrada, não apenas por pertinência do objeto.

Nos filtros por tipo, as chaves de cadastro acompanham as contas durante a
ordenação. A ordem é a comparação natural de String dessas chaves, mesmo que o
accountNumber da conta tenha mudado após o cadastro. No filtro por saldo, a
ordem é decrescente, incluindo +0.0 antes de -0.0. Os invariantes de contas
excluem saldo NaN; os limites NaN selecionam uma lista vazia.

countAccountsByType usa uma definição recursiva de contagem por prefixo, incluindo
uma ocorrência por associação. getAccountByIndex retorna exatamente a posição
correspondente em getAllAccounts, ou null para um índice inválido. addAccount
especifica a substituição da chave recebida e a preservação de todas as demais.

Todas essas consultas têm assignable \nothing. As garantias dos filtros são
sobre o estado no retorno normal. A lista é uma cópia rasa, e os certificados
ghost descrevem esse instante; não prometem permanecer válidos depois que o
chamador modificar a lista ou as contas.

## Biblioteca e limites

As especificações locais HashMap/ArrayList preservam o conteúdo distribuído com
OpenJML 21.0.29 e adicionam a abstração dos valores e o alinhamento entre as visões de chaves e valores. São contratos confiáveis do JDK, não provas do JDK.
Ver `specs/README.md` para as fontes e o alcance dessas hipóteses.

A ordenação usa inserção por trocas adjacentes, com custo O(n²) no pior caso;
essa escolha deixa os invariantes e a preservação de ocorrências explícitos.
Para históricos ou cadastros grandes, o desempenho deve ser reavaliado.

A verificação é sequencial e usa `--fpreal`. A especificação da soma é uma dobra,
não uma soma real sem ordem: testes de execução também cobrem arredondamento,
infinito e overflow. Não se promete que o total seja finito, nem que corresponda
à soma matemática exata, pois a política financeira para esses casos ainda não
foi uniformizada no projeto. A ordem de HashMap não é uma ordem pública estável
entre versões da JVM; a consulta usa a ordem encontrada na execução.

## Validação

O resultado consolidado da verificação e dos testes está em
[JML_ROADMAP_CHECKLIST.md](JML_ROADMAP_CHECKLIST.md). Os testes de
AccountManagerQueryTest e RemainingContractsTest cobrem aliases, substituição,
ordenação por chave, filtros, índices, contagem e zeros com sinais diferentes.

Os laços de seleção, ordenação e troca de AccountQueryResult fazem parte do
escopo ESC carregado por AccountManager. A prova da ordenação não é delegada ao
contrato de ArrayList.sort. Os comparadores antigos permanecem na exibição de
contas; essa apresentação tem um escopo distinto das consultas especificadas.
