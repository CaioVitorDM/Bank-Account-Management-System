# Checklist JML — projeto

## Contas e clientes

- [x] Completar os contratos de SavingsAccount, incluindo juros e limites.
- [x] Remover os assume de SavingsAccount.
- [x] Revisar os construtores de RegularCustomer, PremiumCustomer e ManagerCustomer: campos, idade inválida e incremento único do contador.
- [x] Substituir os efeitos irrestritos dos construtores revisados por frames precisos.
- [x] Garantir retornos exatos nos getters de Customer e CheckingAccount.
- [x] Especificar a classificação premium e rejeitar saque NaN sem alterar o saldo.

## Transações e transferências

- [x] Remover os assume sobre invariantes de contas em Transaction.
- [x] Definir a política de campos nulos e valores históricos de Transaction.
- [x] Garantir estado inicial PENDING, rejeitar estado nulo e preservar estados terminais.
- [x] Garantir débito na origem e crédito no destino nas transferências.
- [x] Definir os saldos nos casos de falha cobertos pelo contrato.
- [x] Restaurar snapshots dos saldos e testar a restauração com arredondamento e zero negativo.
- [x] Especificar o cadastro de transações: append exato, multiplicidades, contador e preservação dos outros históricos.
- [x] Especificar rejeição de cadastro inválido e estado em memória após falha de gravação.

Detalhes em [TRANSFER_CONTRACT.md](TRANSFER_CONTRACT.md) e
[JML_COMPLETION.md](JML_COMPLETION.md).

## AccountManager

- [x] Especificar total e média dos saldos.
- [x] Garantir todos e somente os elementos selecionados pelos filtros, incluindo multiplicidades.
- [x] Especificar e verificar ordenação por chave de cadastro ou saldo, conforme o filtro.
- [x] Garantir os extremos nas consultas de maior e menor saldo.
- [x] Garantir todas as associações em getAllAccounts, incluindo valores repetidos.
- [x] Especificar a contagem exata por tipo.
- [x] Especificar o elemento exato retornado por índice e null para índices inválidos.
- [x] Garantir que o cadastro/substituição de uma chave preserve as demais associações.

Detalhes em [ACCOUNT_QUERY_CONTRACTS.md](ACCOUNT_QUERY_CONTRACTS.md).

## TransactionManager — consultas

- [x] Preservar todas e somente as transações consultadas, incluindo multiplicidades.
- [x] Especificar e provar a ordenação por data e valor, preservando os elementos.
- [x] Garantir filtros exatos por tipo e intervalo de valor.
- [x] Especificar o total também para históricos não vazios.

Detalhes em [TRANSACTION_QUERY_CONTRACTS.md](TRANSACTION_QUERY_CONTRACTS.md).

## Validação e fronteiras de biblioteca

- [x] Especificar ValidationUtils e admitir null nos validadores que o rejeitam.
- [x] Relacionar a validação de inteiros ao parser Java, com trim e limites de int.
- [x] Relacionar getConfirmation à última linha lida e à resposta Y.
- [x] Documentar formatação, comparação imutável de strings, Scanner e coleções como contratos confiáveis do JDK.
- [x] Corrigir a nulabilidade do retorno de HashMap.get para chaves ausentes.
- [x] Corrigir os avisos de pureza de getAccountNumber.
- [x] Eliminar os diagnósticos internos de finally observados na verificação anterior.
- [x] Executar todas as partições de prova indicadas por split.

As fronteiras confiáveis e suas fontes estão em [specs/README.md](../specs/README.md).
Não foi acrescentado assume nem skipesc nesta revisão. Métodos de modelo sem
corpo definem relações matemáticas; os contratos locais do JDK continuam sendo
hipóteses sobre a biblioteca, não provas da sua implementação.

## Limites declarados

O escopo ESC é o conjunto de classes indicado em verify.sh e suas dependências
carregadas. Menus, persistência, apresentação excluída por skipesc e concorrência
não são integralmente verificados. Não há garantia de atomicidade ou durabilidade
de arquivos. As provas usam --fpreal e são complementadas por testes de execução;
não constituem uma prova universal de IEEE 754 nem uma política financeira
uniforme para todos os valores não finitos.

## Validação consolidada

Em 07/12/2026, bash verify.sh com OpenJML 21.0.29, sem filtro de métodos e com
todas as partições de prova habilitadas, terminou com código 0:

- **165 métodos válidos**.
- **0 inválidos, 0 timeouts, 0 erros e 0 avisos**.
- **37 ignorados**: 24 exclusões preexistentes por skipesc e 13 métodos sem corpo
  (modelos ou abstratos). Não contam como métodos provados.
- **202 métodos carregados**, em 24 classes; execução de aproximadamente 91 segundos.

Não restam itens abertos nesta revisão do escopo especificado. Os limites de
biblioteca, I/O, concorrência e aritmética descritos acima continuam aplicáveis.
Relatório: [jml-verification-report.html](../reports/jml-verification-report.html).

A suíte Maven completa passou em uma cópia temporária do projeto: **98 testes,
0 falhas, 0 erros e 0 ignorados**. Essa cópia isola as gravações de arquivos feitas
por testes antigos. RemainingContractsTest acrescenta 9 casos de regressão para
as pendências desta revisão.
