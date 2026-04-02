package common.requests;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import common.Message;

public class AuthenticationRequest extends Message {
    private String username;
    private String password;
    private boolean registration = false;

    @Override
    public int getType() {
        if(registration) {
            return 1;
        } else {
            return 2;
        }
    }

    public AuthenticationRequest(String username, String password, boolean registration) {
        super();
        this.username = username;
        this.password = password;
        this.registration = registration;
        super.setType(getType());
    }

    public AuthenticationRequest(int id, String username, String password, boolean registration) {
        super(id);
        this.username = username;
        this.password = password;
        this.registration = registration;
        super.setType(getType());
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public boolean isRegistration() {
        return registration;
    }

    public void serializePayload(DataOutputStream out) throws IOException {
        out.writeUTF(username);
        out.writeUTF(password);
    }

    public static AuthenticationRequest deserializePayload(int id, DataInputStream in, boolean registration) throws IOException {
        String username = in.readUTF();
        String password = in.readUTF();
        return new AuthenticationRequest(id, username, password, registration);
    }
}