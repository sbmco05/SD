package common.replies;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import common.Message;
import server.Database.Event;

public class FilterReply extends Message {
    private List<Event> events;

    public FilterReply(List<Event> events) {
        super();
        this.events = events;
    }

    public FilterReply(int id, List<Event> events) {
        super(id);
        this.events = events;
    }

    @Override
    public int getType() {
        return 12;
    }
    
    public List<Event> getEvents() {
        return events;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        Map<String, List<Event>> lista = new HashMap<>(); // nome produto -> lista de eventos do prod

        for (Event e : events) {
            lista.putIfAbsent(e.getName(), new ArrayList<>());
            lista.get(e.getName()).add(e);
        }

        out.writeInt(lista.size()); // qts prod diferentes existem

        for (Map.Entry<String, List<Event>> entry : lista.entrySet()) {
            String productName = entry.getKey();
            List<Event> productEvents = entry.getValue();

            out.writeUTF(productName); // envia o nome so 1x
            out.writeInt(productEvents.size()); // qts eventos tem esse produto

            for (Event e : productEvents) {
                out.writeInt(e.getQuantity());
                out.writeFloat(e.getPrice());
            }
        }
    }

    public static FilterReply deserializePayload(int id, DataInputStream in) throws IOException {
        List<Event> lista = new ArrayList<>();

        int numProducts = in.readInt();

        for (int i = 0; i < numProducts; i++) {
            String productName = in.readUTF();
            int numEvents = in.readInt();

            for (int j = 0; j < numEvents; j++) {
                int qtd = in.readInt();
                float price = in.readFloat();

                lista.add(new Event(productName, qtd, price));
            }
        }

        return new FilterReply(id, lista);
    }
}