# SD-G8

Grupo 8:
* Juliana Sofia Vaz da Silva, a105572
* Sofia Beatriz Miranda Couto, a106925
* Sofia Margarida Rodrigues Freitas, a106798
* Soraia Filipa Ribeiro Pereira, a106806

## Setup
Para compilar o programa:
```
./run.sh compile
```

Para executar o servidor:
```
./run.sh server $D $S
```

Para executar o cliente:
```
./run.sh cliente
```
Alternativamente, pode-se incluir flags opcionais: -h para não imprimir as mensagens de debug e -l para salvar os tempos de resposta de cada pedido num ficheiro.
```
./run.sh cliente -h -l $logfilename
```

Para apagar os ficheiros compilados (.class) e de teste em [`bin`](bin) e [`tmp`](tmp):
```
./run.sh clean
```