#!/bin/bash

# ===================== CONFIG =====================
CLIENTS=32
REQS_PER_CLIENT=5000
PRODUCT="BenchProd"
LOG_DIR="tmp"
RESULTS="tmp/results_threadpool.csv"

# ==================================================

mkdir -p "$LOG_DIR"
echo "clients,reqs_per_client,total_reqs,time_seconds" > "$RESULTS"

run_client() {
    local id=$1
    local logfile="$LOG_DIR/client_${id}.log"

    (
        echo "-r user$id pass$id"
        echo "-l user$id pass$id"

        for ((i=1; i<=REQS_PER_CLIENT; i++)); do
            echo "-e $PRODUCT 1 10"
        done

        echo "-q"
    ) | java -cp "bin:src" client.Client -h -l "$logfile"
}


    START=$(date +%s.%N)

    # 2️⃣ Arranca clientes
    for ((c=1; c<=CLIENTS; c++)); do
        run_client "$c" &
        PIDS[$c]=$!
    done

    # 3️⃣ Espera clientes
    for pid in "${PIDS[@]}"; do
        wait "$pid"
    done

    END=$(date +%s.%N)
    ELAPSED=$(echo "$END - $START" | bc)

    TOTAL_REQS=$((CLIENTS * REQS_PER_CLIENT))
    echo "$CLIENTS,$REQS_PER_CLIENT,$TOTAL_REQS,$ELAPSED" >> "$RESULTS"

    echo "Tempo total: $ELAPSED segundos"


echo ""
echo "Teste concluído."
echo "Resultados em: $RESULTS"
