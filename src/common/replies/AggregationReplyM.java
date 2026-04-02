package common.replies;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;


public class AggregationReplyM extends Message {
    private float max_sale_price;
    
    public AggregationReplyM (float max_sale_price){
        super();
        this.max_sale_price = max_sale_price;
    }

    public AggregationReplyM (int id, float max_sale_price){
        super(id);
        this.max_sale_price = max_sale_price;
    }

    @Override
    public int getType() {
        return 9;
    }
    public float getMaxSalePrice() {
        return max_sale_price;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeFloat(this.max_sale_price);
    }

    public static AggregationReplyM deserializePayload(int id,DataInputStream in) throws IOException {
        float max_sale_price = in.readFloat();

        return new AggregationReplyM(id,max_sale_price);
    }
}