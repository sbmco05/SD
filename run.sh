
compile () {
    javac -d bin -cp ".:src" src/server/Server.java src/server/*.java src/client/Client.java src/client/*.java
}
#run server
run_server() {
    local D="$1"
    local S="$2"
    java -cp "bin:src" server.Server "$D" "$S"
}


#run client (optional log path argument)
# run client (optional log path argument, optional debug flag)
run_client() {
    local logfile="${1:-tmp/client.log}"
    local hide_flag="$2"   # pode ser "-h" ou vazio

    mkdir -p "$(dirname "$logfile")"

    java -cp "bin:src" client.Client \
        -l "$logfile" \
        $hide_flag
}


clean() {
    rm -rfv bin/*
    rm -rfv tmp/*
}

case "$1" in
    server) run_server "$2" "$3";;
    client)
        # $2 -> logfile
        # $3 -> -h (opcional)
        run_client "$2" "$3"
        ;;
    compile) compile;;
    clean) clean;;
    *)
        echo "  Uso: $0 {server|client|compile| c}"
        exit 1
        ;;
esac