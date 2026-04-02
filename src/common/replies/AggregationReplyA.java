package common.replies;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class AggregationReplyA extends Message {
    private float average_sale_price;

    @Override
    public int getType() {
        return 8;
    }

    public AggregationReplyA (float average_sale_price){
        super();
        this.average_sale_price = average_sale_price;
    }

    public AggregationReplyA (int id, float average_sale_price){
        super(id);
        this.average_sale_price = average_sale_price;
    }

    public float getAverageSalePrice() {
        return average_sale_price;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeFloat(this.average_sale_price);
    }

    public static AggregationReplyA deserializePayload(int id, DataInputStream in) throws IOException {
        float average_sale_price = in.readFloat();

        return new AggregationReplyA(id, average_sale_price);
    }
}