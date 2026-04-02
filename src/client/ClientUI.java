package client;

import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import common.Message;
import common.replies.AggregationReplyA;
import common.replies.AggregationReplyM;
import common.replies.AggregationReplyQ;
import common.replies.AggregationReplyV;
import common.replies.ErrorReply;
import common.replies.FilterReply;
import common.replies.NotificationConsecutiveReply;
import common.replies.Reply;
import common.requests.AddEventRequest;
import common.requests.AggregationRequest;
import common.requests.AuthenticationRequest;
import common.requests.FilterRequest;
import common.requests.NotificationRequest;
import server.Database.Event;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class ClientUI {

    private final Scanner scanner = new Scanner(System.in);
    private final Demultiplexer demultiplexer;
    private boolean loggedIn = false;
    private String logFileName = null;
    private final ReentrantLock logFileLock = new ReentrantLock();
    private boolean debug = false;
    

    public ClientUI(Demultiplexer demultiplexer, String logFileName, boolean debug) {
        this.demultiplexer = demultiplexer;
        this.logFileName = logFileName;
        this.debug = debug;
    }

    public void iniciar() {
        try {
            printAutenticarUso();
            autenticar();

            this.scanner.close();
            this.demultiplexer.close();
        } catch (IOException e) {
            if(this.debug) System.out.print("Erro na comunicação com o servidor.\n");
            e.printStackTrace();
        }
    }

    private void printAutenticarUso() throws IOException {
        if(this.debug) System.out.print("""
                \n\n\n><><><><><><><><><><><><><><><><><><><><><><><>
                            G U I Ã O  D E  U S O                                                              
                ><><><><><><><><><><><><><><><><><><><><><><><>\n""");
        if(this.debug) System.out.println("-r <username> <password> : registar.");
        if(this.debug) System.out.println("-l <username> <password> : fazer login.");
        if(this.debug) System.out.println("-u                       : obter guião de uso.");
        if(this.debug) System.out.println("-q                       : sair.\n");
    }

    private void autenticar() throws IOException {
        boolean autenticado = false;
        while (!autenticado) {
            String command = this.scanner.nextLine().trim();
            String[] args = command.split(" ");
            if (args.length == 0 || 
                    ((args[0].equals("-r") || args[0].equals("-l")) && args.length < 3)) {
                if(this.debug) System.out.print("Comando inválido. -u para obter uso.\n");
                continue;
            }
            switch (args[0]) {
                case "-r" -> {
                    register(args[1], args[2]);
                }
                case "-l" -> {
                    autenticado = login(args[1], args[2]);
                    if(autenticado) {
                        this.loggedIn = true;
                        printUsage();
                        handlingCommands();
                        return;                    
                    }
                }
                case "-u" -> {
                    printAutenticarUso();
                }
                case "-q" -> {
                    if(this.debug) System.out.print("Sessão encerrada.\n");
                    return;
                }
                default -> {
                    if(this.debug) System.out.print("Opção inválida, -u para obter uso.\n");
                }
            }
        }
        return;
    }
    public void register(String username, String password) {
        AuthenticationRequest req = new AuthenticationRequest(username, password, true);
        int id = demultiplexer.conn.getId();
        req.setId(id);
        try{
            long sentTime = System.currentTimeMillis();
            this.demultiplexer.send(req);
        
            Message resposta = this.demultiplexer.receive(id); 
            long receivedTime = System.currentTimeMillis();

            if(resposta instanceof Reply){
                Reply respostaCast = (Reply) resposta;
                if (respostaCast.success()) {
                    if(this.debug) System.out.print("Utilizador registado com sucesso.\n");
                } else {
                    if(this.debug) System.out.print("Registo inválido. O utilizador já existe.\n");
                }
            }
            saveExecutionTime(id, sentTime, receivedTime);
        } catch (Exception e){
            if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + ".\n");
            e.printStackTrace();
        }
    }

    public boolean login(String username, String password) {
        AuthenticationRequest req = new AuthenticationRequest(username, password, false);
        int id = demultiplexer.conn.getId();
        req.setId(id);
        try{
            long sentTime = System.currentTimeMillis();
            this.demultiplexer.send(req);
        
            Message resposta = this.demultiplexer.receive(id); 
            long receivedTime = System.currentTimeMillis();

            if(resposta instanceof Reply){
                Reply respostaCast = (Reply) resposta;
                if (respostaCast.success()) {
                    if(this.debug) System.out.print("Autenticação bem sucedida.\n");
                    return true;
                } else {
                    if(this.debug) System.out.print("Credenciais inválidas.\n");
                    return false;
                }
            }
            saveExecutionTime(id, sentTime, receivedTime);
        } catch (Exception e){
            e.printStackTrace();
        }
        return false;
    }

    public void printUsage() {
        if(this.debug) System.out.print("""
                \n\n\n><><><><><><><><><><><><><><><><><><><><><><><>><><><><><><><><><><><><><><><><><><><><><><><>><><><><><><><><><><><><><
                                                                    G U I Ã O   D E   U S O                                                              
                ><><><><><><><><><><><><><><><><><><><><><><><>><><><><><><><><><><><><><><><><><><><><><><><>><><><><><><><><><><><><><\n""");
        if(this.debug) System.out.println("-e <nome_produto> <quantidade> <preço>      : Registar um evento de venda.");
        if(this.debug) System.out.println("-a <tipo_agregação> <nome_produto> <n_dias> : Consultar uma agregação de um produto nos últimos n dias.");
        if(this.debug) System.out.println("                                              Tipos de agregação:");
        if(this.debug) System.out.println("                                                -q : Quantidade vendida.");
        if(this.debug) System.out.println("                                                -v : Volume de vendas.");
        if(this.debug) System.out.println("                                                -m : Preço médio de venda.");
        if(this.debug) System.out.println("                                                -x : Preço máximo de venda.");
        if(this.debug) System.out.println("-f <n> <produto1> <produto2> ...            : Consultar eventos filtrados de produtos no n dia anterior.");
        if(this.debug) System.out.println("-n <tipo_notificação> <parâmetros>          : Adicionar uma notificação.");
        if(this.debug) System.out.println("                                              Tipos de notificação:");
        if(this.debug) System.out.println("                                                -p <produto1> <produto2> : Notificação de vendas simultâneas de dois produtos.");
        if(this.debug) System.out.println("                                                -s <produto> <n_vendas>  : Notificação de n vendas consecutivas de um produto.");
        if(this.debug) System.out.println("-u                                          : Obter guião de uso.");
        if(this.debug) System.out.println("-q                                          : Terminar a sessão e sair.\n");
    }

    public void handlingCommands() {
        while (this.loggedIn) {
            String command = this.scanner.nextLine().trim();
            String[] args = command.split(" ");
            if (args.length == 0) {
                if(this.debug) System.out.print("Comando inválido.- Escreva -u para ver guião de uso.\n");
            } 
            switch (args[0]) {
                case "-e" -> {
                    if (args.length != 4) {
                        if(this.debug) System.out.print("Número inválido de argumentos para registo de evento. Uso: -e <nome_produto> <quantidade> <preço>\n");
                        break;
                    }
                    try {
                        Integer.parseInt(args[2]);
                        Float.parseFloat(args[3]);
                    } catch (NumberFormatException e) {
                        if(this.debug) System.out.print("Tipo inválido de argumento. Uso: -e <nome_produto> <quantidade> <preço>\n");
                        break;
                    }
                    registerEvent(args[1], Integer.parseInt(args[2]), Float.parseFloat(args[3]));
                }
                case "-a" -> {
                    switch (args [1]) {
                        case "-q" -> {
                            if (args.length != 4) {
                                if(this.debug) System.out.print("Número inválido de argumentos para agregação. Uso: -a -q <nome_produto> <n_dias>\n");
                                break;
                            }
                            String productName = args[2];
                            int days = Integer.parseInt(args[3]);
                            AggregationRequest req = new AggregationRequest(productName, days, AggregationRequest.tipoConsulta.sales_quantity);
                            quantitySoldProduct(req);
                        }
                        case "-v" -> {
                            if (args.length != 4) {
                                if(this.debug) System.out.print("Número inválido de argumentos para agregação. Uso: -a -v <nome_produto> <n_dias>\n");
                                break;
                            }
                            String productName = args[2];
                            int days = Integer.parseInt(args[3]);
                            AggregationRequest req = new AggregationRequest(productName, days, AggregationRequest.tipoConsulta.volume);
                            volumeProduct(req);
                        }
                        case "-m" -> {
                            if (args.length != 4) {
                                if(this.debug) System.out.print("Número inválido de argumentos para agregação. Uso: -a -m <nome_produto> <n_dias>\n");
                                break;
                            }
                            String productName = args[2];
                            int days = Integer.parseInt(args[3]);
                            AggregationRequest req = new AggregationRequest(productName, days, AggregationRequest.tipoConsulta.average_sale_price);
                            averagePriceProduct(req);
                        }
                        case "-x" -> {
                            if (args.length != 4) {
                                if(this.debug) System.out.print("Número inválido de argumentos para agregação. Uso: -a -x <nome_produto> <n_dias>\n");
                                break;
                            }
                            String productName = args[2];
                            int days = Integer.parseInt(args[3]);
                            AggregationRequest req = new AggregationRequest(productName, days, AggregationRequest.tipoConsulta.max_sale_price);
                            maximumPriceProduct(req);
                        }
                        default -> {
                            if(this.debug) System.out.print("Tipo de agregação inválido. -u para obter uso.\n");
                        }
                    }
                }
                case "-f" -> {
                    if (args.length < 3) {
                        if(this.debug) System.out.print("Número inválido de argumentos para filtrar eventos. Uso: -f <n_dias> [<produto1> <produto2> ...]\n");
                        break;
                    }
                    Set<String> products = new HashSet<>();
                    int day = Integer.parseInt(args[1]);
                    for (int i = 2; i < args.length; i++) {
                        products.add(args[i]);
                    }
                    nDaysBfrEvents(products, day);
                }
                case "-n" -> {
                    if (args.length != 4) {
                        if(this.debug) System.out.print("Número inválido de argumentos para operação -n. -u para obter uso.\n");
                        break;
                    }
                    switch (args[1]) {
                        case "-p" -> {
                            if (args.length != 4) {
                                if(this.debug) System.out.print("Número inválido de argumentos para notificação de vendas simultâneas. Uso: -n -p <produto1> <produto2>\n");
                                break;
                            }
                            String product1 = args[2];
                            String product2 = args[3];
                            notifProducts(product1, product2);
                        }
                        case "-s" -> {
                            if (args.length != 4) {
                                if(this.debug) System.out.print("Número inválido de argumentos para notificação de vendas consecutivas. Uso: -n -s <produto> <n_vendas>\n");
                                break;
                            }
                            String product = args[2];
                            int nSales = Integer.parseInt(args[3]);
                            notifSales(product, nSales);
                        }
                        default -> {
                            if(this.debug) System.out.print("Tipo de notificação inválido. -u para obter uso.\n");
                        }
                    }
                    
                }
                case "-u" -> {
                    printUsage();
                }
                case "-q" -> {
                    if(this.debug) System.out.print("Sessão encerrada.\n");
                    this.loggedIn = false;
                    return;
                }
                default -> {
                    if(this.debug) System.out.print("Comando inválido. -u para obter uso.\n");
                }
            }
        }
    }
    
    public void registerEvent(String productName, int quantity, float price) {
        AddEventRequest req = new AddEventRequest(productName, quantity, price);
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do pedido de registo de venda: " + id +" porta: " + demultiplexer.conn.getOwnPort());
        
        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                this.demultiplexer.send(req);
            
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();

                if(resposta instanceof Reply){
                    Reply respostaCast = (Reply) resposta;
                    if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                    if (respostaCast.success()) {
                        if(this.debug) System.out.print("Registo de venda efetuado com sucesso!\n");
                    } else {
                        if(this.debug) System.out.print("Registo inválido!\n");
                    }
                }
                saveExecutionTime(id, sentTime, receivedTime);
            } catch (IOException | InterruptedException e) {
                if(this.debug) System.out.print("Erro ao comunicar com o servidor.\n");
                if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + " porta: " + demultiplexer.conn.getOwnPort() + ".\n");
            // e.printStackTrace();
            }
        });
        pedido.start();
    }

    public void nDaysBfrEvents(Set<String> products, int day) {

        FilterRequest req = new FilterRequest(day, products);
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do pedido de consulta de eventos: " + id +" porta: " + demultiplexer.conn.getOwnPort());

        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                this.demultiplexer.send(req);
            
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();
                if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                if(resposta instanceof FilterReply){
                    FilterReply filterReply = (FilterReply) resposta;
                    List<Event> events = new ArrayList<>(filterReply.getEvents());
                printVendasDia(events);
                } else if (resposta instanceof ErrorReply) {
                    ErrorReply errorReply = (ErrorReply) resposta;
                    if(this.debug) System.out.print("Erro no pedido " + id + ": " + errorReply.getErrorMessage() + "\n");
                } else {
                if(this.debug) System.out.print("Erro ao receber resposta do servidor.\n");
                }
                saveExecutionTime(id, sentTime, receivedTime);
            } catch (IOException | InterruptedException e) {
                if(this.debug) System.out.print("Erro ao comunicar com o servidor.\n");
                if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + "porta: " + demultiplexer.conn.getOwnPort() + ".\n");
            e.printStackTrace();
            }
        });
        pedido.start();
    }

    public void notifProducts(String product1, String product2) {
        NotificationRequest req = new NotificationRequest(product1, product2);
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do pedido: " + id +" porta: " + demultiplexer.conn.getOwnPort());

        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                demultiplexer.send(req);
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();

                if(resposta instanceof Reply){
                    Reply respostaCast = (Reply) resposta;
                    if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                    if (respostaCast.success()) {
                        if(this.debug) System.out.print(product1 + " e " + product2 + " foram vendidos!\n");
                    } else {
                        if(this.debug) System.out.print("Mudança de dia: " + product1 + " e " + product2 + " não foram vendidos!\n");
                    }
                } else if (resposta instanceof ErrorReply) {
                    ErrorReply errorReply = (ErrorReply) resposta;
                    if(this.debug) System.out.print("Erro no pedido " + id + ": " + errorReply.getErrorMessage() + "\n");
                }
                saveExecutionTime(id, sentTime, receivedTime);
            } catch (IOException | InterruptedException e) {
                if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + "porta: " + demultiplexer.conn.getOwnPort() + ".\n");
            e.printStackTrace();
            }
        });
        pedido.start();
    }

    public void notifSales(String product, int nSales) {
        NotificationRequest req = new NotificationRequest(product, nSales);
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do pedido: " + id +" porta: " + demultiplexer.conn.getOwnPort());

        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                demultiplexer.send(req);
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();

                if(resposta instanceof NotificationConsecutiveReply){
                    NotificationConsecutiveReply respostaCast = (NotificationConsecutiveReply) resposta;
                    if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                    if (respostaCast.getProductName() != null) {
                        if(this.debug) System.out.print(respostaCast.getProductName() + " foi vendido " + nSales + " vezes consecutivas\n");
                    } else {
                        if(this.debug) System.out.print("Mudança de dia: " + product + " não foi vendido " + nSales + " vezes consecutivas.\n");
                    }
                } else if (resposta instanceof ErrorReply) {
                    ErrorReply errorReply = (ErrorReply) resposta;
                    if(this.debug) System.out.print("Erro no pedido " + id + ": " + errorReply.getErrorMessage() + "\n");
                }
                saveExecutionTime(id, sentTime, receivedTime);
            } catch (IOException | InterruptedException e) {
                if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + "porta: " + demultiplexer.conn.getOwnPort() + ".\n");
            e.printStackTrace();
            }
        });
        pedido.start();
    }


    public void quantitySoldProduct(AggregationRequest req) {
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do pedido: " + id);

        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                demultiplexer.send(req);
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();

                if(resposta instanceof AggregationReplyQ){
                    AggregationReplyQ respostaCast = (AggregationReplyQ) resposta;
                    if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                    if(this.debug) System.out.print("Quantidade vendida do produto " + req.getProduct() + " nos últimos " + req.getNumDays() + " dias: " + respostaCast.getSalesQuantity() + "\n");
                } else if (resposta instanceof ErrorReply) {
                    ErrorReply errorReply = (ErrorReply) resposta;
                    if(this.debug) System.out.print("Erro no pedido " + id + ": " + errorReply.getErrorMessage() + "\n");
                }
                saveExecutionTime(id, sentTime, receivedTime);
            } catch (IOException | InterruptedException e) {
                if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + "porta: " + demultiplexer.conn.getOwnPort() + ".\n");
            e.printStackTrace();
            }
        });
        pedido.start();
    }

    public void volumeProduct(AggregationRequest req){
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do: " + id);

        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                demultiplexer.send(req);
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();

                if(resposta instanceof AggregationReplyV){
                    AggregationReplyV respostaCast = (AggregationReplyV) resposta;
                    if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                    if(this.debug) System.out.print("Voluma de vendas do produto " + req.getProduct() + " nos últimos " + req.getNumDays() + " dias: " + respostaCast.getVolume() + "\n");
                } else if (resposta instanceof ErrorReply) {
                    ErrorReply errorReply = (ErrorReply) resposta;
                    if(this.debug) System.out.print("Erro no pedido " + id + ": " + errorReply.getErrorMessage() + "\n");
                }
                saveExecutionTime(id, sentTime, receivedTime);
                } catch (IOException | InterruptedException e) {
                    if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + ".\n");
            e.printStackTrace();
                }
        });
        pedido.start();
    }

    public void averagePriceProduct(AggregationRequest req){
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do pedido: " + id);

        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                demultiplexer.send(req);
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();

                if(resposta instanceof AggregationReplyA){
                    AggregationReplyA respostaCast = (AggregationReplyA) resposta;
                    if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                    if(this.debug) System.out.print("Preço médio de venda do produto " + req.getProduct() + " nos últimos " + req.getNumDays() + " dias: " + respostaCast.getAverageSalePrice() + "\n");
                } else if (resposta instanceof ErrorReply) {
                    ErrorReply errorReply = (ErrorReply) resposta;
                    if(this.debug) System.out.print("Erro no pedido " + id + ": " + errorReply.getErrorMessage() + "\n");
                }
                saveExecutionTime(id, sentTime, receivedTime);
                } catch (IOException | InterruptedException e) {
                    if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + ".\n");
            e.printStackTrace();
                }
        });
        pedido.start();
    }

    public void maximumPriceProduct(AggregationRequest req){
        int id = demultiplexer.conn.getId();
        req.setId(id);
        if(this.debug) System.out.println("ID do pedido: " + id);

        Thread pedido = new Thread(() -> {
            try {
                long sentTime = System.currentTimeMillis();
                demultiplexer.send(req);
                Message resposta = this.demultiplexer.receive(id); 
                long receivedTime = System.currentTimeMillis();

                if(resposta instanceof AggregationReplyM){
                    AggregationReplyM respostaCast = (AggregationReplyM) resposta;
                    if(this.debug) System.out.print("Resposta a pedido " + id + " recebida: ");
                    if(this.debug) System.out.print("Preço de venda máximo do produto " + req.getProduct() + " nos últimos " + req.getNumDays() + " dias: " + respostaCast.getMaxSalePrice() + "\n");
                } else if (resposta instanceof ErrorReply) {
                    ErrorReply errorReply = (ErrorReply) resposta;
                    if(this.debug) System.out.print("Erro no pedido " + id + ": " + errorReply.getErrorMessage() + "\n");
                }
                saveExecutionTime(id, sentTime, receivedTime);
                } catch (IOException | InterruptedException e) {
                    if(this.debug) System.out.print("Erro ao receber resposta de pedido de ID " + id + ".\n");
            e.printStackTrace();
                }
        });
        pedido.start();
    }

    public void printVendasDia(List<Event> events){
        if(events.isEmpty()){
            if(this.debug) System.out.print("Nenhuma venda registada para os produtos indicados nesse dia.\n");
            return;
        }
        for (Event event : events){
            int quantity = event.getQuantity();
            float price = event.getPrice();
            if(this.debug) System.out.print("\t- " + event.getName() + ": " + quantity + " unidades vendidas. Preço: " + price + "€\n");
        }
    }


    private Float lerFloat(){
        while (true) {
            try {
                return Float.parseFloat(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                if(this.debug) System.out.print("Tipo inválido, tente novamente. ");
            }
        }
    }

    private int lerInt(){
        while (true) {
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                if(this.debug) System.out.print("Tipo inválido, tente novamente. ");
            }
        }
    }

    void saveExecutionTime(int idPedido, long startTime, long endTime) {
        if (this.logFileName == null) {
            return;
        }
        long duration = endTime - startTime;
        this.logFileLock.lock();
        try {
            FileWriter writer = new FileWriter(this.logFileName, true);
            writer.write("P" + idPedido + " - ");
            writer.write(duration + "\n");
            writer.close();
        } catch (IOException e) {
            if(this.debug) System.out.print("Erro ao salvar tempo de execução no ficheiro de log.\n");
            e.printStackTrace();
        }
        finally {
            this.logFileLock.unlock();
        }
    }

}