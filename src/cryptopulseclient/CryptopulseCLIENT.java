package cryptopulseclient;

import controller.ClientController;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import models.User;
import userInterface.Visual;

public class CryptopulseCLIENT {

    public static void main(String[] args) throws Exception {
        ClientController controller = new ClientController();
        String nombre = pedirNombreUsuario();
        
        if(nombre == null){
            return;
        }
        
        User user = controller.login(nombre);
        if(user != null){
            SwingUtilities.invokeLater(() -> new Visual(controller, user).setVisible(true));
        }else{
            System.out.println("No se pudo iniciar sesion");
            JOptionPane.showMessageDialog(null, "No se pudo iniciar o crear el usuario.");
        }
    }
    
    private static String pedirNombreUsuario() {
        while(true){
            String nombre = JOptionPane.showInputDialog(
                    null,
                    "Nombre de usuario:",
                    "CryptoPulse",
                    JOptionPane.QUESTION_MESSAGE
            );
            
            if(nombre == null){
                return null;
            }
            
            nombre = nombre.trim();
            if(!nombre.isEmpty()){
                return nombre;
            }
            
            JOptionPane.showMessageDialog(null, "Ingresa un nombre de usuario.");
        }
    }
}
