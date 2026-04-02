package common.replies;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class AggregationReplyQ extends Message {
    private int sales_quantity;

    public AggregationReplyQ (int sales_quantity){
        super();
        this.sales_quantity = sales_quantity;
    }
    public AggregationReplyQ (int id, int sales_quantity){
        super(id);
        this.sales_quantity = sales_quantity;
    }

    @Override
    public int getType() {
        return 10;
    }

    public int getSalesQuantity() {
        return sales_quantity;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeInt(this.sales_quantity);
    }

    public static AggregationReplyQ deserializePayload(int id,DataInputStream in) throws IOException {
        int sales_quantity = in.readInt();

        return new AggregationReplyQ(id,sales_quantity);
    }
}