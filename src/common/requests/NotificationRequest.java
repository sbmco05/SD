package common.requests;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class NotificationRequest extends Message {
    private String product;
    private String product2 = null;
    private int n = 0;
    private int typeNotification;
    
    public NotificationRequest (String product, int n){ //vendas consecutivas
        super();
        this.product = product;
        this.n = n;
        this.typeNotification = 5;
        super.setType(this.typeNotification);
    }

    public NotificationRequest (int id, String product, int n){
        super(id);
        this.product = product;
        this.n = n;
        this.typeNotification = 5;
        super.setType(this.typeNotification);
    }

    public NotificationRequest (String product, String product2){ // vendas simultaneas
        super();
        this.product = product;
        this.product2 = product2;
        this.typeNotification = 6;
        super.setType(this.typeNotification);
    }

    public NotificationRequest (int id, String product, String product2){
        super(id);
        this.product = product;
        this.product2 = product2;
        this.typeNotification = 6;
        super.setType(this.typeNotification);
    }

    @Override
    public int getType() {
        return this.typeNotification;
    }

    public boolean consecutiveSales(){
        return this.typeNotification == 5;
    }

    public String getProduct() {
        return product;
    }

    public int getN() {
        return n;
    }

    public String getProduct2() {
        return product2;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeUTF(this.product);
        if (this.typeNotification == 5)
            out.writeInt(this.n);
        else if (this.typeNotification == 6)
            out.writeUTF(this.product2);
    }

    public static NotificationRequest deserializePayload(int id, int notificationType, DataInputStream in) throws IOException {
        NotificationRequest res = null;
        String product = in.readUTF();
        if (notificationType == 5){
            int n = in.readInt();
            res = new NotificationRequest(id, product, n);
        }
        else if (notificationType == 6){
            String product2 = in.readUTF();
            res = new NotificationRequest(id, product, product2);
        }
        return res;
    }
}