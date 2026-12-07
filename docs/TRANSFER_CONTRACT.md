# Contrato das transferências

`AccountManager.transfer` exige identificadores não nulos. O contrato distingue:

- Valor não positivo, NaN ou infinito: InvalidAmountException, sem alterar estado.
- Valor válido e conta inexistente ou duas chaves da mesma conta:
  IllegalArgumentException, sem alterar estado.
- Duas contas distintas e valor positivo finito: no retorno normal, saldo de
  origem = saldo anterior - valor; saldo de destino = saldo anterior + valor.
  Só esses dois saldos e a saída de console podem mudar no modelo JML.
- Exceções bancárias ou RuntimeException durante saque, depósito ou atualização
  dos arquivos: ambos os saldos em memória voltam aos valores anteriores.
  O cadastro e as demais contas são preservados.

A restauração copia snapshots obtidos dentro dos locks. Não usa a operação
inversa `(saldo - valor) + valor`, que pode perder precisão. Os testes com 0.1 e
-0.0 verificam os bits dos saldos restaurados, além das falhas de saque, depósito
e persistência. Não se promete conservação exata da soma dos dois saldos em
operações double bem-sucedidas: cada cálculo continua sujeito a arredondamento.

## Limites da garantia

- A prova ESC é sequencial e usa `--fpreal`; não demonstra ausência de corridas.
  Os locks existentes não constituem uma prova de sincronização com todos os
  demais métodos do sistema.
- FileOperations usa `skipesc`; seus contratos são uma fronteira confiável.
  Arquivos não fazem parte do estado modelado pelo JML. As duas gravações não
  são atômicas, e FileOperations captura IOException internamente. Um retorno
  normal de transfer não garante persistência durável; uma exceção de execução
  pode deixar um arquivo já atualizado mesmo com os saldos em memória restaurados.
- Os testes de transfer usam FileOperations simulado: validam efeitos em memória
  e tentativas de persistência sem modificar os arquivos de dados do projeto.
- A restauração pressupõe que as subclasses respeitem o contrato de setBalance.
  Não cobre falhas fatais da JVM (`Error`), encerramento do processo ou energia.
