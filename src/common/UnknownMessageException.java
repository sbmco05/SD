package common;

public class UnknownMessageException extends Exception { 
    public UnknownMessageException(int id) {
        super(Integer.toString(id));
    }
    public UnknownMessageException(String message) {
        super(message);
    }
}
