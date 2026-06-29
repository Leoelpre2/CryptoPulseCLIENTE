
package network;

import com.google.gson.Gson;
import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;
import shared.Message;
import shared.MessageType;

public class CryptoClient {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Gson gson;
    private BlockingQueue<String> responses;
    private List<Consumer<Message>> marketListeners;
    private List<Consumer<Message>> userListeners;
    
    public CryptoClient(){
        gson = new Gson();
        responses = new LinkedBlockingQueue<>();
        marketListeners = new ArrayList<>();
        userListeners = new ArrayList<>();
        
        try{
            socket = new Socket("localhost",5000);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            startReader();
            
        }catch(Exception e){
            System.out.println("Error al conectar con el servidor");
            e.printStackTrace();
        }
    }
    
    public synchronized void send(String json){
        out.println(json);
    }
    
    public synchronized String request(String json) throws IOException {
        send(json);
        return receive();
    }
    
    public void addMarketListener(Consumer<Message> listener) {
        synchronized (marketListeners) {
            marketListeners.add(listener);
        }
    }
    
    public void addUserListener(Consumer<Message> listener) {
        synchronized (userListeners) {
            userListeners.add(listener);
        }
    }
    
    public String receive() throws IOException{
        try {
            System.out.println("Esperando respuesta...");
            String response = responses.take();
            System.out.println("Respuesta recibida:");
            System.out.println(response);
            return response;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Espera interrumpida", e);
        }
    }
    
    private void startReader() {
        Thread reader = new Thread(() -> {
            try {
                String json;
                while ((json = in.readLine()) != null) {
                    Message message = gson.fromJson(json, Message.class);
                    if (message.getType() == MessageType.MARKET_UPDATE) {
                        notifyListeners(marketListeners, message);
                    } else if (message.getType() == MessageType.USER_UPDATE) {
                        notifyListeners(userListeners, message);
                    } else {
                        responses.offer(json);
                    }
                }
            } catch (IOException e) {
                System.out.println("Conexion cerrada con el servidor");
            }
        });
        reader.setDaemon(true);
        reader.start();
    }
    
    private void notifyListeners(List<Consumer<Message>> listeners, Message message) {
        ArrayList<Consumer<Message>> listenersCopy;
        synchronized (listeners) {
            listenersCopy = new ArrayList<>(listeners);
        }
        
        for (Consumer<Message> listener : listenersCopy) {
            listener.accept(message);
        }
    }
    
    
}
