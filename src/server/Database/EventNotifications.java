package server.Database;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class EventNotifications {
    Map<String, List<SimultaneousEventNotification>> simultaneousNotifications = new HashMap<>(); // nome produto -> lista notificações
    Map<String, List<ConsecutiveEventNotification>> consecutiveNotifications = new HashMap<>(); // nome produto -> lista notificações
    boolean dayChanged = false;
    ReentrantLock l = new ReentrantLock();

    class SimultaneousEventNotification {
        String p1, p2;
        boolean triggered1, triggered2;
        Condition cond;

        SimultaneousEventNotification(String p1, String p2, Condition cond) {
            this.p1 = p1; 
            this.p2 = p2; 
            this.cond = cond;
            this.triggered1 = false;
            this.triggered2 = false;
        }
        
        public boolean isTriggered() {
            return triggered1 && triggered2;
        }

        public boolean contains(String p1, String p2) {
            return (this.p1==p1 && this.p2==p2) || (this.p1==p2 && this.p2==p1);
        }

        public Condition getCondition() {
            return this.cond;
        }

        public void trigger(String product) {
            if (product.equals(p1)) {
                triggered1 = true;
            } else if (product.equals(p2)) {
                triggered2 = true;
            }
        }
    }

    class ConsecutiveEventNotification {
        String product;
        int n;
        int count;
        Condition cond;

        ConsecutiveEventNotification(String product, int n, Condition cond) {
            this.product = product; 
            this.n = n; 
            this.cond = cond;
            this.count = 0;
        }

        public boolean isTriggered() {
            return count >= n;
        }

        public Condition getCondition() {
            return this.cond;
        }

        public void trigger() {
            count++;
        }
    }

    public boolean waitSimultaneousEvent(String p1, String p2) throws InterruptedException {
        SimultaneousEventNotification notification = null;
        this.l.lock();
        try {
            if(this.simultaneousNotifications.containsKey(p1) && this.simultaneousNotifications.containsKey(p2)) {
                for (SimultaneousEventNotification n : simultaneousNotifications.get(p1)) {
                    if (n.contains(p1,p2)) {
                        notification = n;
                        break;
                    }
                }
            }
            if (notification==null) {
                notification = new SimultaneousEventNotification(p1, p2, l.newCondition());
                simultaneousNotifications.putIfAbsent(p1, new ArrayList<>());
                simultaneousNotifications.putIfAbsent(p2, new ArrayList<>());
                simultaneousNotifications.get(p1).add(notification);
                simultaneousNotifications.get(p2).add(notification);
            }

            while(!notification.isTriggered() && !dayChanged) {
                notification.getCondition().await();
            }

            return !dayChanged;
        } finally {
            this.l.unlock();
        }
    }

    public boolean waitConsecutiveEvent(String product, int n) throws InterruptedException{
        ConsecutiveEventNotification notification = null;
        this.l.lock();
        try {
            if(this.consecutiveNotifications.containsKey(product)) {
                for (ConsecutiveEventNotification not : consecutiveNotifications.get(product)) {
                    if(n== not.n) {
                        notification = not;
                        break;
                    }
                }
            }
            if (notification==null) {
                Condition c = l.newCondition();
                notification = new ConsecutiveEventNotification(product, n, c);
                consecutiveNotifications.putIfAbsent(product, new ArrayList<>());
                consecutiveNotifications.get(product).add(notification);
            }

            while(!notification.isTriggered() && !dayChanged) {
                notification.getCondition().await();
            }
            return !dayChanged;
        } finally {
            this.l.unlock();
        }
    }

    public void triggerEvent(String product) {
        this.l.lock();
        try {
            if (simultaneousNotifications.containsKey(product)) {
                for (SimultaneousEventNotification notification : simultaneousNotifications.get(product)) {
                    notification.trigger(product);
                    if (notification.isTriggered()) {
                        notification.cond.signalAll();
                    }
                }
            }
            if (consecutiveNotifications.containsKey(product)) {
                for (ConsecutiveEventNotification notification : consecutiveNotifications.get(product)) {
                    notification.trigger();
                    if (notification.isTriggered()) {
                        notification.cond.signalAll();
                    }
                }
            }
        } finally {
            this.l.unlock();
        }
    }

    public void signalAll() {
        this.l.lock();
        try {
            this.dayChanged = true;

            for (List<SimultaneousEventNotification> notifications : simultaneousNotifications.values()) {
                for (SimultaneousEventNotification notification : notifications) {
                    notification.cond.signalAll();
                }
            }
            for (List<ConsecutiveEventNotification> notifications : consecutiveNotifications.values()) {
                for (ConsecutiveEventNotification notification : notifications) {
                    notification.cond.signalAll();
                }
            }
        } finally {
            this.l.unlock();
        }
    }

    public void clearAll() {
        simultaneousNotifications.clear();
        consecutiveNotifications.clear();
        dayChanged = false;
    }
}
