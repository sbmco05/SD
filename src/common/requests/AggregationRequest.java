package common.requests;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class AggregationRequest extends Message {
    private String product_name;
    private int num_days;
    private tipoConsulta option;

    public enum tipoConsulta{
        sales_quantity,
        volume,
        average_sale_price,
        max_sale_price
    }

    @Override
    public int getType() {
        return 4;
    }

    public AggregationRequest(String product_name, int num_days, tipoConsulta option) {
        super();
        this.product_name = product_name;
        this.num_days = num_days;
        this.option = option;
    }

    public AggregationRequest(int id, String product_name, int num_days, tipoConsulta option) {
        super(id);
        this.product_name = product_name;
        this.num_days = num_days;
        this.option = option;
    }

    public String getProduct() {
        return product_name;
    }

    public int getNumDays() {
        return num_days;
    }

    public tipoConsulta getOption() {
        return option;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeUTF(product_name);
        out.writeInt(num_days);
        switch(option) {
            case sales_quantity -> out.writeChar('q');
            case volume -> out.writeChar('v');
            case average_sale_price -> out.writeChar('a');
            case max_sale_price -> out.writeChar('m');
        }
    }

    public static AggregationRequest deserializePayload(int id, DataInputStream in) throws IOException {
        String product_name = in.readUTF();
        int num_days = in.readInt();
        char optionChar = in.readChar();
        tipoConsulta option;
        switch(optionChar) {
            case 'q' -> option = tipoConsulta.sales_quantity;
            case 'v' -> option = tipoConsulta.volume;
            case 'a' -> option = tipoConsulta.average_sale_price;
            case 'm' -> option = tipoConsulta.max_sale_price;
            default -> throw new IOException("Invalid option character: " + optionChar);
        }
        return new AggregationRequest(id, product_name, num_days, option);
    }
}