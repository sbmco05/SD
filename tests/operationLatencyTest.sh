#!/bin/bash

# ============================================================
# USO:
#   ./op_latency_test.sh <num_clientes> <num_teste>
#
# TESTES:
#   1 -> Registo (-r)
#   2 -> Registo de eventos (-e)
#   3 -> Agregação (-a) (cache populada)
#   4 -> Filtro (-f)    (cache populada)
# ============================================================

NUM_CLIENTS=$1
TEST=$2

if [ $# -ne 2 ]; then
    echo "Uso: $0 <num_clientes> <num_teste (1-4)>"
    exit 1
fi

LOG_DIR="tmp/test$TEST"
mkdir -p "$LOG_DIR"

run_client() {
    local id=$1
    local logfile="$LOG_DIR/client_$id.log"

    java -cp "bin:src" client.Client -h -l "$logfile"
}

# ============================================================
# TESTE 1 — REGISTO
# ============================================================
if [ "$TEST" -eq 1 ]; then
    echo "--- TESTE 1: REGISTO ($NUM_CLIENTS clientes) ---"
    REQUEST_TYPE="P0"
    for ((c=1; c<=NUM_CLIENTS; c++)); do
        (
            echo "-r user$c pass$c"
            echo "-q"
        ) | run_client $c &
        pids[$c]=$!
    done

    for pid in ${pids[*]}; do wait $pid; done
fi

# ============================================================
# TESTE 2 — REGISTO DE EVENTOS
# ============================================================
if [ "$TEST" -eq 2 ]; then
    echo "--- TESTE 2: REGISTO DE EVENTOS ($NUM_CLIENTS clientes) ---"
    REQUEST_TYPE="P2"
    for ((c=1; c<=NUM_CLIENTS; c++)); do
        (
            echo "-r user$c pass$c"
            echo "-l user$c pass$c"
            echo "-e Produto1 1 10"
            sleep 2
            echo "-q"
        ) | run_client $c &
        pids[$c]=$!
    done

    for pid in ${pids[*]}; do wait $pid; done
fi

# ============================================================
# TESTES 3 e 4 — POPULAÇÃO DA CACHE
# ============================================================
if [ "$TEST" -eq 3 ] || [ "$TEST" -eq 4 ]; then
    echo "--- POPULAÇÃO DA CACHE (3000 eventos) ---"

    (
        echo "-r pop pop"
        echo "-l pop pop"
        for i in {1..3000}; do
            echo "-e Produto$((i%10)) 1 10"
        done
        sleep 5
        echo "-q"
    ) | run_client 0

    echo ""
    echo "####################################################"
    echo "#  Muda o dia no servidor (-c) e pressiona ENTER   #"
    echo "####################################################"
    read
fi

# ============================================================
# TESTE 3 — AGREGAÇÃO
# ============================================================
if [ "$TEST" -eq 3 ]; then
    echo "--- TESTE 3: AGREGAÇÃO ($NUM_CLIENTS clientes) ---"
    REQUEST_TYPE="P1"
    for ((c=1; c<=NUM_CLIENTS; c++)); do
        (
            echo "-l pop pop"
            echo "-a -q Produto1 1"
            sleep 2
            echo "-q"
        ) | run_client $c &
        pids[$c]=$!
    done

    for pid in ${pids[*]}; do wait $pid; done
fi

# ============================================================
# TESTE 4 — FILTRO
# ============================================================
if [ "$TEST" -eq 4 ]; then
    echo "--- TESTE 4: FILTRO ($NUM_CLIENTS clientes) ---"
    REQUEST_TYPE="P1"
    for ((c=1; c<=NUM_CLIENTS; c++)); do
        (
            echo "-l pop pop"
            echo "-f 1 Produto1 Produto2 Produto3 Produto4 Produto5"
            sleep 5
            echo "-q"
        ) | run_client $c &
        pids[$c]=$!
    done

    for pid in ${pids[*]}; do wait $pid; done
fi
sleep 3
# ============================================================
# CÁLCULO DO TEMPO MÉDIO
# ============================================================
echo ""
echo "--- TEMPO MÉDIO DE RESPOSTA ($REQUEST_TYPE) ---"

LOG_FILES=""
for ((i=1; i<=NUM_CLIENTS; i++)); do
    LOG_FILES+=" $LOG_DIR/*_${i}.log"
done

awk -v req="$REQUEST_TYPE" '
$0 ~ req {
    sum += $NF
    count++
}
END {
    if (count > 0)
        printf "Tempo médio: %.2f ms (%d pedidos)\n", sum/count, count
    else
        print "Nenhum pedido encontrado para", req
}
' $LOG_FILES
