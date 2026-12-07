# Especificação local da biblioteca Java

`java/lang/String.jml` parte da especificação distribuída com OpenJML 21.0.29.
Acrescenta o overload `format(Locale, String, Object...)`, `repeat(int)` e os
ajustes de pureza/comparação descritos abaixo.
A cópia completa é necessária porque o arquivo local substitui o da distribuição;
um arquivo contendo somente o overload perderia os demais contratos de String.

O contrato adicional cobre exclusivamente um argumento Double e os formatos
`%.1f%%`, `%.2f` e `%,.2f`, usados pelas classes de contas, com Locale não nulo.
Garante retorno não nulo e ausência de alteração de estado preexistente.
Não especifica o texto produzido, não cobre objetos Formattable e não prova a
implementação do JDK: é uma fronteira confiável da verificação. Testes de execução
cobrem a formatação US sob outro locale padrão. Reavaliar ao atualizar o OpenJML.

A verificação do projeto usa `--fpreal`: provas aritméticas nesse modo não
substituem testes dos efeitos de arredondamento e overflow de double em execução.

## LocalDate.toEpochDay

`java/time/LocalDate.jml` adiciona o contrato ausente na distribuição OpenJML
21.0.29: `toEpochDay()` retorna normalmente, lê apenas o estado da própria data e não
altera estado preexistente.
A implementação do JDK é uma dependência confiável; não foi verificada pelo ESC.
A documentação Java 21 descreve LocalDate como imutável e a operação como a
conversão para o número de dias desde 1970-01-01:
https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/time/LocalDate.html#toEpochDay()

O contrato não inventa uma fórmula nem axiomas sobre ordenação ou datas. Ele
permite provar que o construtor de Transaction preserva estado preexistente e
armazena o retorno de `toEpochDay()` no estado de entrada (ou zero quando a
data é nula), sem `assume`.
Testes de execução cobrem datas antes/depois da época, ano bissexto, extremos
MIN/MAX e preservação da conta, do cliente e dos contadores. Não constituem
prova universal da biblioteca. Reavaliar a especificação ao atualizar o JDK ou
OpenJML, especialmente se a distribuição passar a incluir LocalDate.jml.

## Coleções usadas nas consultas de AccountManager

`java/util/HashMap.jml` e `java/util/ArrayList.jml` partem dos arquivos da
instalação OpenJML 21.0.29 e acrescentam ou corrigem contratos locais:

- `HashMap.entryValues` modela a sequência de valores por associação, na ordem
  de encontro de `values()`. Seu tamanho corresponde ao tamanho do mapa. O
  construtor vazio inicia uma sequência vazia; `put` não introduz valores além
  do argumento recebido e dos valores anteriores, associa a chave ao valor
  recebido e preserva a associação da chave nula quando a chave inserida é não
  nula. O construtor vazio não contém a chave nula. `keySet` relaciona a
  pertinência nessa sequência à consulta das chaves.
- `ArrayList.sort` preserva tamanho e pertinência por identidade no retorno
  normal. A cláusula de efeitos usa a abstração `values` adotada pelo List.jml
  distribuído. Para comparadores não nulos, depende da pureza de `compare` já
  declarada no Comparator.jml distribuído. O contrato exige comparador não nulo;
  RuntimeException continua permitida.
- `AccountBalanceComparator` e `AccountKeyComparator` explicitam os comparadores
  somente de leitura usados nas consultas e na exibição das contas. Não se afirma que comparadores Java arbitrários
  com efeitos colaterais satisfaçam esse modelo de biblioteca.

A implementação de HashMap/ArrayList não é verificada pelo ESC. A relação das
visões com o mapa e a cópia de uma coleção para uma ArrayList são fronteiras
confiáveis fundamentadas na documentação Java 21:

- https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html#values()
- https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html#keySet()
- https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/ArrayList.html

Revisar essas cópias e adições ao atualizar o OpenJML. Os testes de consultas
incluem aliases, substituição de chaves, limites, empates, listas independentes e
casos numéricos extremos; não substituem uma prova universal da biblioteca.

## String.repeat

O contrato local de `repeat(int)` cobre contagens não negativas e garante retorno
não nulo sem modificar estado preexistente. É usado nas linhas divisórias de
`viewAllAccounts`, cuja ausência de efeitos sobre o cadastro precisa ser provada
agora que AccountManager mantém um invariante sobre todo o conteúdo.
Não especifica o texto produzido nem verifica a implementação do JDK:
https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/String.html#repeat(int)

## ArrayList.set nas consultas de TransactionManager

O contrato adicional de `set(index, element)`, para índice válido, relaciona
`values` à sequência anterior com apenas a posição indicada substituída e
especifica o elemento anterior como retorno. A implementação do JDK continua
sendo uma dependência confiável. O contrato permite verificar as trocas da
ordenação do projeto, inclusive a preservação de ocorrências repetidas:
https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/ArrayList.html#set(int,E)

Os helpers de ordenação permitem alterações no `objectState` da lista de
resultado e nos vetores `ghost`; as consultas públicas preservam todo o estado
preexistente e modificam apenas seus resultados novos.

## Chaves, valores e ausência de associação

HashMap.get tem resultado nullable: uma chave ausente pode retornar null.
A especificação local anterior não admitia esse retorno, embora o JDK o admita.
keySet relaciona cada posição à posição correspondente de entryValues, mantém
o tamanho do mapa e garante chaves distintas por equals. Quando nullPresent é
falso, todas as chaves são não nulas. Essa correspondência usa a ordem de
percurso das visões do mesmo HashMap, sem alterações entre as cópias; não promete
uma ordem estável entre execuções ou versões da JVM.

Esses contratos são fronteiras confiáveis do JDK. HashMap mantém uma associação
por chave, inclusive quando dois valores são a mesma instância. As atualizações
usam também modelMap e keys da especificação distribuída de Map para expressar
preservação das outras associações. Referências:

- [HashMap Java 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html)
- [Map Java 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Map.html)

## Comparação de String e validação de inteiros

compareTo é spec_pure, lê somente os conteúdos das duas strings e relaciona o
sinal do retorno à ordem lexicográfica de chars. equalsIgnoreCase explicita as
leituras dos conteúdos; trim é spec_pure. Strings são imutáveis, de modo que
comparações repetidas dos mesmos conteúdos não dependem de alterações nas
listas ou nos saldos. As implementações do JDK não foram verificadas.

immutableComparison é um método de modelo no_state, sem código Java. Ele nomeia
o resultado de comparar duas instâncias imutáveis de String; compareTo garante
que seu retorno coincide com esse modelo. Seu contrato registra a antissimetria
dos sinais exigida por Comparable. Isso permite transportar comparações através
de trocas de referências sem pressupor que a ordenação do projeto já esteja
correta: os laços e as permutações continuam sendo verificados. Essa abstração
é uma hipótese confiável sobre o JDK, fundamentada na imutabilidade de String e
no [contrato de Comparable](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Comparable.html#compareTo(T)).

A validação de inteiros usa Integer.parseable da especificação já distribuída
com OpenJML; não foi criado um axioma de aceitação de texto específico do
projeto. O contrato descreve a possibilidade de executar parseInt em base 10,
após trim, inclusive seus limites numéricos. Testes cobrem sinais, Unicode,
overflow e espaços. Referências:

- [String Java 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/String.html)
- [Integer.parseInt Java 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Integer.html#parseInt(java.lang.String,int))

## Scanner.nextLine

Scanner.jml acrescenta o modelo lastLine: depois de um retorno normal de
nextLine, ele é igual à String não nula retornada. O método modifica somente o
estado do Scanner no modelo, e admite NoSuchElementException e
IllegalStateException. O contrato não simula o buffer completo nem prova o
Scanner do JDK. nextFloat mantém a fronteira já usada pela distribuição.

getConfirmation usa essa última linha para definir exatamente o resultado
booleano; testes complementam a propriedade de consumo de uma linha.
Referência: [Scanner.nextLine Java 21](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Scanner.html#nextLine()).
