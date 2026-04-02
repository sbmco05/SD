package client;

import java.io.File;
import java.io.FileWriter;
import java.net.Socket;

public class Client {
    public static void main(String[] args) {
        try {
            Socket socket = new Socket("localhost", 8080);
            ClientConnection connection = new ClientConnection(socket);
            Demultiplexer d = new Demultiplexer(connection);
            d.start();

            String logFileName = null;
            boolean debug = true;
            for (int i = 0; i < args.length; i++) {
                String a = args[i];
                if ("-h".equals(a)) {
                    debug = false;
                } else if ("-l".equals(a)) {
                    if (i + 1 < args.length) {
                        logFileName = args[i+1];
                        i++;
                    } 
                }
            }
            if (logFileName != null) {
                FileWriter writer = new FileWriter(new File(logFileName), false);
                writer.close();
            }

            ClientUI ui = new ClientUI(d, logFileName, debug);
            ui.iniciar();
            System.out.println("Cliente a encerrar.");
            connection.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
