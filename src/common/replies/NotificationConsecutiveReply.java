package common.replies;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import common.Message;

public class NotificationConsecutiveReply extends Message {
    String productName;

    public NotificationConsecutiveReply(String productName) {
        super();
        this.productName = productName;
    }

    public NotificationConsecutiveReply(int id, String productName) {
        super(id);
        this.productName = productName;
    }

    public String getProductName() {
        return productName;
    }

    @Override
    public int getType() {
        return 15;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        if(this.productName == null)
            out.writeUTF("");
        else out.writeUTF(this.productName);
    }

    public static NotificationConsecutiveReply deserializePayload(int id, DataInputStream in) throws IOException {
        String productName = in.readUTF();
        if(productName.equals(""))
            return new NotificationConsecutiveReply(id, null);
        return new NotificationConsecutiveReply(id, productName);
    }

}
