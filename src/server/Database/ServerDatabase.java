package server.Database;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

class DayCache { // informação agregada de produtos num dado dia
    private Map<String, ProductDailyAggregate> cache = new HashMap<>(); // (nome de produto, informação agregada)

    public void putProductInfo(String product, ProductDailyAggregate c) {
        this.cache.put(product, c);
    }

    public ProductDailyAggregate getProductInfo(String product) {
        return this.cache.get(product);
    }
}

public class ServerDatabase {
    // Users
    private ReentrantReadWriteLock usersLock = new ReentrantReadWriteLock();
    private ReentrantReadWriteLock.ReadLock users_rl = usersLock.readLock();
    private ReentrantReadWriteLock.WriteLock users_wl = usersLock.writeLock();
    private Map<String, String> users = new HashMap<>();

    // Series
    private ReentrantReadWriteLock seriesLock = new ReentrantReadWriteLock();
    private ReentrantReadWriteLock.ReadLock series_rl = seriesLock.readLock();
    private ReentrantReadWriteLock.WriteLock series_wl = seriesLock.writeLock();

    private Map<Integer, Series> series = new HashMap<>();
    private int S;
    private Map<Integer, Integer> processing = new HashMap<>(); // séries a serem processadas (dia -> num the threads)
    private int D;

    //Série atual
    private ReentrantReadWriteLock currentLock = new ReentrantReadWriteLock();
    private ReentrantReadWriteLock.ReadLock current_rl = currentLock.readLock();
    private ReentrantReadWriteLock.WriteLock current_wl = currentLock.writeLock();
    private Series currentDaySeries = new Series();
    private int currentDay;

    //Cache
    private ReentrantReadWriteLock cacheLock = new ReentrantReadWriteLock();
    private ReentrantReadWriteLock.ReadLock cache_rl = cacheLock.readLock();
    private ReentrantReadWriteLock.WriteLock cache_wl = cacheLock.writeLock();
    private Map<Integer, DayCache> cache = new HashMap<>(); // cache agregada por dia

    //Notifications
    private EventNotifications eventNotifications = new EventNotifications();

    public ServerDatabase(int S, int D) {
        this.S = S;
        this.D = D;
        currentDay = 0;
    }

    public void addUser(String username, String password) throws UserAuthenticationException{
        this.users_wl.lock();
        if (this.users.containsKey(username)) {
            throw new UserAuthenticationException("Username já em uso.");
        }
        if(username.equals("") || password.equals("")) {
            throw new UserAuthenticationException("Os campos de username e password não podem estar vazios.");
        }
        this.users.put(username, password);
        System.out.println("User " + username + " adicionado.");
        this.users_wl.unlock();
    }

    public boolean authenticateUser(String username, String password) {
        this.users_rl.lock();
        try {
            if(!this.users.containsKey(username))
                return false;
            if(this.users.get(username).equals(password))
                return true;
            else
                return false;
        } finally {
            this.users_rl.unlock();
        }
    }

    // remove a série de D dias atrás da memória
    // adiciona a série do dia acabado ao mapa de séries em memória se possível (menos de S séries em memória ou a serem processadas)
    // caso contrário não adiciona
    private boolean addFinishedToMemory(int day, Series seriesday) {
        series_wl.lock();
        try {
            if(this.series.containsKey(day - this.D)) {
                this.series.remove(day - this.D);
                this.processing.remove(day - this.D);
            }
            if (series.values().size() >= S) { 
                Integer dayRmv = findNotInUseSeries();
                if (dayRmv == null) {
                    System.out.println("Não foi possivel adicionar a série" + day + " à memória (S séries a ser processadas)");
                    return false;
                }
                else {
                    this.series.remove(dayRmv);
                    this.processing.remove(dayRmv);
                }
            }
            System.out.println("Série do dia " + day + " adicionada à memória.");
            this.series.put(day, seriesday);
            return true;
        } finally {
            series_wl.unlock();
        }
    }

    public void changeDay() {
        Series finishedDay;
        int finishedDayNum;
        current_wl.lock();
        try {
            eventNotifications.signalAll();

            finishedDay = currentDaySeries;
            this.currentDaySeries.printSeries();
            currentDaySeries = new Series();
            finishedDayNum = currentDay;
            currentDay++;
        } finally {
            current_wl.unlock();
        }

        // persistir
        saveSeriesToDisk(finishedDayNum, finishedDay);

        // clear cache de D dias atrás
        cache_wl.lock();
        try {
            cache.remove(finishedDayNum - D);
        } finally {
            cache_wl.unlock();
        }
        // adicionar ao mapa em memória se possível
        this.addFinishedToMemory(finishedDayNum, finishedDay);
        eventNotifications.clearAll();
        System.out.println("Dia atual: " + currentDay);
    }

    private void decrementProcessingCount(int day) {
        this.series_wl.lock();
        try {
            int n = this.processing.getOrDefault(day, 0) - 1;
            System.out.println("Processing count decrementada para o dia " + day + " para " + n);
            if (n <= 0) this.processing.remove(day);
            else this.processing.put(day, n);
        } finally {
            this.series_wl.unlock();
        }
    }


    public void addEvent(String name, int qty, float price) {
        Event event = new Event(name, qty, price);
        this.current_wl.lock();
        try {
            this.currentDaySeries.addEvent(event);
        } finally {
            this.current_wl.unlock();
        }

        this.eventNotifications.triggerEvent(name);
    }

    private ProductDailyAggregate loadProductDailyAggregate(int d, String product) {
        int totalQty = 0;
        float totalVol = 0;
        float maxPrice = 0;
        try (DataInputStream dis = new DataInputStream(new FileInputStream("tmp/day_" + d + ".dat"))) {
            int seriesSize = dis.readInt();
            while (true) {
                Event e = Event.deserialize(dis);
                if (product.equals(e.getName())) {
                    totalQty += e.getQuantity();
                    totalVol += e.getPrice() * e.getQuantity();
                    if (e.getPrice() > maxPrice) {
                        maxPrice = e.getPrice();
                    }
                }
            }
        } catch (EOFException e) {
        } catch (IOException e) {
            e.printStackTrace();
        }

        return new ProductDailyAggregate(totalQty, totalVol, maxPrice);
    }

    private ProductDailyAggregate getProductDailyAggregate(int d, String product) {
        ProductDailyAggregate p = null;
        DayCache cachedValue = null;
        //check cache
        cache_rl.lock();
        try {
            cachedValue = this.cache.get(d);
            if (cachedValue != null) {
                p = cachedValue.getProductInfo(product);
            }
        } finally {
            cache_rl.unlock();
        }

        //cache miss
        if (p == null) {
            System.out.println("Cache miss para dia " + d + ", produto " + product + ".");
            System.out.print("Series atualmente em memória:");
            for(int day : this.series.keySet()) {
                System.out.print(day + " ");
            }
            Series s = getSeries(d);
            if (s != null) {
                p = s.getProductAggregate(product);
                this.decrementProcessingCount(d);
            } else {
                p = this.loadProductDailyAggregate(d, product);
            }

            System.out.print("Series atualmente em memória: ");
            for(int day : this.series.keySet()) {
                System.out.print(day + " ");
            }

            // cache update
            cache_wl.lock();
            try {
                if (cachedValue == null) {
                    cachedValue = new DayCache();
                    this.cache.put(d, cachedValue);
                }
                cachedValue.putProductInfo(product, p);
            } finally {
                cache_wl.unlock();
            }
        }
        return p;
    }

    public int getSalesQuantity(String product, int d) throws IllegalArgumentException {
        if (d < 1 || d > this.D) {
            throw new IllegalArgumentException("Numero de dias invalido.");
        }

        int qty = 0, min;
        this.current_rl.lock();
        try {
            min = this.currentDay - d;
        } finally {
            this.current_rl.unlock();
        }
        if(min < 0) min = 0;
        for (int day = min; day < currentDay; day++) {
            qty+= getProductDailyAggregate(day, product).getQuantity();
        }
        return qty;
    }

    public float getSalesVolume(String product, int d) throws IllegalArgumentException{
        if (d < 1 || d > this.D) {
            throw new IllegalArgumentException("Numero de dias invalido.");
        }

        float vol = 0;
        int min;
        this.current_rl.lock();
        try {
            min = this.currentDay - d;
        } finally {
            this.current_rl.unlock();
        }
        if(min < 0) min = 0;
        for (int day = min; day < currentDay; day++) {
            vol+= getProductDailyAggregate(day, product).getVolume();
        }
        return vol;
    }

    public float getAvgPrice(String product, int d) throws IllegalArgumentException {
        if (d < 1 || d > this.D) {
            throw new IllegalArgumentException("Numero de dias invalido.");
        }

        float vol = 0;
        int qty = 0;
        int min;
        this.current_rl.lock();
        try {
            min = this.currentDay - d;
        } finally {
            this.current_rl.unlock();
        }
        if(min < 0) min = 0;
        for (int day = min; day < currentDay; day++) {
            ProductDailyAggregate p = getProductDailyAggregate(day, product);
            vol+= p.getVolume();
            qty+= p.getQuantity();
        }
        if (qty == 0) return 0.0f;
        return vol / qty;
    }

    public float getMaxPrice(String product, int d) throws IllegalArgumentException {
        if (d < 1 || d > this.D) {
            throw new IllegalArgumentException("Numero de dias invalido.");
        }

        float maxPrice = 0, aux;
        int min;
        this.current_rl.lock();
        try {
            min = this.currentDay - d;
        } finally {
            this.current_rl.unlock();
        }
        if(min < 0) min = 0;
        for (int day = min; day < currentDay; day++) {
            aux = getProductDailyAggregate(day, product).getMaxPrice();
            if(aux>maxPrice)
                maxPrice = aux;
        }
        return maxPrice;
    }

    private List<Event> loadEventListForProductSet(int d, Set<String> products) {
        List<Event> events = new ArrayList<>();
        try (DataInputStream dis = new DataInputStream(new FileInputStream("tmp/day_" + d + ".dat"))) {
            int seriesSize = dis.readInt();
            while (true) {
                Event e = Event.deserialize(dis);
                if (products.contains(e.getName())) {
                    events.add(e);
                }
            }
        } catch (EOFException e) {
        } catch (IOException e) {
            e.printStackTrace();
        }
        return events;
    }

    public List<Event> getEventListForProductSet(Set<String> products, int d) throws IllegalArgumentException {
        if (d < 1 || d > this.D) {
            throw new IllegalArgumentException("Numero de dias invalido.");
        }
        this.current_rl.lock();
        int day;
        try {
            day = this.currentDay - d;
        } finally {
            this.current_rl.unlock();
        }
        if (day < 0) {
            throw new IllegalArgumentException("Sem informação relativa ao dia.");
        }
        List<Event> events = new ArrayList<>();

        Series s = getSeries(day);

        if (s != null) {
            try {
                return s.getProductSetEvents(products);
            } finally {
                decrementProcessingCount(day);
            }
        }
        else {  // todas as séries a serem processadas
            events = loadEventListForProductSet(day, products);
        }

        return events;
    }

    public boolean waitSimultaneousEvent(String p1, String p2) throws InterruptedException {
        return this.eventNotifications.waitSimultaneousEvent(p1, p2);
    }

    public String waitConsecutiveEvent(String product, int n) throws InterruptedException{
        boolean success = this.eventNotifications.waitConsecutiveEvent(product, n);
        if(success)
            return product;
        else
            return null;
    }

    public void saveSeriesToDisk(int d, Series s){
        try {
            DataOutputStream dos = new DataOutputStream(new FileOutputStream("tmp/day_" + d + ".dat"));
            s.serialize(dos);
            dos.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // carrega a série d do disco
    public Series getSeriesFromDisk(int d) {
        Series s = null;
        try {
            DataInputStream dis = new DataInputStream(new FileInputStream("tmp/day_" + d + ".dat"));
            s = Series.deserialize(dis);
            dis.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return s;
    }

    // encontra a série mais antiga que não esteja a ser processada
    private Integer findNotInUseSeries() {
        Integer remove = null;
        for (Integer day : this.series.keySet()) {
            int c = this.processing.getOrDefault(day, 0);
            if (c == 0) {
                if (remove == null || day < remove) { //(dia + antigo)
                    remove = day;
                }
            }
        }
        return remove;
    }

    // retorna a série do dia d caso ela esteja em memória ou carrega-a para a lista de séries em memória caso haja espaço
    public Series getSeries(int d) {
        series_wl.lock();
        try {
            Series s = this.series.get(d);
            if (s != null) {
                System.out.println("Serie do dia " + d + " encontradas na memoria.");
                this.processing.put(d, this.processing.getOrDefault(d, 0) + 1);
                return s;
            }
            // eliminar LRU caso memória cheia
            if (this.series.values().size() >= S) {
                Integer day_rmv = findNotInUseSeries();
                if (day_rmv != null) {
                    this.series.remove(day_rmv);
                    this.processing.remove(day_rmv);
                }
                else {
                    System.out.println("S series a serem processadas -> não é possível carregar o dia " + d + " para a memoria.");
                    return null; // todas as séries a serem processadas
                }
            }
            System.out.println("A descarregar séries do dia " + d + " do disco.");
            s = getSeriesFromDisk(d);
            this.series.put(d, s);
            this.processing.put(d, 1);
            System.out.println("Series do dia " + d + " a processar.");
            return s;
        } finally {
            series_wl.unlock();
        }
    }


}
