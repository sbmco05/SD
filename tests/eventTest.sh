#!/bin/bash

# ================= CONFIGURAÇÃO =================
# Função auxiliar para invocar o cliente
# Agora aceita 2 argumentos: ID do cliente e a ETIQUETA do log (fase)
run_java_client() {
    local id=$1
    local tag=$2
    # O ficheiro terá o nome tipo: tmp/client_fase1_insert_1.log
    local logfile="tmp/client_${tag}_${id}.log"
    
    mkdir -p "$(dirname "$logfile")"
    java -cp "bin:src" client.Client -l "$logfile"
}
# ================================================

if [ "$#" -ne 1 ]; then
    echo "Uso: $0 <numero_de_clientes>"
    echo "Exemplos: $0 2, $0 8, $0 32, $0 48"
    exit 1
fi

NUM_CLIENTS=$1

# --- FASE 1: REGISTO DE EVENTOS ---
echo "--- FASE 1: A iniciar $NUM_CLIENTS clientes para INSERIR dados ---"

for (( c=1; c<=NUM_CLIENTS; c++ )); do
    (
        username="user${c}"
        pass="pass${c}"
        
        # 1. Autenticação
        echo "-r $username $pass"
        echo "-l $username $pass"
        
        # 2. Registar vários eventos
        for i in {1..10}; do
            prod_id=$(( (RANDOM % 5) + 1 ))
            qtd=$(( (RANDOM % 10) + 1 ))
            preco=$(( (RANDOM % 100) + 1 ))
            
            echo "-e Produto$prod_id $qtd $preco"
        done
        sleep 2
        # 3. Sair
        echo "-q"
    ) | run_java_client $c "fase1_insert" &  # <--- Note a etiqueta "fase1_insert"
    
    pids[$c]=$!
done

# Esperar que a inserção termine
for pid in ${pids[*]}; do wait $pid; done
echo ">> Fase 1 concluída. Logs guardados em tmp/client_fase1_insert_*.log"

# --- PAUSA PARA MUDANÇA DE DIA ---
echo ""
echo "################################################################"
echo "#  IMPORTANTE: Vai ao terminal do SERVIDOR e escreve '-c'      #"
echo "#  para avançar o dia, caso contrário as agregações falharão.  #"
echo "################################################################"
read -p ">> Pressiona [ENTER] aqui quando tiveres mudado o dia no servidor..."

# --- FASE 2: CONSULTA (Agregação e Filtro) ---
echo "--- FASE 2: A iniciar clientes para CONSULTAR dados (Agregação/Filtro) ---"

unset pids
for (( c=1; c<=NUM_CLIENTS; c++ )); do
    (
        username="user${c}"
        pass="pass${c}"

        # 1. Login (o registo já foi feito na fase 1)
        echo "-l $username $pass"
        
        # 2. Pedir Agregações (-a)
        echo "-a -q Produto1 5" 
        echo "-a -m Produto2 5"

        # 3. Pedir Filtros (-f)
        echo "-f 1 Produto1 Produto2"
        sleep 2
        # 4. Sair
        echo "-q"
    ) | run_java_client $c "fase2_query" &  # <--- Note a etiqueta "fase2_query"
    
    pids[$c]=$!
done

for pid in ${pids[*]}; do wait $pid; done

echo "--- Teste de Eventos Concluído. ---"
echo "Verifica os logs:"
echo "  Inserção: tmp/client_fase1_insert_*.log"
echo "  Consulta: tmp/client_fase2_query_*.log"