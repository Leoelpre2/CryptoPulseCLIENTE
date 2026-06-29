package userInterface;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import controller.*;
import models.*;

public class Visual extends JFrame {

    private JTable tablaDinero;
    private JTable tablaHistorial;
    private JTable tablaMercado;
    private JTable tablaVolumen;

    private JButton btnComprar;
    private JButton btnVender;

    private JTextField txtCryptoId;
    private JTextField txtCantidad;

    private JLabel lblUsuario;
    private JLabel lblSaldo;

    private Map<Integer, Double> preciosAnteriores = new HashMap<>();

    private Map<Integer, Double> preciosPromedioCompra = new HashMap<>();

    private ClientController controller;
    private User usuarioActual;
    private Gson gson = new Gson();
    private volatile boolean refrescoEnProceso = false;

    public Visual(ClientController controller, User usuarioActual) {
        this.controller = controller;
        this.usuarioActual = usuarioActual;
        System.out.println("Usuario recibido: " + usuarioActual);
        init();
        escucharMercadoEnVivo();
        escucharActualizacionesUsuario();
    }

    private Visual() {
    }

    public void init() {

        // --- Inicialización de componentes ---
        btnComprar  = new JButton("Comprar");
        btnVender   = new JButton("Vender");
        txtCryptoId = new JTextField(8);
        txtCantidad = new JTextField(8);
        txtCryptoId.setEditable(false); // Solo se llena seleccionando de la tabla

        // --- Panel superior: info del usuario ---
        lblUsuario = new JLabel("Usuario: " + usuarioActual.getNombre());
        lblSaldo   = new JLabel("Saldo: $"  + String.format("%.2f", usuarioActual.getSaldo_fiat()));
        JPanel panelInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 5));
        panelInfo.add(lblUsuario);
        panelInfo.add(lblSaldo);
        add(panelInfo, BorderLayout.NORTH);

        // Configuración ventana
        setTitle("Cryptopulse");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 650);
        setLocationRelativeTo(null);

        // Panel principal
        JPanel panelPrincipal = new JPanel(new GridBagLayout());
        panelPrincipal.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill    = GridBagConstraints.BOTH;
        gbc.insets  = new Insets(10, 10, 10, 10);

        // COLUMNA IZQUIERDA: Mercado + Acciones
        JPanel columnaIzquierda = new JPanel(new GridBagLayout());
        GridBagConstraints gbcIzq = new GridBagConstraints();
        gbcIzq.fill = GridBagConstraints.BOTH;

        // --- Tabla de mercado ---
        JPanel panelMercado = new JPanel(new BorderLayout());
        panelMercado.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Mercado en Vivo",
                TitledBorder.LEFT, TitledBorder.TOP));

        DefaultTableModel modeloMercado = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        modeloMercado.addColumn("ID");
        modeloMercado.addColumn("Símbolo");
        modeloMercado.addColumn("Nombre");
        modeloMercado.addColumn("Precio ($)");
        modeloMercado.addColumn("Var. Anterior");

        tablaMercado = new JTable(modeloMercado);
        tablaMercado.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tablaMercado.setRowHeight(22);
        tablaMercado.getColumnModel().getColumn(4).setCellRenderer(new IndicadorRenderer());

        panelMercado.add(new JScrollPane(tablaMercado), BorderLayout.CENTER);

        gbcIzq.gridx = 0; gbcIzq.gridy = 0;
        gbcIzq.weightx = 1.0; gbcIzq.weighty = 0.7;
        columnaIzquierda.add(panelMercado, gbcIzq);

        // --- Panel de acciones: compra / venta ---
        JPanel panelAcciones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        panelAcciones.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Realizar Operación",
                TitledBorder.LEFT, TitledBorder.TOP));

        panelAcciones.add(new JLabel("Crypto ID:"));
        panelAcciones.add(txtCryptoId);
        panelAcciones.add(new JLabel("Cantidad:"));
        panelAcciones.add(txtCantidad);

        Dimension dimBoton = new Dimension(120, 35);
        btnComprar.setPreferredSize(dimBoton);
        btnVender.setPreferredSize(dimBoton);
        btnComprar.setBackground(new Color(46, 160, 67));
        btnComprar.setForeground(Color.WHITE);
        btnComprar.setOpaque(true);
        btnVender.setBackground(new Color(200, 50, 50));
        btnVender.setForeground(Color.WHITE);
        btnVender.setOpaque(true);

        panelAcciones.add(btnComprar);
        panelAcciones.add(btnVender);

        gbcIzq.gridx = 0; gbcIzq.gridy = 1;
        gbcIzq.weightx = 1.0; gbcIzq.weighty = 0.3;
        columnaIzquierda.add(panelAcciones, gbcIzq);

        // ===================================================
        // COLUMNA DERECHA: Wallet + Historial

        JPanel columnaDerecha = new JPanel(new GridBagLayout());
        GridBagConstraints gbcDer = new GridBagConstraints();
        gbcDer.fill = GridBagConstraints.BOTH;

        // --- Panel de saldos (wallet) ---
        JPanel panelDinero = new JPanel(new BorderLayout());
        panelDinero.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Tu Portafolio",
                TitledBorder.LEFT, TitledBorder.TOP));
        DefaultTableModel modeloWallet = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        modeloWallet.addColumn("Símbolo");
        modeloWallet.addColumn("Cantidad");
        modeloWallet.addColumn("P. Compra ($)");
        modeloWallet.addColumn("P. Actual ($)");
        modeloWallet.addColumn("Valor Total ($)");
        modeloWallet.addColumn("Var. vs Compra");
        modeloWallet.addColumn("Var. vs Anterior");

        tablaDinero = new JTable(modeloWallet);
        tablaDinero.setEnabled(false);
        tablaDinero.setRowHeight(22);
        tablaDinero.getColumnModel().getColumn(5).setCellRenderer(new IndicadorRenderer());
        tablaDinero.getColumnModel().getColumn(6).setCellRenderer(new IndicadorRenderer());

        panelDinero.add(new JScrollPane(tablaDinero), BorderLayout.CENTER);

        gbcDer.gridx = 0; gbcDer.gridy = 0;
        gbcDer.weightx = 1.0; gbcDer.weighty = 0.30;
        columnaDerecha.add(panelDinero, gbcDer);

        // --- Panel historial ---
        JPanel panelHistorial = new JPanel(new BorderLayout());
        panelHistorial.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Historial de Transacciones",
                TitledBorder.CENTER, TitledBorder.TOP));

        DefaultTableModel modeloHistorial = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        modeloHistorial.addColumn("Tipo");
        modeloHistorial.addColumn("Cripto");
        modeloHistorial.addColumn("Cantidad");
        modeloHistorial.addColumn("Precio Unitario ($)");
        modeloHistorial.addColumn("Total ($)");
        modeloHistorial.addColumn("Fecha");

        tablaHistorial = new JTable(modeloHistorial);
        tablaHistorial.setEnabled(false);
        tablaHistorial.setRowHeight(22);
        panelHistorial.add(new JScrollPane(tablaHistorial), BorderLayout.CENTER);

        gbcDer.gridx = 0; gbcDer.gridy = 1;
        gbcDer.weightx = 1.0; gbcDer.weighty = 0.45;
        columnaDerecha.add(panelHistorial, gbcDer);

        // --- Panel de volumen ---
        JPanel panelVolumen = new JPanel(new BorderLayout());
        panelVolumen.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Ranking de Volumen",
                TitledBorder.LEFT, TitledBorder.TOP));

        DefaultTableModel modeloVolumen = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        modeloVolumen.addColumn("Usuario");
        modeloVolumen.addColumn("Volumen ($)");

        tablaVolumen = new JTable(modeloVolumen);
        tablaVolumen.setEnabled(false);
        tablaVolumen.setRowHeight(22);
        panelVolumen.add(new JScrollPane(tablaVolumen), BorderLayout.CENTER);

        gbcDer.gridx = 0; 
        gbcDer.gridy = 2;
        gbcDer.weightx = 1.0; 
        gbcDer.weighty = 0.25;
        columnaDerecha.add(panelVolumen, gbcDer);

        // --- Ensamblar panel principal ---
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.weightx = 0.40; 
        gbc.weighty = 1.0;
        panelPrincipal.add(columnaIzquierda, gbc);

        gbc.gridx = 1; gbc.gridy = 0;
        gbc.weightx = 0.60; 
        gbc.weighty = 1.0;
        panelPrincipal.add(columnaDerecha, gbc);

        add(panelPrincipal);

        tablaMercado.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int fila = tablaMercado.getSelectedRow();
                if (fila != -1) {
                    Object id = tablaMercado.getValueAt(fila, 0);
                    txtCryptoId.setText(String.valueOf(id));
                    txtCantidad.requestFocusInWindow();
                }
            }
        });

        btnComprar.addActionListener(e -> {
            try {
                int cryptoId    = Integer.parseInt(txtCryptoId.getText().trim());
                double cantidad = Double.parseDouble(txtCantidad.getText().trim());
                ejecutarOperacion(() -> controller.buy(usuarioActual.getId(), cryptoId, cantidad),
                        "Compra realizada exitosamente.",
                        "Compra rechazada. Verifica tu saldo o la cantidad.");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Por favor ingresa valores numericos validos.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        });

        btnVender.addActionListener(e -> {
            try {
                int cryptoId    = Integer.parseInt(txtCryptoId.getText().trim());
                double cantidad = Double.parseDouble(txtCantidad.getText().trim());
                ejecutarOperacion(() -> controller.sell(usuarioActual.getId(), cryptoId, cantidad),
                        "Venta realizada exitosamente.",
                        "Venta rechazada. Verifica que tengas suficiente cantidad.");
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Por favor ingresa valores numericos validos.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
            }
        });

        // Carga inicial y timer de refresco cada 3 segundos
        refrescarEnSegundoPlano();

        new javax.swing.Timer(3000, e -> refrescarEnSegundoPlano()).start();
    }

    private void cargarMercado() {
        ArrayList<Crypto> market = controller.getMarket();
        cargarMercado(market);
    }
    
    private void cargarMercado(ArrayList<Crypto> market) {
        if (market == null) return;

        DefaultTableModel model = (DefaultTableModel) tablaMercado.getModel();
        model.setRowCount(0);

        Map<Integer, Double> preciosActuales = new HashMap<>();

        for (Crypto c : market) {
            double precioActual = c.getPrecio_actual();
            int    id           = c.getId();
            preciosActuales.put(id, precioActual);

            String indicadorAnterior;
            if (preciosAnteriores.containsKey(id)) {
                double anterior = preciosAnteriores.get(id);
                if (precioActual > anterior) {
                    indicadorAnterior = "▲ Subio";
                } else if (precioActual < anterior) {
                    indicadorAnterior = "▼ Bajo";
                } else {
                    indicadorAnterior = "— Igual";
                }
            } else {
                indicadorAnterior = "— —";
            }

            model.addRow(new Object[]{
                id,
                c.getSimbolo(),
                c.getNombre(),
                String.format("$%.4f", precioActual),
                indicadorAnterior
            });
        }

        // Guardamos los precios actuales para el proximo refresco
        preciosAnteriores = preciosActuales;
    }

    private void calcularPreciosPromedioCompra() {
        ArrayList<Transaction> history = controller.getHistory(usuarioActual.getId());
        calcularPreciosPromedioCompra(history);
    }
    
    private void calcularPreciosPromedioCompra(ArrayList<Transaction> history) {
        if (history == null) return;

        Map<Integer, Double> totalPagado   = new HashMap<>();
        Map<Integer, Double> totalCantidad = new HashMap<>();

        for (Transaction tx : history) {
            // Ajusta "COMPRA" al valor que usa tu sistema
            if ("COMPRA".equalsIgnoreCase(tx.getTipo())) {
                int id = tx.getCrypto_id();
                totalPagado.merge(id,   tx.getTotal(),    Double::sum);
                totalCantidad.merge(id, tx.getCantidad(), Double::sum);
            }
        }

        preciosPromedioCompra.clear();
        for (int id : totalPagado.keySet()) {
            double cantTotal = totalCantidad.get(id);
            if (cantTotal > 0) {
                preciosPromedioCompra.put(id, totalPagado.get(id) / cantTotal);
            }
        }
    }

    private void cargarWallet() {
        ArrayList<WalletItem> wallet = controller.getWallet(usuarioActual.getId());
        ArrayList<Crypto> market     = controller.getMarket();
        calcularPreciosPromedioCompra();
        cargarWallet(wallet, market);
    }
    
    private void cargarWallet(ArrayList<WalletItem> wallet, ArrayList<Crypto> market) {
        if (wallet == null || market == null) return;

        // Mapa rapido: crypto_id → Crypto
        Map<Integer, Crypto> mapaCryptos = new HashMap<>();
        for (Crypto c : market) {
            mapaCryptos.put(c.getId(), c);
        }

        DefaultTableModel model = (DefaultTableModel) tablaDinero.getModel();
        model.setRowCount(0);

        for (WalletItem item : wallet) {
            int    cryptoId    = item.getCrypto_id();
            double cantidad    = item.getCantidad();
            Crypto crypto      = mapaCryptos.get(cryptoId);

            if (crypto == null) continue;

            double precioActual = crypto.getPrecio_actual();
            double valorTotal   = cantidad * precioActual;

            // Indicador vs precio de compra
            String indicadorCompra;
            if (preciosPromedioCompra.containsKey(cryptoId)) {
                double promCompra = preciosPromedioCompra.get(cryptoId);
                if (precioActual > promCompra) {
                    indicadorCompra = "▲ Ganancia";
                } else if (precioActual < promCompra) {
                    indicadorCompra = "▼ Perdida";
                } else {
                    indicadorCompra = "— Sin cambio";
                }
            } else {
                indicadorCompra = "— Sin datos";
            }

            // Indicador vs lectura anterior
            String indicadorAnterior;
            if (preciosAnteriores.containsKey(cryptoId)) {
                double anterior = preciosAnteriores.get(cryptoId);
                if (precioActual > anterior) {
                    indicadorAnterior = "▲ Subio";
                } else if (precioActual < anterior) {
                    indicadorAnterior = "▼ Bajo";
                } else {
                    indicadorAnterior = "— Igual";
                }
            } else {
                indicadorAnterior = "— —";
            }

            String promCompraStr = preciosPromedioCompra.containsKey(cryptoId)
                    ? String.format("$%.4f", preciosPromedioCompra.get(cryptoId))
                    : "N/A";

            model.addRow(new Object[]{
                crypto.getSimbolo(),
                String.format("%.6f", cantidad),
                promCompraStr,
                String.format("$%.4f", precioActual),
                String.format("$%.2f", valorTotal),
                indicadorCompra,
                indicadorAnterior
            });
        }
    }

    private void cargarHistorial() {
        ArrayList<Transaction> history = controller.getHistory(usuarioActual.getId());
        cargarHistorial(history);
    }
    
    private void cargarHistorial(ArrayList<Transaction> history) {
        if (history == null) return;

        DefaultTableModel model = (DefaultTableModel) tablaHistorial.getModel();
        model.setRowCount(0);

        for (Transaction tx : history) {
            double precioUnitario = (tx.getCantidad() > 0)
                    ? tx.getTotal() / tx.getCantidad()
                    : 0;

            model.addRow(new Object[]{
                tx.getTipo(),
                tx.getCrypto_id(),
                String.format("%.6f", tx.getCantidad()),
                String.format("$%.4f", precioUnitario),
                String.format("$%.2f", tx.getTotal()),
                tx.getFecha()
            });
        }
    }

    private void cargarVolumen(ArrayList<VolumeData> volumenes) {
        if (volumenes == null) return;

        DefaultTableModel model = (DefaultTableModel) tablaVolumen.getModel();
        model.setRowCount(0);

        for (VolumeData volumen : volumenes) {
            model.addRow(new Object[]{
                volumen.getNombre(),
                String.format("$%.2f", volumen.getVolumen())
            });
        }
    }

    private void refrescar() {
        refrescarEnSegundoPlano();
    }
    
    private void refrescarEnSegundoPlano() {
        if (refrescoEnProceso) {
            return;
        }
        
        refrescoEnProceso = true;
        new SwingWorker<DashboardData, Void>() {
            @Override
            protected DashboardData doInBackground() {
                DashboardData data = new DashboardData();
                data.market = controller.getMarket();
                data.wallet = controller.getWallet(usuarioActual.getId());
                data.history = controller.getHistory(usuarioActual.getId());
                data.volume = controller.getVolume();
                data.user = controller.login(usuarioActual.getNombre());
                return data;
            }
            
            @Override
            protected void done() {
                try {
                    DashboardData data = get();
                    aplicarDatos(data);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(Visual.this, "No se pudo refrescar la informacion.");
                } finally {
                    refrescoEnProceso = false;
                }
            }
        }.execute();
    }
    
    private void aplicarDatos(DashboardData data) {
        cargarMercado(data.market);
        calcularPreciosPromedioCompra(data.history);
        cargarWallet(data.wallet, data.market);
        cargarHistorial(data.history);
        cargarVolumen(data.volume);
        
        if (data.user != null) {
            usuarioActual = data.user;
            lblSaldo.setText("Saldo: $" + String.format("%.2f", usuarioActual.getSaldo_fiat()));
        }
    }
    
    private void ejecutarOperacion(Operacion operacion, String mensajeExito, String mensajeError) {
        btnComprar.setEnabled(false);
        btnVender.setEnabled(false);
        
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return operacion.ejecutar();
            }
            
            @Override
            protected void done() {
                try {
                    boolean ok = get();
                    JOptionPane.showMessageDialog(Visual.this, ok ? mensajeExito : mensajeError);
                    if (ok) {
                        refrescarEnSegundoPlano();
                    }
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(Visual.this, "Error: " + e.getMessage());
                } finally {
                    btnComprar.setEnabled(true);
                    btnVender.setEnabled(true);
                }
            }
        }.execute();
    }
    
    private void escucharMercadoEnVivo() {
        controller.addMarketListener(message -> {
            java.lang.reflect.Type listType = new TypeToken<ArrayList<Crypto>>(){}.getType();
            ArrayList<Crypto> market = gson.fromJson(message.getPayload().toString(), listType);
            SwingUtilities.invokeLater(() -> cargarMercado(market));
        });
    }
    
    private void escucharActualizacionesUsuario() {
        controller.addUserListener(message -> {
            int userId = Integer.parseInt(message.getPayload().toString());
            if (userId == usuarioActual.getId()) {
                refrescarEnSegundoPlano();
            }
        });
    }
    
    private interface Operacion {
        boolean ejecutar();
    }
    
    private static class DashboardData {
        ArrayList<Crypto> market;
        ArrayList<WalletItem> wallet;
        ArrayList<Transaction> history;
        ArrayList<VolumeData> volume;
        User user;
    }

    private static class IndicadorRenderer extends DefaultTableCellRenderer {
        private static final Color VERDE  = new Color(30, 140, 60);
        private static final Color ROJO   = new Color(200, 40, 40);
        private static final Color NEUTRO = new Color(100, 100, 100);

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setHorizontalAlignment(CENTER);
            setFont(getFont().deriveFont(Font.BOLD));

            if (value != null) {
                String texto = value.toString();
                if (texto.startsWith("▲")) {
                    setForeground(VERDE);
                } else if (texto.startsWith("▼")) {
                    setForeground(ROJO);
                } else {
                    setForeground(NEUTRO);
                }
            }
            return this;
        }
    }
}
