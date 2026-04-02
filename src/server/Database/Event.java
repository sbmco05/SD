package server.Database;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class Event {
    private String name;
    private int quantity;
    private float price;

    public Event(String name, int quantity, float price) {
        this.name = name;
        this.quantity = quantity;
        this.price = price;
    }

    public String getName() { 
        return this.name;
    }

    public int getQuantity() { 
        return this.quantity;
    }

    public float getPrice() { 
        return this.price;
    }

    public Event clone() {
        return new Event(this.name, this.quantity, this.price);
    }

    public void serialize(DataOutputStream dos) throws IOException {
        dos.writeUTF(this.name);
        dos.writeInt(this.quantity);
        dos.writeFloat(this.price);
    }

    public static Event deserialize(DataInputStream dis) throws IOException {
        String name = dis.readUTF();
        int quantity = dis.readInt();
        float price = dis.readFloat();
        return new Event(name, quantity, price);
    }

    public void printEvent() {
        System.out.println("Event{name='" + name + "', quantity=" + quantity + ", price=" + price + "}");
    }
}
