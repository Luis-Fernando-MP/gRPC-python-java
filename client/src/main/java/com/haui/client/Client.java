package com.haui.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import java.util.HashMap;
import java.util.Map;
import com.haui.grpc.*;

public class Client {
    private static final Color PRIMARY_COLOR = new Color(74, 30, 100);
    private static final Color SECONDARY_COLOR = new Color(220, 220, 220);
    private static final Color BACKGROUND_COLOR = new Color(240, 240, 240);
    private static final Color ACCENT_COLOR = new Color(138, 43, 226);
    private static final Color TEXT_COLOR = new Color(50, 50, 50);
    private static final Color SUCCESS_COLOR = new Color(76, 175, 80);
    private static JComboBox<String> regTipoMuebleComboBox;
    private static JTextField regCantidadField;
    private static JTextField consIdPedidoField;
    private static JTextField updIdPedidoEstadoField;
    private static JComboBox<String> updNuevoEstadoComboBox;
    private static JTextArea responseArea;
    private static JTable pedidosTable;
    private static JTable eventosTable;
    private static JTable inventarioTable;
    private static ManagedChannel channel;
    private static PedidosServiceGrpc.PedidosServiceBlockingStub stub;
    private static final Map<String, String> tiposMuebles = new HashMap<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Client::createAndShowGUI);
    }

    private static void createAndShowGUI() {
        initializeTiposMuebles();

        JFrame frame = new JFrame("Sistema de Gestión de Pedidos");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1400, 900);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BACKGROUND_COLOR);
        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(BACKGROUND_COLOR);
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tabbedPane.setBackground(PRIMARY_COLOR);
        tabbedPane.setForeground(Color.WHITE);
        tabbedPane.addTab("Registrar Pedido", createRegisterOrderPanel());
        tabbedPane.addTab("Consultar Pedido", createConsultOrderPanel());
        tabbedPane.addTab("Actualizar Estado", createUpdateOrderPanel());
        mainPanel.add(tabbedPane, BorderLayout.NORTH);
        JPanel actionPanel = createActionPanel();
        mainPanel.add(actionPanel, BorderLayout.CENTER);
        responseArea = createResponseArea();
        JScrollPane responseScrollPane = new JScrollPane(responseArea);
        responseScrollPane.setBorder(createTitledBorder("Respuesta del Servidor"));
        mainPanel.add(responseScrollPane, BorderLayout.SOUTH);
        JPanel tablesPanel = createTablesPanel();
        mainPanel.add(tablesPanel, BorderLayout.EAST);
        frame.add(mainPanel);
        frame.setVisible(true);
        initializeGrpcConnection();
        setupEventListeners(frame);
        refreshAllTables();
    }

    private static void initializeTiposMuebles() {
        tiposMuebles.put("Mesa de Comedor Roble", "Mesa de Comedor Roble");
        tiposMuebles.put("Silla Ergonómica Cuero", "Silla Ergonómica Cuero");
        tiposMuebles.put("Armario de 2 Puertas", "Armario de 2 Puertas");
        tiposMuebles.put("Cama King Size Acolchada", "Cama King Size Acolchada");
        tiposMuebles.put("Estantería Flotante", "Estantería Flotante");
        tiposMuebles.put("Escritorio en L", "Escritorio en L");
        tiposMuebles.put("Mesa Auxiliar Redonda", "Mesa Auxiliar Redonda");
    }

    private static void initializeGrpcConnection() {
        channel = ManagedChannelBuilder.forAddress("localhost", 4321)
                .usePlaintext()
                .build();
        stub = PedidosServiceGrpc.newBlockingStub(channel);
    }

    private static JPanel createRegisterOrderPanel() {
        JPanel panel = createStyledPanel("Registrar Nuevo Pedido", new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Tipo de Mueble:"), gbc);
        gbc.gridx = 1;
        regTipoMuebleComboBox = new JComboBox<>(tiposMuebles.keySet().toArray(new String[0]));
        regTipoMuebleComboBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        regTipoMuebleComboBox.setBackground(Color.WHITE);
        panel.add(regTipoMuebleComboBox, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Cantidad:"), gbc);
        gbc.gridx = 1;
        regCantidadField = new JTextField(25);
        styleTextField(regCantidadField);
        panel.add(regCantidadField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        JButton registerButton = createStyledButton("Registrar Pedido", ACCENT_COLOR);
        registerButton.addActionListener(e -> registrarPedido());
        panel.add(registerButton, gbc);
        return panel;
    }

    private static JPanel createConsultOrderPanel() {
        JPanel panel = createStyledPanel("Consultar Pedido", new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("ID de Pedido:"), gbc);
        gbc.gridx = 1;
        consIdPedidoField = new JTextField(25);
        styleTextField(consIdPedidoField);
        panel.add(consIdPedidoField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 2;
        JButton consultButton = createStyledButton("Consultar", ACCENT_COLOR);
        consultButton.addActionListener(e -> consultarPedido());
        panel.add(consultButton, gbc);
        return panel;
    }

    private static JPanel createUpdateOrderPanel() {
        JPanel panel = createStyledPanel("Actualizar Estado de Pedido", new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("ID de Pedido:"), gbc);
        gbc.gridx = 1;
        updIdPedidoEstadoField = new JTextField(25);
        styleTextField(updIdPedidoEstadoField);
        panel.add(updIdPedidoEstadoField, gbc);
        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Nuevo Estado:"), gbc);
        gbc.gridx = 1;
        updNuevoEstadoComboBox = new JComboBox<>(new String[]{
            "registrado", "confirmado", "pendiente_material", "entregado", "cancelado"
        });
        updNuevoEstadoComboBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        updNuevoEstadoComboBox.setBackground(Color.WHITE);
        panel.add(updNuevoEstadoComboBox, gbc);
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        JButton updateButton = createStyledButton("Actualizar Estado", ACCENT_COLOR);
        updateButton.addActionListener(e -> actualizarEstadoPedido());
        panel.add(updateButton, gbc);
        return panel;
    }

    private static JPanel createActionPanel() {
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        actionPanel.setBackground(BACKGROUND_COLOR);

        JButton listPedidosButton = createStyledButton("Listar Pedidos", ACCENT_COLOR);
        JButton listEventosButton = createStyledButton("Listar Eventos", ACCENT_COLOR);
        JButton listInventarioButton = createStyledButton("Listar Inventario", ACCENT_COLOR);
        JButton refreshAllButton = createStyledButton("Actualizar Todo", SUCCESS_COLOR);

        listPedidosButton.addActionListener(e -> listarPedidos());
        listEventosButton.addActionListener(e -> listarEventos());
        listInventarioButton.addActionListener(e -> consultarInventario());
        refreshAllButton.addActionListener(e -> refreshAllTables());

        actionPanel.add(listPedidosButton);
        actionPanel.add(listEventosButton);
        actionPanel.add(listInventarioButton);
        actionPanel.add(refreshAllButton);

        return actionPanel;
    }

    private static JTextArea createResponseArea() {
        JTextArea area = new JTextArea(6, 60);
        area.setEditable(false);
        area.setBackground(SECONDARY_COLOR);
        area.setForeground(TEXT_COLOR);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(PRIMARY_COLOR, 1),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        return area;
    }

    private static JPanel createTablesPanel() {
        JPanel tablesPanel = new JPanel(new GridLayout(1, 3, 15, 15));
        tablesPanel.setBackground(BACKGROUND_COLOR);

        pedidosTable = createStyledTable();
        eventosTable = createStyledTable();
        inventarioTable = createStyledTable();

        tablesPanel.add(createTableScrollPane(pedidosTable, "Lista de Pedidos"));
        tablesPanel.add(createTableScrollPane(eventosTable, "Lista de Eventos"));
        tablesPanel.add(createTableScrollPane(inventarioTable, "Inventario"));

        return tablesPanel;
    }

    private static void setupEventListeners(JFrame frame) {
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (channel != null && !channel.isShutdown()) {
                    channel.shutdown();
                }
            }
        });
    }

    private static JPanel createStyledPanel(String title, LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBorder(createTitledBorder(title));
        panel.setBackground(BACKGROUND_COLOR);
        return panel;
    }

    private static JButton createStyledButton(String text, Color backgroundColor) {
        JButton button = new JButton(text);
        button.setBackground(backgroundColor);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static void styleTextField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(SECONDARY_COLOR, 1),
            BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
    }

    private static JTable createStyledTable() {
        JTable table = new JTable();
        table.setBackground(Color.WHITE);
        table.setForeground(TEXT_COLOR);
        table.setGridColor(SECONDARY_COLOR);
        table.setSelectionBackground(ACCENT_COLOR.brighter());
        table.setSelectionForeground(Color.WHITE);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(25);
        table.getTableHeader().setBackground(PRIMARY_COLOR);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    private static JScrollPane createTableScrollPane(JTable table, String title) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(createTitledBorder(title));
        return scrollPane;
    }

    private static javax.swing.border.TitledBorder createTitledBorder(String title) {
        return BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(PRIMARY_COLOR, 1),
            title,
            javax.swing.border.TitledBorder.DEFAULT_JUSTIFICATION,
            javax.swing.border.TitledBorder.DEFAULT_POSITION,
            new Font("Segoe UI", Font.BOLD, 12),
            PRIMARY_COLOR
        );
    }

    private static void showAlert(String message, String title, int messageType) {
        JOptionPane.showMessageDialog(null, message, title, messageType);
    }

    private static void refreshAllTables() {
        SwingUtilities.invokeLater(() -> {
            listarPedidos();
            listarEventos();
            consultarInventario();
            responseArea.setText("Todos los datos han sido actualizados.");
        });
    }

    private static void registrarPedido() {
        String tipoMueble = (String) regTipoMuebleComboBox.getSelectedItem();
        String cantidadText = regCantidadField.getText().trim();
        if (tipoMueble == null || cantidadText.isEmpty()) {
            showAlert("Por favor, selecciona el tipo de mueble e ingresa la cantidad.",
                     "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int cantidad;
        try {
            cantidad = Integer.parseInt(cantidadText);
            if (cantidad <= 0) {
                showAlert("La cantidad debe ser un número positivo.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NumberFormatException ex) {
            showAlert("La cantidad debe ser un número válido.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            RegistroPedidoRequest request = RegistroPedidoRequest.newBuilder()
                .setTipoMueble(tipoMueble)
                .setCantidad(cantidad)
                .build();
            RegistroPedidoResponse response = stub.registrarPedido(request);
            StringBuilder result = new StringBuilder();
            result.append(String.format("Pedido registrado con éxito!\n"));
            result.append(String.format("ID Pedido: %d\n", response.getIdPedido()));
            result.append(String.format("Mensaje: %s\n", response.getMensaje()));
            result.append(String.format("Estado: %s\n", response.getEstado()));

            if (response.getMaterialesRequeridosCount() > 0) {
                result.append("Materiales requeridos:\n");
                for (MaterialRequerido mr : response.getMaterialesRequeridosList()) {
                    result.append(String.format("  - %s: %d unidades\n",
                        mr.getNombreMaterial(), mr.getCantidadRequerida()));
                }
            }
            responseArea.setText(result.toString());
            showAlert(String.format("Pedido registrado con éxito! ID: %d", response.getIdPedido()),
                     "Éxito", JOptionPane.INFORMATION_MESSAGE);

            regCantidadField.setText("");
            refreshAllTables();
        } catch (StatusRuntimeException ex) {
            String errorMessage = "Error gRPC: " + ex.getStatus().getDescription();
            responseArea.setText(errorMessage);
            showAlert(errorMessage, "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            String errorMessage = "Error inesperado: " + ex.getMessage();
            responseArea.setText(errorMessage);
            showAlert(errorMessage, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void consultarPedido() {
        String idPedidoText = consIdPedidoField.getText().trim();
        if (idPedidoText.isEmpty()) {
            showAlert("Por favor, ingresa un ID de pedido.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int idPedido;
        try {
            idPedido = Integer.parseInt(idPedidoText);
        } catch (NumberFormatException ex) {
            showAlert("El ID de pedido debe ser un número válido.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            ConsultarPedidoRequest request = ConsultarPedidoRequest.newBuilder()
                .setIdPedido(idPedido)
                .build();
            ConsultarPedidoResponse response = stub.consultarPedido(request);
            StringBuilder result = new StringBuilder();
            result.append(String.format("Detalles del Pedido ID: %d\n", response.getIdPedido()));
            result.append(String.format("Tipo de Mueble: %s\n", response.getTipoMueble()));
            result.append(String.format("Cantidad: %d\n", response.getCantidad()));
            result.append(String.format("Fecha: %s\n", response.getFecha()));
            result.append(String.format("Estado: %s\n", response.getEstado()));
            if (response.getMaterialesRequeridosCount() > 0) {
                result.append("Materiales Requeridos:\n");
                for (MaterialRequerido mr : response.getMaterialesRequeridosList()) {
                    result.append(String.format("  - %s: %d unidades\n",
                        mr.getNombreMaterial(), mr.getCantidadRequerida()));
                }
            }
            if (response.getMaterialesConsumidosCount() > 0) {
                result.append("Materiales Consumidos:\n");
                for (MaterialConsumido mc : response.getMaterialesConsumidosList()) {
                    result.append(String.format("  - %s: %d unidades\n",
                        mc.getNombreMaterial(), mc.getCantidadConsumida()));
                }
            }
            responseArea.setText(result.toString());
        } catch (StatusRuntimeException ex) {
            String errorMessage = "Error gRPC: " + ex.getStatus().getDescription();
            responseArea.setText(errorMessage);
            showAlert(errorMessage, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void actualizarEstadoPedido() {
        String idPedidoText = updIdPedidoEstadoField.getText().trim();
        String nuevoEstado = (String) updNuevoEstadoComboBox.getSelectedItem();
        if (idPedidoText.isEmpty()) {
            showAlert("Por favor, ingresa un ID de pedido.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int idPedido;
        try {
            idPedido = Integer.parseInt(idPedidoText);
        } catch (NumberFormatException ex) {
            showAlert("El ID de pedido debe ser un número válido.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        // Confirmación especial para cancelaciones
        if ("cancelado".equals(nuevoEstado)) {
            int confirm = JOptionPane.showConfirmDialog(
                null,
                "¿Está seguro de cancelar este pedido?\n" +
                "Si el pedido está confirmado, se restablecerán los materiales al inventario.",
                "Confirmar Cancelación",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            ActualizarEstadoPedidoRequest request = ActualizarEstadoPedidoRequest.newBuilder()
                .setIdPedido(idPedido)
                .setNuevoEstado(nuevoEstado)
                .build();
            ActualizarEstadoPedidoResponse response = stub.actualizarEstadoPedido(request);
            String message = String.format("Estado del pedido %d: %s", idPedido, response.getMensaje());
            responseArea.setText(message);
            if (response.getExito()) {
                String successMessage = "Estado del pedido actualizado con éxito!";
                if ("cancelado".equals(nuevoEstado)) {
                    successMessage += "\nLos materiales han sido restablecidos al inventario.";
                }
                showAlert(successMessage, "Éxito", JOptionPane.INFORMATION_MESSAGE);
                updIdPedidoEstadoField.setText("");
                refreshAllTables();
            } else {
                showAlert("Error: " + response.getMensaje(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (StatusRuntimeException ex) {
            String errorMessage = "Error gRPC: " + ex.getStatus().getDescription();
            responseArea.setText(errorMessage);
            showAlert(errorMessage, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void listarPedidos() {
        SwingUtilities.invokeLater(() -> {
            try {
                ListarPedidosRequest request = ListarPedidosRequest.newBuilder().build();
                ListarPedidosResponse response = stub.listarPedidos(request);
                String[] columnNames = {"ID", "Tipo de Mueble", "Cantidad", "Fecha", "Estado"};
                DefaultTableModel model = new DefaultTableModel(columnNames, 0);
                for (Pedido pedido : response.getPedidosList()) {
                    Object[] row = {
                        pedido.getIdPedido(),
                        pedido.getTipoMueble(),
                        pedido.getCantidad(),
                        pedido.getFecha(),
                        pedido.getEstado()
                    };
                    model.addRow(row);
                }
                pedidosTable.setModel(model);
            } catch (StatusRuntimeException ex) {
                responseArea.setText("Error al listar pedidos: " + ex.getStatus().getDescription());
            }
        });
    }

    private static void listarEventos() {
        SwingUtilities.invokeLater(() -> {
            try {
                ListarEventosRequest request = ListarEventosRequest.newBuilder().build();
                ListarEventosResponse response = stub.listarEventos(request);
                String[] columnNames = {"ID", "Tipo", "Descripción", "Fecha", "ID Pedido"};
                DefaultTableModel model = new DefaultTableModel(columnNames, 0);
                for (Evento evento : response.getEventosList()) {
                    Object[] row = {
                        evento.getIdEvento(),
                        evento.getTipoEvento(),
                        evento.getDescripcion(),
                        evento.getFecha(),
                        evento.getIdPedido() != 0 ? evento.getIdPedido() : "N/A"
                    };
                    model.addRow(row);
                }
                eventosTable.setModel(model);
            } catch (StatusRuntimeException ex) {
                responseArea.setText("Error al listar eventos: " + ex.getStatus().getDescription());
            }
        });
    }

    private static void consultarInventario() {
        SwingUtilities.invokeLater(() -> {
            try {
                ConsultarInventarioRequest request = ConsultarInventarioRequest.newBuilder().build();
                ConsultarInventarioResponse response = stub.consultarInventario(request);
                String[] columnNames = {"ID", "Material", "Cantidad Disponible"};
                DefaultTableModel model = new DefaultTableModel(columnNames, 0);
                for (Material material : response.getMaterialList()) {
                    Object[] row = {
                        material.getIdMaterial(),
                        material.getNombre(),
                        material.getCantidadDisponible()
                    };
                    model.addRow(row);
                }
                inventarioTable.setModel(model);
            } catch (StatusRuntimeException ex) {
                responseArea.setText("Error al consultar inventario: " + ex.getStatus().getDescription());
            }
        });
    }
}
