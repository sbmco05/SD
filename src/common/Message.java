package common;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import common.replies.AggregationReplyA;
import common.replies.AggregationReplyM;
import common.replies.AggregationReplyQ;
import common.replies.AggregationReplyV;
import common.replies.ErrorReply;
import common.replies.FilterReply;
import common.replies.NotificationConsecutiveReply;
import common.replies.Reply;
import common.requests.AddEventRequest;
import common.requests.AggregationRequest;
import common.requests.AuthenticationRequest;
import common.requests.FilterRequest;
import common.requests.NotificationRequest;


public abstract class Message {
    // adicionar o cod que identifica o tipo de mensagem
    private int id;
    private int type;

    public Message() {
        this.id = 0;
        this.type = getType();
    }

    public Message(int id) {
        this.id = id;
        this.type = getType();
    }

    public abstract int getType();

    public void setId(int id) {
        this.id = id;
    }
    public int getMessageType() {
        return this.type;
    }
    public void setType(int type) {
        this.type = type;
    }

    public int getId() {
        return this.id;
    }

    public abstract void serializePayload(DataOutputStream out) throws IOException;

    public void serialize(DataOutputStream out) throws IOException {
        out.writeInt(this.id);
        out.writeInt(this.type);
        serializePayload(out);
    }

    public static Message deserialize(DataInputStream in) throws IOException, UnknownMessageException {
        int id = in.readInt();
        int type = in.readInt();
        switch (type) {
            case 1:
                return AuthenticationRequest.deserializePayload(id, in, true);
            case 2:
                return AuthenticationRequest.deserializePayload(id, in, false);
            case 3:
                return AddEventRequest.deserializePayload(id, in);
            case 4:
                return AggregationRequest.deserializePayload(id, in);
            case 5:
                return NotificationRequest.deserializePayload(id, type, in);
            case 6:
                return NotificationRequest.deserializePayload(id, type, in);
            case 7:
                return FilterRequest.deserializePayload(id, in);
            case 8:
                return AggregationReplyA.deserializePayload(id, in);
            case 9:
                return AggregationReplyM.deserializePayload(id, in);
            case 10:
                return AggregationReplyQ.deserializePayload(id, in);
            case 11:
                return AggregationReplyV.deserializePayload(id, in);
            case 12:
                return FilterReply.deserializePayload(id, in);
            case 13:
                return Reply.deserializePayload(id, in);
            case 14:
                return ErrorReply.deserializePayload(id, in);
            case 15:
                return NotificationConsecutiveReply.deserializePayload(id, in);
            default:
                throw new UnknownMessageException(id);
        }
    }
}