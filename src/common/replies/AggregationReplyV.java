package common.replies;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class AggregationReplyV extends Message {
    private float volume;

    public AggregationReplyV (float volume){
        super();
        this.volume = volume;
    }

    public AggregationReplyV (int id, float volume){
        super(id);
        this.volume = volume;
    }

    @Override
    public int getType() {
        return 11;
    }

    public float getVolume() {
        return volume;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeFloat(this.volume);
    }

    public static AggregationReplyV deserializePayload(int id, DataInputStream in) throws IOException {
        float volume = in.readFloat();

        return new AggregationReplyV(id, volume);
    }
}