package server;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.nio.Buffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import javax.management.Notification;
import common.Message;
import common.UnknownMessageException;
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
import common.requests.AggregationRequest.tipoConsulta;
import common.requests.FilterRequest;
import common.requests.NotificationRequest;
import server.Database.Event;
import server.Database.ServerDatabase;
import server.Database.UserAuthenticationException;

public class ServerWorker implements Runnable {
    private ServerDatabase db;
    private ThreadPool tp;
    private boolean running = false;
    private Socket s;
    //private int pending = 0;
    //private ReentrantLock pendingLock = new ReentrantLock();
    private Deque<Message> replies = new ArrayDeque<>();
    ReentrantLock repliesLock = new ReentrantLock();
    Condition hasReplies = repliesLock.newCondition();

    public ServerWorker(Socket s, ServerDatabase db, ThreadPool tp) {
        this.s = s;
        this.db = db;
        this.tp = tp;
    }

    public void run() {
        try {
            DataInputStream in = new DataInputStream(this.s.getInputStream());
            DataOutputStream out = new DataOutputStream(this.s.getOutputStream());
        boolean stop = false, regSuccess = false, authSuccess = false, success = false;
        while (!stop) {
            try {
                Message message = Message.deserialize(in);
                if (message instanceof AuthenticationRequest) {
                    AuthenticationRequest credentials = (AuthenticationRequest) message;
                    if(credentials.isRegistration()) {
                        System.out.flush();
                        try {
                            this.db.addUser(credentials.getUsername(), credentials.getPassword());
                            regSuccess = true;
                            success = regSuccess;
                            System.out.println("Utilizador " + credentials.getUsername() + " registado.");
                        } catch (UserAuthenticationException e) {
                            System.out.println("Registo falhado para o utilizador: " + credentials.getUsername());
                            regSuccess = false;
                            success = false;
                        }
                    } else {
                        authSuccess = this.db.authenticateUser(credentials.getUsername(), credentials.getPassword());
                        success = authSuccess;
                        System.out.println("Utilizador " + credentials.getUsername() + " authenticated.");
                        
                    }
                    
                    Reply reply = new Reply(success);
                    reply.setId(message.getId());
                    reply.serialize(out);
                    out.flush();
                    System.out.println("Resposta de autenticacao enviada: " + success);
                    System.out.flush();
                    if(authSuccess) {
                        stop = true;
                    }
                }
            } catch (EOFException e) {
                stop = true;
            } catch (IOException e) {
                e.printStackTrace();
            } catch (UnknownMessageException e) {
                int id = Integer.valueOf(e.getMessage());
                ErrorReply errorReply = new ErrorReply(id, "Tipo de mensagem desconhecido recebido.");
                errorReply.setId(id);
                errorReply.serialize(out);
                out.flush();
            }
        }
        if(authSuccess) {
            Thread replyThread = new Thread(() -> {
                    try {
                        sendReplyLoop(out);
                    } catch (IOException | InterruptedException e) {
                        e.printStackTrace();
                        return;
                    }
            });
            this.running = true;
            replyThread.start();

            while (running) {
                try {
                    Message message = Message.deserialize(in);
                    int id = message.getId();
                    System.out.println("Adicionado pedido com o ID " + id + " para o thread pool, cliente: " + this.s.getPort());

                    if (message instanceof NotificationRequest) { // se os pedidos forem bloqueantes cria uma thread separada
                        Thread blockingThread = new Thread(() -> {
                            treatRequest(message);
                        });
                        blockingThread.start();
                    }
                    else tp.execute(() -> treatRequest(message)); // senão utiliza as da thread pool
                } catch(EOFException e) {
                    running = false;
                    System.out.println("Cliente desconectado: " + this.s.getInetAddress().getHostAddress());
                } catch (IOException e) {
                    e.printStackTrace();
                } catch (UnknownMessageException e) {
                    int id = Integer.valueOf(e.getMessage());
                    ErrorReply errorReply = new ErrorReply(id, "Tipo de mensagem desconhecido recebido.");
                    this.repliesLock.lock();
                    try {
                        this.replies.add(errorReply);
                        this.hasReplies.signal();;
                    } finally {
                        this.repliesLock.unlock();
                    }
                }
            }
        }
        this.repliesLock.lock();
        try {
            this.running = false;
            this.hasReplies.signal();;
        } finally {
            this.repliesLock.unlock();
        }
        this.s.shutdownInput();
        this.s.shutdownOutput();
        this.s.close();
        System.out.println("Conexão com o cliente fechada.");
        } catch(IOException e) {
            return;
        }
    }

    private void sendReplyLoop(DataOutputStream out) throws IOException, InterruptedException {
        try {
            while (true) {
                Message message;

                this.repliesLock.lock();
                try {
                    while (replies.isEmpty() && running) {
                        hasReplies.await();
                    }

                    if (!running && replies.isEmpty()) {
                        return;
                    }
                    message = replies.removeFirst();
                } finally {
                    repliesLock.unlock();
                }
                out.flush();
                message.serialize(out);
                System.out.println("Foi enviada uma resposta com o ID " + message.getId() + " para o cliente: " + s.getPort());
            }
        } catch (InterruptedException ignored) {
        } catch (IOException e) {
            System.out.println("Erro ao enviar resposta: " + e.getMessage());
        }
    }

    private void treatRequest(Message message) {
        Message reply = null;
        try {
        if(message instanceof AddEventRequest) {
            AddEventRequest addReq = (AddEventRequest) message;
            this.db.addEvent(addReq.getProduct(), addReq.getStockQuantity(), addReq.getPrice());
            reply = new Reply(true);
        }

        else if(message instanceof AggregationRequest) {
            AggregationRequest aggReq = (AggregationRequest) message;
            tipoConsulta type = aggReq.getOption();
            String product = aggReq.getProduct();
            int d = aggReq.getNumDays();

            switch (type) {
                case sales_quantity:
                    int qty = this.db.getSalesQuantity(product, d);
                    reply = new AggregationReplyQ(qty);
                    break;
                case volume:
                    float volume = this.db.getSalesVolume(product, d);
                    reply = new AggregationReplyV(volume);
                    break;
                case average_sale_price:
                    float avg = this.db.getAvgPrice(product, d);
                    reply = new AggregationReplyA(avg);
                    break;
                case max_sale_price:
                    float max = this.db.getMaxPrice(product, d);
                    reply = new AggregationReplyM(max);
                    break;
                default:
                    break;
            }
        }
        
        else if(message instanceof FilterRequest) {
            FilterRequest filterReq = (FilterRequest) message;
            List<Event> events = this.db.getEventListForProductSet(filterReq.getProducts(), filterReq.getDay());
            reply = new FilterReply(events);
        }

        else if(message instanceof NotificationRequest) {
            NotificationRequest notifReq = (NotificationRequest) message;
            try{
                if (notifReq.consecutiveSales()) {
                    String res = this.db.waitConsecutiveEvent(notifReq.getProduct(), notifReq.getN());
                    reply = new NotificationConsecutiveReply(res);
                } else {
                    boolean result = this.db.waitSimultaneousEvent(notifReq.getProduct(), notifReq.getProduct2());
                    reply = new Reply(result);
                }
            } catch (InterruptedException e) {
                reply = new ErrorReply(message.getId(), "Interrupção no pedido de notificação: " + e.getMessage());
            }
        }
        } catch (IllegalArgumentException e) {
            reply = new ErrorReply(message.getId(), e.getMessage());
        } catch (Exception e) {
            reply = new ErrorReply(message.getId(), "Erro interno no servidor: " + e.getMessage());
        }
        reply.setId(message.getId());

        this.repliesLock.lock();
        try {
            this.replies.add(reply);
            this.hasReplies.signal();;
        } finally {
            this.repliesLock.unlock();
        }
    }
}
