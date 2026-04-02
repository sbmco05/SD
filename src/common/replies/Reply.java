package common.replies;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class Reply extends Message {
    private boolean success;
    
    @Override
    public int getType() {
        return 13;
    }

    public Reply(boolean success) {
        super();
        this.success = success;
    }

    public Reply(int id, boolean success) {
        super(id);
        this.success = success;
    }
    
    public boolean success() {
        return success;
    }
    
    @Override
    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeBoolean(success);
    }

    public static Reply deserializePayload(int id, DataInputStream in) throws IOException {
        return new Reply(id, in.readBoolean());
    }
}