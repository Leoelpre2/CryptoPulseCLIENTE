
package shared;


public class Message {
    private MessageType type;
    private Object payload;
    public Message(MessageType type, String payload) {
        this.type = type;
        this.payload = payload;
    }

    public Message(){
        
    }
    
    
    
    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
    }

    public Object getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }
}
