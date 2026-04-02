#!/bin/bash

# ================= CONFIGURAÇÃO =================
LOCK_FILE="/tmp/notif_lock"

run_java_client() {
    local id=$1
    local tag=$2
    local logfile="tmp/client_${tag}_${id}.log"
    mkdir -p "$(dirname "$logfile")"
    java -cp "bin:src" client.Client -l "$logfile"
}
# ================================================

if [ "$#" -ne 1 ]; then
    echo "Uso: $0 <numero_de_clientes>"
    exit 1
fi

TOTAL_CLIENTS=$1
NUM_LISTENERS=$(( TOTAL_CLIENTS / 2 ))
NUM_WRITERS=$(( TOTAL_CLIENTS - NUM_LISTENERS ))

# 1. Cria o ficheiro de bloqueio para segurar os Listeners
touch "$LOCK_FILE"

echo "--- Teste de Notificações ($NUM_LISTENERS Listeners | $NUM_WRITERS Writers) ---"

# --- GRUPO 1: LISTENERS (Ficam à espera) ---
# Estes clientes entram, subscrevem e ficam ligados até tu dares ENTER no fim.
for (( c=1; c<=NUM_LISTENERS; c++ )); do
    (
        user="sub${c}"
        pass="pass${c}"
        echo "-r $user $pass"
        echo "-l $user $pass"
        
        # Subscrevem notificações
        echo "-n -s ProdConsec 3"
        echo "-n -p ProdSim1 ProdSim2"
        
        # ============================================================
        # PAUSA TÉCNICA (Loop de espera do lado do Cliente)
        # O cliente não envia comandos, mas continua a ouvir o servidor.
        # ============================================================
        while [ -f "$LOCK_FILE" ]; do
            sleep 1
        done
        sleep 2
        # Só sai daqui quando o lock file for removido (no passo final)
        echo "-q"
    ) | run_java_client $c "listener" &
    pids_l[$c]=$!
done

sleep 2 # Pequeno delay para garantir que os listeners fizeram login

# --- GRUPO 2: WRITERS (Geram eventos e saem) ---
echo ">> Listeners prontos. A gerar eventos para testar notificações..."
for (( c=1; c<=NUM_WRITERS; c++ )); do
    (
        user="pub${c}"
        pass="pass${c}"
        echo "-r $user $pass"
        echo "-l $user $pass"
        
        # Gera eventos para ativar a notificação consecutiva (-s)
        for i in {1..5}; do
            echo "-e ProdConsec 1 10"
            sleep 0.2
        done
        
        # Gera eventos para ativar a notificação simultânea (-p)
        echo "-e ProdSim1 1 50"
        echo "-e ProdSim2 1 50"
        sleep 5
        echo "-q"
    ) | run_java_client $c "writer" &
    pids_w[$c]=$!
done

# Esperamos apenas que os escritores acabem o trabalho deles
for pid in ${pids_w[*]}; do wait $pid; done

echo ">> Eventos enviados."

# ============================================================
# PAUSA DE INTERAÇÃO (Para mudares o dia no servidor)
# ============================================================
echo ""
echo "################################################################"
echo "#  PAUSA: Os Listeners continuam LIGADOS e conectados.         #"
echo "#                                                              #"
echo "#  1. Vai ao servidor e escreve '-c' para mudar o dia.         #"
echo "#  2. Podes verificar logs em 'tmp/' para ver se notificou.    #"
echo "#  3. Volta aqui e pressiona ENTER para encerrar os Listeners. #"
echo "################################################################"
read -p ">> Pressiona [ENTER] para terminar o teste..."

# 3. LIMPEZA
# Remove o bloqueio, permitindo que os listeners enviem "-q" e saiam
rm "$LOCK_FILE"

echo ">> A encerrar Listeners..."
for pid in ${pids_l[*]}; do wait $pid; done

echo "--- Teste Concluído ---"