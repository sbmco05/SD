package common.requests;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import common.Message;

public class FilterRequest extends Message {
    private Set<String> products;
    private int day;

    public FilterRequest(int day, Set<String> products) {
        super();
        this.day = day;
        this.products = products;
    }

    public FilterRequest(int id, int day, Set<String> products) {
        super(id);
        this.day = day;
        this.products = products;
    }

    @Override
    public int getType() {
        return 7;
    }

    public int getDay() {
        return day;
    }

    public Set<String> getProducts() {
        return products;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeInt(day);
        out.writeInt(products.size());
        for (String product : products) {
            out.writeUTF(product);
        }
    }

    public static FilterRequest deserializePayload(int id, DataInputStream in) throws IOException {
        int day = in.readInt();
        int size = in.readInt();
        Set<String> products = new HashSet<>(); // nao é lista pq senao guarda duplicados

        for (int i = 0; i < size; i++) {
            products.add(in.readUTF());
        }

        return new FilterRequest(id, day, products);
    }
}