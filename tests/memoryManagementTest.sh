#!/bin/bash

# ================= CONFIGURAÇÃO =================
run_java_client() {
    local id=$1
    local tag=$2
    local logfile="tmp/memory_${tag}_${id}.log"
    mkdir -p "$(dirname "$logfile")"
    # Redirecionamos o stderr para o log também para ver erros de java
    java -cp "bin:src" client.Client "$logfile" 2>> "$logfile"
}
# ================================================

if [ "$#" -ne 1 ]; then
    echo "Uso: $0 <numero_de_clientes_por_cenario>"
    exit 1
fi

NUM_PER_SCENARIO=$1

echo "--- FASE 0: PREPARAÇÃO DE DADOS ---"
# Criamos um cliente para inserir dados nos dias 1, 2 e 3
# Nota: Este passo assume que você mudará o dia no servidor quando solicitado
(
    echo "-r admin pass"
    echo "-l admin pass"
    for i in {1..5}; do echo "-e Produto1 10 20.0"; done
    echo ">> Dados para o DIA ATUAL inseridos. Mude o dia no servidor (-c) e pressione ENTER."
)

echo "--- FASE A: CACHE HIT (Dias 1 e 2) ---"
for (( c=1; c<=NUM_PER_SCENARIO; c++ )); do
    (
        echo "-r userA_$c pass"
        echo "-l userA_$c pass"
        for i in {1..15}; do
            day=$(( (i % 2) + 1 ))
            echo "-a -q Produto1 $day"
            sleep 0.1 # Pequeno intervalo para não sobrecarregar o buffer local
        done
        sleep 10 # ESPERA CRUCIAL: dá tempo para as threads receberem as respostas
        echo "-q"
    ) | run_java_client $c "CACHE_HIT" &
done

echo "--- FASE B: CACHE MISS / THRASHING (Dias 1 e 3) ---"
for (( c=1; c<=NUM_PER_SCENARIO; c++ )); do
    (
        echo "-r userB_$c pass"
        echo "-l userB_$c pass"
        for i in {1..15}; do
            if (( i % 2 == 0 )); then day=1; else day=3; fi
            echo "-a -q Produto1 $day"
            sleep 0.1
        done
        sleep 10 # ESPERA CRUCIAL
        echo "-q"
    ) | run_java_client $c "CACHE_MISS" &
done

wait
echo "--- Teste de Gestão de Memória Concluído ---"
echo "Verifique os ficheiros em tmp/ (ex: cat tmp/memory_CACHE_HIT_1.log)"