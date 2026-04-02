package common.requests;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class AddEventRequest extends Message {
    private String product_name;
    private int stock_quantity;
    private float price;

    @Override
    public int getType() {
        return 3;
    }

    public AddEventRequest(String product_name, int stock_quantity, float price) {
        super();
        this.product_name = product_name;
        this.stock_quantity = stock_quantity;
        this.price = price;
    }

    public AddEventRequest(int id, String product_name, int stock_quantity, float price) {
        super(id);
        this.product_name = product_name;
        this.stock_quantity = stock_quantity;
        this.price = price;
    }

    public String getProduct() {
        return product_name;
    }

    public int getStockQuantity() {
        return stock_quantity;
    }

    public float getPrice() {
        return price;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeUTF(product_name);
        out.writeInt(stock_quantity);
        out.writeFloat(price);
    }

    public static AddEventRequest deserializePayload(int id,DataInputStream in) throws IOException {
        String product_name = in.readUTF();
        int stock_quantity = in.readInt();
        float price = in.readFloat();
        return new AddEventRequest(id, product_name, stock_quantity, price);
    }
}
