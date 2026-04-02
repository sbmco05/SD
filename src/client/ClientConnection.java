package client;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.locks.ReentrantLock;

import common.Message;
import common.UnknownMessageException;

public class ClientConnection implements AutoCloseable{
    
    private final Socket s;
    private final DataInputStream dis;
    private final DataOutputStream dos;
    private final ReentrantLock sendLock = new ReentrantLock(); 
    private final ReentrantLock rcvLock = new ReentrantLock();
    private int messageId = 0;

    public ClientConnection(Socket socket) throws IOException{
        this.s = socket;
        this.dis = new DataInputStream(new BufferedInputStream(this.s.getInputStream()));
        this.dos = new DataOutputStream(new BufferedOutputStream(this.s.getOutputStream()));
    }

    public int getId() {
        this.sendLock.lock();
        try{
            return messageId++;
        } finally {
            this.sendLock.unlock();
        }
    }

    public void send(Message message) throws IOException{
        this.sendLock.lock();
        try{
            message.serialize(dos);
            dos.flush();
        } finally {
            this.sendLock.unlock();
        }
    }

    public Message receive() throws IOException, UnknownMessageException {
        this.rcvLock.lock();
        try {
            Message msg = Message.deserialize(this.dis);
            return msg;
        } catch (IOException | UnknownMessageException e) {
            throw e;
        } finally {
            this.rcvLock.unlock();
        }
    }

    public void close() throws IOException{
        this.s.close();
    }

    public int getOwnPort() {
        return this.s.getLocalPort();
    }
}
