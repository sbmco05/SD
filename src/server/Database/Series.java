package server.Database;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class Series {
    private List<Event> events;

    public Series() {
        this.events = new ArrayList<>();
    }
    public void addEvent(Event event) {
        this.events.add(event);
    }

    public List<Event> getProductEvents(String name) {
        List<Event> productEvents = new ArrayList<>();
        for (Event e : this.events) {
            if(name.equals(e.getName())) {
                productEvents.add(e);
            }
        }
        return productEvents;
    }

    public List<Event> getProductSetEvents(Set<String> products) {
        List<Event> productEvents = new ArrayList<>();
        for (Event e : this.events) {
            if(products.contains(e.getName())) {
                productEvents.add(e.clone());
            }
        }
        return productEvents;
    }

    //retorna a informação agregada de um produto na série
    public ProductDailyAggregate getProductAggregate(String name) {
        int totalQty = 0;
        float totalVol = 0;
        float maxPrice = 0;

        for (Event e : events) {
            if (name.equals(e.getName())) {
                totalQty += e.getQuantity();
                totalVol += e.getPrice() * e.getQuantity();
                if (e.getPrice() > maxPrice) {
                    maxPrice = e.getPrice();
                }
            }
        }

        return new ProductDailyAggregate(totalQty, totalVol, maxPrice);
    }

    public void serialize(DataOutputStream dos) throws IOException {
        dos.writeInt(this.events.size());
        for (Event e : this.events) {
            e.serialize(dos);
        }
    }

    public static Series deserialize(DataInputStream dis) throws IOException {
        int size = dis.readInt();
        Series s = new Series();
        for (int i = 0; i < size; i++) {
            Event e = Event.deserialize(dis);
            s.events.add(e);
        }
        return s;
    }

    public void printSeries() {
        System.out.println("Series with " + this.events.size() + " events:");
        for (Event e : this.events) {
            e.printEvent();
        }
    }

}