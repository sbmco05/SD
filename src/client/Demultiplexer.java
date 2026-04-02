package client;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import common.Message;
import common.UnknownMessageException;
import java.util.concurrent.locks.Condition;

public class Demultiplexer implements AutoCloseable{
    ClientConnection conn;
    private final Map<Integer, Entry> buffer = new HashMap<>();
    private IOException exception;
    private ReentrantLock lock = new ReentrantLock();
    private boolean closed = false;
    private Thread readerThread;

    public class Entry {
        ArrayDeque<Message> queue = new ArrayDeque<>();
        final Condition cond = lock.newCondition();
    }

    public Demultiplexer(ClientConnection conn) {
        this.conn = conn;
        this.exception = null;
    }

    public Entry get(int id) {
        return this.buffer.get(id);
    }

    public void add(int id) {
        this.lock.lock();
        try {
            Entry e = new Entry();
            this.buffer.put(id, e);
        } finally {
            this.lock.unlock();
        }
    }

    public void start() {
        this.readerThread = new Thread(() -> {
            try {
                while(!closed) {
                    Message msg = conn.receive();
                    this.lock.lock();
                    try {
                        Entry entry = get(msg.getId());
                        if (entry != null) {
                            entry.queue.add(msg);
                            entry.cond.signal();
                        } else {
                            System.err.println("Entry não encontrado para mensagem ID: " + msg.getId());
                        }
                    } finally {
                        this.lock.unlock();
                    }
                }
            } catch (UnknownMessageException e) {
                System.err.println("Resposta com tipo desconhecida recebida para pedido: " + e.getMessage());
            } catch (IOException e) {
                lock.lock();
                try {
                    if (!closed) {
                        exception = e;
                    }
                    buffer.values().forEach(v -> v.cond.signalAll());
                } finally {
                    lock.unlock();
                }
            }
        });
        readerThread.start();
    }

    public void send (Message msg) throws IOException{
        this.add(msg.getId());
        this.conn.send(msg);
    }

    public Message receive(int id) throws IOException, InterruptedException {
        lock.lock();
        try {
            Entry e = get(id);

            while (e.queue.isEmpty() && exception == null && !closed) {
                e.cond.await();
            }

            if (!e.queue.isEmpty())
                return e.queue.poll();

            if (exception != null)
                throw exception;

            throw new IOException("Cliente a encerrar");
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void close() throws IOException {
        this.closed = true;

        lock.lock();
        try {
            buffer.values().forEach(v -> v.cond.signalAll());
        } finally {
            lock.unlock();
        }

        conn.close();

        if (readerThread != null) {
            try {
                readerThread.join();
            } catch (InterruptedException ignored) {}
        }
    }

}
