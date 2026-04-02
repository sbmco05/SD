package server;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class ThreadPool {
    private final List<Thread> workers;
    private final ArrayDeque<Runnable> taskQueue;

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition notEmpty = lock.newCondition();

    private boolean running = false;

    public ThreadPool(int numThreads) {
        this.taskQueue = new ArrayDeque<>(); 
        this.workers = new ArrayList<>();
        this.running = true;
        for (int i = 0; i < numThreads; i++) {
            Thread w = new Thread( () -> {
                while (true) {
                    Runnable task;

                    lock.lock();
                    try {
                        while (this.taskQueue.isEmpty() && this.running) {
                            notEmpty.await(); // espera por novas tarefas
                        }

                        if (!this.running && this.taskQueue.isEmpty()) {
                            return; // termina a thread
                        }

                        task = taskQueue.removeFirst();
                    } catch (InterruptedException e) {
                        continue;
                    } finally {
                        lock.unlock();
                    }

                    try {
                        task.run();
                    } catch (Throwable t) {
                        t.printStackTrace();
                    }
                }
            });
            workers.add(w);
            w.start();
        }
    }

    public void execute(Runnable task) {
        lock.lock();
        try {
            if (!this.running) throw new IllegalStateException("thread pool a encerrar");
            taskQueue.addLast(task);
            notEmpty.signal(); // acorda 1 worker
        } finally {
            lock.unlock();
        }
    }

    public void shutdown() {
        this.lock.lock();
        try {
            this.running = false;
            notEmpty.signalAll(); // acorda todos para terminarem
        } finally {
            lock.unlock();
        }

        for (Thread w : workers) {
            try {
                w.join();
            } catch (InterruptedException ignored) {}
        }
    }

}
