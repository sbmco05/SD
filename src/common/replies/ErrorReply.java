package common.replies;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import common.Message;

public class ErrorReply extends Message {
    private String errorMessage;

    public ErrorReply(String errorMessage) {
        super();
        this.errorMessage = errorMessage;
    }

    public ErrorReply(int id, String errorMessage) {
        super(id);
        this.errorMessage = errorMessage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    @Override
    public int getType() {
        return 14;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeUTF(this.errorMessage);
    }

    public static ErrorReply deserializePayload(int id, DataInputStream in) throws IOException {
        String errorMessage = in.readUTF();
        return new ErrorReply(id, errorMessage);
    }
}
