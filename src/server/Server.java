package server;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.Scanner;

import server.Database.ServerDatabase;
import server.ServerWorker;

public class Server {
    private ServerSocket serverSocket;
    private final ServerDatabase db;
    private final ThreadPool tp;
    private final int port;
    private  boolean running = false;

    public Server(int port, int maxThreads, int S, int D) {
        this.port = port;
        this.tp = new ThreadPool(maxThreads);
        this.db = new ServerDatabase(S, D);
    }

    public void start(){
        this.running = true;
        inputThread();
        try{
            this.serverSocket = new ServerSocket(this.port);
            while(this.running){
                try {
                    Socket clientSocket = serverSocket.accept();
                    new Thread(new ServerWorker(clientSocket, this.db, this.tp)).start();
                } catch (Exception e) {
                    if (!this.running) {
                        break;
                    }
                    else e.printStackTrace();
                }
            }
        }catch(Exception e){
            e.printStackTrace();
        }
    }
    public void inputThread() {
        Thread inputThread = new Thread(() -> {
            try {
                Scanner scanner = new Scanner(System.in);
                while (true) {
                    String line = scanner.nextLine().trim();
                    if (line.equalsIgnoreCase("-c")) {
                        this.db.changeDay();
                    } else if (line.equalsIgnoreCase("-q")) {
                        break;
                    }
                }
                this.running = false;
                scanner.close();
                this.serverSocket.close();
                tp.shutdown();
                System.out.println("Servidor a encerrar.");
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        inputThread.start();
    }
    public static void main(String[] args) {
        int port = 8080;
        int maxThreads = 8;
        int S = 10;
        int D = 30;

        if (args.length >= 1) {
            D = Integer.parseInt(args[0]);
            if (args.length >= 2) {
                S = Integer.parseInt(args[1]);
            }
        }
        System.out.println("Servidor a iniciar na porta " + port + " com " + maxThreads + " threads, S=" + S + " e D=" + D);
        Server server = new Server(port, maxThreads, S, D); 
        server.start();
    }
}
