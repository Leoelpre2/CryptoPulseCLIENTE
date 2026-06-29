
package controller;

import java.util.ArrayList;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import models.*;
import shared.*;
import network.*;

public class ClientController {
    private CryptoClient client;
    private Gson gson;
    
    public ClientController(){
        client = new CryptoClient();
        gson = new Gson();
    }
    public User login(String nombre){
        try{
            Message request = new Message(MessageType.LOGIN,nombre);
            String responseJson = client.request(gson.toJson(request));
            Message response = gson.fromJson(responseJson, Message.class);
            
            if(response.getType() == MessageType.SUCCESS){
                return gson.fromJson(response.getPayload().toString(), User.class);
            }
            
        }catch(Exception e){
            e.printStackTrace();
        }
        return null;
    }
    
    public ArrayList<Crypto> getMarket(){
        try{
            Message request = new Message(MessageType.MARKET,"");
            Message response = gson.fromJson(client.request(gson.toJson(request)), Message.class);
            Type listType = new TypeToken<ArrayList<Crypto>>(){}.getType();
            return gson.fromJson(response.getPayload().toString(), listType);
        }catch(Exception e){
            e.printStackTrace();
        }
        return new ArrayList<>();
    }
    
    public boolean buy(int userId, int cryptoId, double cantidad){
        try{
           OrderRequest request = new OrderRequest(userId,cryptoId,cantidad);
           Message message = new Message(MessageType.BUY, gson.toJson(request));
           Message response = gson.fromJson(client.request(gson.toJson(message)), Message.class);
           return response.getType() == MessageType.SUCCESS;
        }catch(Exception e){
            e.printStackTrace();
        }
        return false;
    }
    
    public boolean sell(int userId, int cryptoId, double cantidad){
        try{
            OrderRequest request = new OrderRequest(userId,cryptoId,cantidad);
            Message msg = new Message(MessageType.SELL, gson.toJson(request));
            Message response = gson.fromJson(client.request(gson.toJson(msg)), Message.class);
            return response.getType() == MessageType.SUCCESS;
        }catch(Exception e){
            e.printStackTrace();
        }
        
        return false;
    }
    
    public ArrayList<WalletItem> getWallet(int id){
        try {
            Message request = new Message(MessageType.WALLET,String.valueOf(id));
            Message response = gson.fromJson(client.request(gson.toJson(request)), Message.class);
            Type listType = new TypeToken<ArrayList<WalletItem>>(){}.getType();
            return gson.fromJson(response.getPayload().toString(), listType );

        }catch (Exception e) {
            e.printStackTrace();
        }

        return new ArrayList<>();
    }
    
    public ArrayList<Transaction> getHistory(int id){
        try {
            Message request = new Message( MessageType.HISTORY,String.valueOf(id));
            Message response = gson.fromJson(client.request(gson.toJson(request)),Message.class);
            Type listType = new TypeToken<ArrayList<Transaction>>(){}.getType();
            return gson.fromJson(response.getPayload().toString(), listType);

        } catch (Exception e) {
            e.printStackTrace();
        }
        return new ArrayList<>();
    }
    
    public ArrayList<VolumeData> getVolume(){
        try {
            Message request = new Message(MessageType.VOLUME, "");
            Message response = gson.fromJson(client.request(gson.toJson(request)), Message.class);
            Type listType = new TypeToken<ArrayList<VolumeData>>(){}.getType();
            return gson.fromJson(response.getPayload().toString(), listType);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new ArrayList<>();
        
    }
    
    public void addMarketListener(java.util.function.Consumer<Message> listener) {
        client.addMarketListener(listener);
    }
    
    public void addUserListener(java.util.function.Consumer<Message> listener) {
        client.addUserListener(listener);
    }
}
