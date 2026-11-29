package com.bancamovil.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

import com.bancamovil.dao.TransactionDAO;
import com.bancamovil.models.Account;
import com.bancamovil.models.Transaction;
import com.bancamovil.utils.PDFExporter;

/**
 * Panel para ver el historial completo de transacciones con Gráficos Integrados
 */
public class HistoryPanel extends JPanel {

    private static final String FILTRO_TODOS = "TODOS";

    private DashboardFrame dashboard;
    private Account cuenta;
    private TransactionDAO transactionDAO;
    private JTable table;
    private DefaultTableModel tableModel;
    
    private List<Transaction> allTransactions;
    private String currentFilter = FILTRO_TODOS;
    private JPanel filterPanel;
    private JLabel lblTotalTransactions;

    // --- VARIABLES PARA EL GRÁFICO ---
    private DefaultCategoryDataset dataset;
    private JPanel chartPanelContainer;
    
    public HistoryPanel(DashboardFrame dashboard, Account cuenta) {
        this.dashboard = dashboard;
        this.cuenta = cuenta;
        this.transactionDAO = new TransactionDAO();
        this.dataset = new DefaultCategoryDataset();
        
        // Configuración básica del panel SIEMPRE
        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BG_LIGHT);
        setBorder(new EmptyBorder(25, 30, 25, 30));
        setOpaque(true);
        
        try {
            initComponents();
            cargarHistorial();
        } catch (Exception e) {
            System.err.println("❌ ERROR en HistoryPanel: " + e.getMessage());
            e.printStackTrace();
            mostrarError("Error al cargar historial: " + e.getMessage());
        }
    }
    
    private void mostrarError(String mensaje) {
        removeAll();
        JLabel errorLabel = new JLabel(mensaje, SwingConstants.CENTER);
        errorLabel.setFont(UITheme.FONT_SUBTITLE);
        errorLabel.setForeground(UITheme.ERROR);
        add(errorLabel, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
    
    private void initComponents() {
        JPanel topPanel = crearPanelSuperior();
        JScrollPane scrollPane = crearPanelTabla();
        JPanel southContainer = crearPanelInferior();
        
        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(southContainer, BorderLayout.SOUTH);
    }

    // ---------------------------------------------------------
    // 1. PANEL SUPERIOR (HEADER, STATS, FILTROS)
    // ---------------------------------------------------------
    private JPanel crearPanelSuperior() {
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.Y_AXIS));
        topPanel.setOpaque(false);
        
        topPanel.add(crearHeaderCard());
        topPanel.add(crearPanelFiltros());
        return topPanel;
    }

    private UITheme.RoundedPanel crearHeaderCard() {
        UITheme.RoundedPanel headerCard = new UITheme.RoundedPanel(20, UITheme.BG_CARD, true);
        headerCard.setLayout(new BorderLayout(20, 0));
        headerCard.setBorder(new EmptyBorder(20, 24, 20, 24));
        headerCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        headerCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        
        JLabel iconLabel = new JLabel(UITheme.ICON_HISTORY);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 42));
        
        JPanel titleInfo = new JPanel();
        titleInfo.setLayout(new BoxLayout(titleInfo, BoxLayout.Y_AXIS));
        titleInfo.setOpaque(false);
        
        JLabel titleLabel = new JLabel("Historial de Transacciones");
        titleLabel.setFont(UITheme.FONT_TITLE);
        titleLabel.setForeground(UITheme.TEXT_PRIMARY);
        
        JLabel subtitleLabel = new JLabel(cuenta.getTipoCuenta() + ": " + cuenta.getNumeroCuenta());
        subtitleLabel.setFont(UITheme.FONT_BODY);
        subtitleLabel.setForeground(UITheme.TEXT_SECONDARY);
        
        titleInfo.add(titleLabel);
        titleInfo.add(Box.createRigidArea(new Dimension(0, 4)));
        titleInfo.add(subtitleLabel);
        
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 0));
        statsPanel.setOpaque(false);
        
        lblTotalTransactions = new JLabel("0");
        lblTotalTransactions.setFont(UITheme.FONT_MONEY_SMALL);
        lblTotalTransactions.setForeground(UITheme.PRIMARY);
        statsPanel.add(createStatCard("Total Transacciones", lblTotalTransactions));
        
        headerCard.add(iconLabel, BorderLayout.WEST);
        headerCard.add(titleInfo, BorderLayout.CENTER);
        headerCard.add(statsPanel, BorderLayout.EAST);
        return headerCard;
    }

    private JPanel crearPanelFiltros() {
        filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterPanel.setOpaque(false);
        filterPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterPanel.setBorder(new EmptyBorder(15, 0, 5, 0));
        
        JLabel filterLabel = new JLabel("Filtrar por:");
        filterLabel.setFont(UITheme.FONT_BODY_BOLD);
        filterLabel.setForeground(UITheme.TEXT_SECONDARY);
        filterPanel.add(filterLabel);
        
        String[] filters = {FILTRO_TODOS, "TRANSFERENCIA", "DEPOSITO", "RETIRO", "PAGO_SERVICIO", "RECARGA"};
        String[] filterLabels = {"Todos", "Transferencias", "Depósitos", "Retiros", "Pagos", "Recargas"};
        Color[] filterColors = {UITheme.PRIMARY, UITheme.ACCENT_CYAN, UITheme.SUCCESS, UITheme.ACCENT_ORANGE, UITheme.ACCENT_PINK, UITheme.SECONDARY};
        
        for (int i = 0; i < filters.length; i++) {
            JButton filterBtn = createFilterButton(filterLabels[i], filters[i], filterColors[i]);
            if (i == 0) {
                filterBtn.setBackground(UITheme.PRIMARY);
                filterBtn.setForeground(Color.WHITE);
            }
            filterPanel.add(filterBtn);
        }
        return filterPanel;
    }

    // ---------------------------------------------------------
    // 2. TABLA DE TRANSACCIONES
    // ---------------------------------------------------------
    private JScrollPane crearPanelTabla() {
        String[] columnNames = {"Fecha", "Hora", "Tipo", "Descripción", "Monto", "Estado"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        table = crearTablaConHover(tableModel);
        configurarEstiloTabla();
        configurarHeaderTabla();
        configurarAnchoColumnas();
        aplicarRenderersTabla();
        
        JScrollPane scrollPane = new UITheme.RoundedScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        return scrollPane;
    }

    private JTable crearTablaConHover(DefaultTableModel model) {
        return new JTable(model) {
            private int hoveredRow = -1;
            
            {
                addMouseMotionListener(new MouseMotionAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent e) {
                        int row = rowAtPoint(e.getPoint());
                        if (row != hoveredRow) {
                            hoveredRow = row;
                            repaint();
                        }
                    }
                });
                
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseExited(MouseEvent e) {
                        hoveredRow = -1;
                        repaint();
                    }
                });
            }
            
            @Override
            public Component prepareRenderer(javax.swing.table.TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (row == hoveredRow && !isCellSelected(row, column)) {
                    c.setBackground(UITheme.BG_CARD_HOVER);
                }
                return c;
            }
            
            public int getHoveredRow() {
                return hoveredRow;
            }
        };
    }

    private void configurarEstiloTabla() {
        table.setFont(UITheme.FONT_BODY);
        table.setRowHeight(50);
        table.setBackground(UITheme.BG_CARD);
        table.setForeground(UITheme.TEXT_PRIMARY);
        table.setGridColor(new Color(UITheme.BORDER.getRed(), UITheme.BORDER.getGreen(), UITheme.BORDER.getBlue(), 50));
        table.setSelectionBackground(new Color(UITheme.PRIMARY.getRed(), UITheme.PRIMARY.getGreen(), UITheme.PRIMARY.getBlue(), 40));
        table.setSelectionForeground(UITheme.TEXT_PRIMARY);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 2));
        table.setFocusable(false);
        table.setRowSelectionAllowed(true);
    }

    private void configurarHeaderTabla() {
        JTableHeader header = table.getTableHeader();
        header.setBackground(UITheme.BG_DARK);
        header.setForeground(UITheme.TEXT_SECONDARY);
        header.setFont(UITheme.FONT_BODY_BOLD);
        header.setPreferredSize(new Dimension(header.getWidth(), 48));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, UITheme.PRIMARY));
        header.setReorderingAllowed(false);
        
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setBackground(UITheme.BG_DARK);
                label.setForeground(UITheme.TEXT_SECONDARY);
                label.setBorder(new EmptyBorder(0, 14, 0, 14));
                label.setFont(UITheme.FONT_BODY_BOLD);
                return label;
            }
        };
        headerRenderer.setHorizontalAlignment(SwingConstants.LEFT);
        
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setHeaderRenderer(headerRenderer);
        }
    }

    private void configurarAnchoColumnas() {
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(80);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
        table.getColumnModel().getColumn(3).setPreferredWidth(280);
        table.getColumnModel().getColumn(4).setPreferredWidth(130);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
    }

    private void aplicarRenderersTabla() {
        DefaultTableCellRenderer defaultRenderer = crearDefaultRenderer();
        DefaultTableCellRenderer tipoRenderer = crearTipoRenderer();
        DefaultTableCellRenderer montoRenderer = crearMontoRenderer(defaultRenderer);
        DefaultTableCellRenderer estadoRenderer = crearEstadoRenderer();
        
        for (int i = 0; i < table.getColumnCount(); i++) {
            if (i == 2) {
                table.getColumnModel().getColumn(i).setCellRenderer(tipoRenderer);
            } else if (i == 4) {
                table.getColumnModel().getColumn(i).setCellRenderer(montoRenderer);
            } else if (i == 5) {
                table.getColumnModel().getColumn(i).setCellRenderer(estadoRenderer);
            } else {
                table.getColumnModel().getColumn(i).setCellRenderer(defaultRenderer);
            }
        }
    }

    private DefaultTableCellRenderer crearDefaultRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                Color rowColor = row % 2 == 0 ? UITheme.BG_CARD : new Color(37, 50, 69);
                label.setBackground(isSelected ? table.getSelectionBackground() : rowColor);
                label.setForeground(UITheme.TEXT_PRIMARY);
                
                if (column == 3 && value != null) {
                    String text = value.toString();
                    if (text.length() > 40) {
                        label.setText(text.substring(0, 37) + "...");
                        label.setToolTipText(text);
                    } else {
                        label.setText(text);
                        label.setToolTipText(null);
                    }
                }
                
                label.setHorizontalAlignment(SwingConstants.LEFT);
                label.setFont(UITheme.FONT_BODY);
                label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                label.setOpaque(true);
                return label;
            }
        };
    }

    private DefaultTableCellRenderer crearTipoRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                Color rowColor = row % 2 == 0 ? UITheme.BG_CARD : new Color(37, 50, 69);
                panel.setBackground(isSelected ? table.getSelectionBackground() : rowColor);
                panel.setBorder(new EmptyBorder(0, 10, 0, 10));
                
                if (value != null) {
                    String tipo = value.toString();
                    Color badgeColor = getBadgeColor(tipo);
                    panel.add(crearBadgeLabel(tipo, badgeColor, UITheme.FONT_SMALL_BOLD, 35, 16, new EmptyBorder(6, 12, 6, 12)));
                }
                return panel;
            }
        };
    }

    private DefaultTableCellRenderer crearMontoRenderer(DefaultTableCellRenderer defaultRenderer) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = defaultRenderer.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                if (value != null) {
                    String montoStr = value.toString();
                    if (montoStr.startsWith("+")) {
                        c.setForeground(UITheme.SUCCESS);
                    } else if (montoStr.startsWith("-")) {
                        c.setForeground(UITheme.ERROR);
                    } else {
                        c.setForeground(UITheme.TEXT_PRIMARY);
                    }
                }
                ((JLabel) c).setHorizontalAlignment(SwingConstants.RIGHT);
                ((JLabel) c).setFont(UITheme.FONT_BODY_BOLD);
                ((JLabel) c).setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                return c;
            }
        };
    }

    private DefaultTableCellRenderer crearEstadoRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
                Color rowColor = row % 2 == 0 ? UITheme.BG_CARD : new Color(37, 50, 69);
                panel.setBackground(isSelected ? table.getSelectionBackground() : rowColor);
                panel.setBorder(new EmptyBorder(0, 6, 0, 6));
                
                if (value != null) {
                    String estado = value.toString();
                    boolean exitosa = estado.equals("EXITOSA");
                    Color statusColor = exitosa ? UITheme.SUCCESS : UITheme.TEXT_MUTED;
                    String icon = exitosa ? "✓ " : "○ ";
                    panel.add(crearBadgeLabel(icon + estado, statusColor, UITheme.FONT_CAPTION, 25, 14, new EmptyBorder(4, 10, 4, 10)));
                }
                return panel;
            }
        };
    }

    private JLabel crearBadgeLabel(String texto, Color color, Font font, int alpha, int radius, EmptyBorder border) {
        JLabel badge = new JLabel(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setFont(font);
        badge.setForeground(color);
        badge.setBorder(border);
        badge.setOpaque(false);
        return badge;
    }

    // ---------------------------------------------------------
    // 3. PANEL INFERIOR: GRÁFICO + BOTÓN VOLVER (INTEGRACIÓN)
    // ---------------------------------------------------------
    private JPanel crearPanelInferior() {
        JPanel southContainer = new JPanel();
        southContainer.setLayout(new BoxLayout(southContainer, BoxLayout.Y_AXIS));
        southContainer.setOpaque(false);
        
        chartPanelContainer = new JPanel(new BorderLayout());
        chartPanelContainer.setOpaque(false);
        
        JPanel bottomBtnPanel = new JPanel(new BorderLayout());
        bottomBtnPanel.setOpaque(false);
        bottomBtnPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
        
        JButton btnCerrar = UITheme.createSecondaryButton("Volver al Inicio", null);
        btnCerrar.addActionListener(e -> dashboard.mostrarDashboardHome());
        
        JButton btnExportarPDF = createExportButton();
        btnExportarPDF.addActionListener(e -> exportarPDF());
        
        bottomBtnPanel.add(btnCerrar, BorderLayout.WEST);
        bottomBtnPanel.add(btnExportarPDF, BorderLayout.EAST);
        
        southContainer.add(chartPanelContainer);
        southContainer.add(Box.createVerticalStrut(15));
        southContainer.add(bottomBtnPanel);
        return southContainer;
    }
    
    // --------------------------------------------------------------------------------
    // MÉTODOS DE LÓGICA (CARGAR DATOS Y ACTUALIZAR GRÁFICO)
    // --------------------------------------------------------------------------------
    
    private void cargarHistorial() {
        try {
            tableModel.setRowCount(0);
            allTransactions = transactionDAO.obtenerPorCuenta(cuenta.getId(), 50);
            
            if (allTransactions == null) {
                allTransactions = new ArrayList<>();
            }
            
            aplicarDatosATabla(allTransactions);
            lblTotalTransactions.setText(String.valueOf(allTransactions.size()));
            actualizarGrafico(allTransactions);
            
            System.out.println("✅ Historial cargado: " + allTransactions.size() + " transacciones");
        } catch (Exception e) {
            System.err.println("❌ Error al cargar historial: " + e.getMessage());
            e.printStackTrace();
            allTransactions = new ArrayList<>();
            lblTotalTransactions.setText("0");
        }
    }
    
    private void aplicarDatosATabla(List<Transaction> lista) {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        
        for (Transaction t : lista) {
            String fecha = t.getFechaTransaccion().format(dateFormatter);
            String hora = t.getFechaTransaccion().format(timeFormatter);
            String tipo = formatearTipo(t.getTipoTransaccion().toString());
            String descripcion = t.getDescripcion();
            String estado = t.getEstado().toString();
            
            String monto;
            boolean esIngreso = t.getCuentaDestinoId() != null &&  
                                 t.getCuentaDestinoId().equals(cuenta.getId()) &&
                                 (t.getCuentaOrigenId() == null || !t.getCuentaOrigenId().equals(cuenta.getId()));
            
            if (esIngreso) {
                monto = "+ " + cuenta.getMoneda() + " " + String.format("%.2f", t.getMonto());
            } else {
                monto = "- " + cuenta.getMoneda() + " " + String.format("%.2f", t.getMonto());
            }
            
            tableModel.addRow(new Object[]{fecha, hora, tipo, descripcion, monto, estado});
        }
    }

    /**
     * Lógica integrada del Gráfico de Barras
     */
    private void actualizarGrafico(List<Transaction> transacciones) {
        try {
            dataset.clear();
            
            Map<LocalDate, Double> ingresos = new TreeMap<>();
            Map<LocalDate, Double> egresos = new TreeMap<>();
            
            if (transacciones != null) {
                for (Transaction t : transacciones) {
                    if (t.getFechaTransaccion() == null || t.getMonto() == null) continue;
                    
                    LocalDate fecha = t.getFechaTransaccion().toLocalDate();
                    double monto = t.getMonto().doubleValue();
                    
                    boolean esEgreso = t.getCuentaOrigenId() != null && t.getCuentaOrigenId().equals(cuenta.getId());
                    
                    if (esEgreso) {
                        egresos.put(fecha, egresos.getOrDefault(fecha, 0.0) + monto);
                    } else {
                        ingresos.put(fecha, ingresos.getOrDefault(fecha, 0.0) + monto);
                    }
                }
            }
            
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM");
            
            for (LocalDate f : ingresos.keySet()) {
                 dataset.addValue(ingresos.get(f), "Ingresos", f.format(fmt));
            }
            for (LocalDate f : egresos.keySet()) {
                 dataset.addValue(egresos.get(f), "Egresos", f.format(fmt));
            }

            JFreeChart chart = ChartFactory.createBarChart(
                null,
                "Fecha",
                "Monto",
                dataset
            );
            
            chart.setBackgroundPaint(null);
            
            CategoryPlot plot = chart.getCategoryPlot();
            plot.setBackgroundPaint(UITheme.BG_CARD); 
            plot.setOutlineVisible(false);
            plot.setRangeGridlinePaint(UITheme.TEXT_SECONDARY);
            
            plot.getDomainAxis().setTickLabelPaint(UITheme.TEXT_SECONDARY);
            plot.getDomainAxis().setLabelPaint(UITheme.TEXT_PRIMARY);
            plot.getRangeAxis().setTickLabelPaint(UITheme.TEXT_SECONDARY);
            plot.getRangeAxis().setLabelPaint(UITheme.TEXT_PRIMARY);
            
            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, UITheme.SUCCESS);
            renderer.setSeriesPaint(1, UITheme.ERROR);
            renderer.setDrawBarOutline(false);
            
            ChartPanel cp = new ChartPanel(chart);
            cp.setOpaque(false);
            cp.setPreferredSize(new Dimension(0, 220));
            
            UITheme.RoundedPanel chartCard = new UITheme.RoundedPanel(20, UITheme.BG_CARD, true);
            chartCard.setLayout(new BorderLayout());
            chartCard.setBorder(new EmptyBorder(15, 15, 15, 15));
            
            JLabel titleChart = new JLabel("Flujo de Dinero (Últimas Transacciones)");
            titleChart.setFont(UITheme.FONT_BODY_BOLD);
            titleChart.setForeground(UITheme.TEXT_PRIMARY);
            titleChart.setBorder(new EmptyBorder(0, 0, 10, 0));
            
            chartCard.add(titleChart, BorderLayout.NORTH);
            chartCard.add(cp, BorderLayout.CENTER);
            
            chartPanelContainer.removeAll();
            chartPanelContainer.add(chartCard, BorderLayout.CENTER);
            chartPanelContainer.revalidate();
            chartPanelContainer.repaint();
            
        } catch (Exception e) {
            System.err.println("❌ Error al crear gráfico: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // --------------------------------------------------------------------------------
    // HELPERS Y LISTENERS (FILTROS, COLORES, ETC.)
    // --------------------------------------------------------------------------------
    
    private JPanel createStatCard(String title, JLabel valueLabel) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);
        
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UITheme.FONT_CAPTION);
        lblTitle.setForeground(UITheme.TEXT_SECONDARY);
        lblTitle.setAlignmentX(Component.RIGHT_ALIGNMENT);
        
        JPanel valuePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        valuePanel.setOpaque(false);
        valuePanel.add(valueLabel);
        
        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 4)));
        card.add(valuePanel);
        
        return card;
    }
    
    private JButton createFilterButton(String text, String filterType, Color color) {
        JButton btn = new JButton(text) {
            private float hoverProgress = 0f;
            private Timer hoverTimer;
            private boolean hovering = false;
            
            {
                hoverTimer = new Timer(16, e -> {
                    if (hovering && hoverProgress < 1f) {
                        hoverProgress = Math.min(1f, hoverProgress + 0.2f);
                        repaint();
                    } else if (!hovering && hoverProgress > 0f) {
                        hoverProgress = Math.max(0f, hoverProgress - 0.2f);
                        repaint();
                    } else {
                        ((Timer)e.getSource()).stop();
                    }
                });
                
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovering = true;
                        hoverTimer.start();
                    }
                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovering = false;
                        hoverTimer.start();
                    }
                });
            }
            
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                boolean isActive = filterType.equals(currentFilter);
                
                if (isActive) {
                    g2.setColor(color);
                } else {
                    Color bgColor = new Color(
                        UITheme.BG_CARD.getRed() + (int)((color.getRed() - UITheme.BG_CARD.getRed()) * hoverProgress * 0.3f),
                        UITheme.BG_CARD.getGreen() + (int)((color.getGreen() - UITheme.BG_CARD.getGreen()) * hoverProgress * 0.3f),
                        UITheme.BG_CARD.getBlue() + (int)((color.getBlue() - UITheme.BG_CARD.getBlue()) * hoverProgress * 0.3f)
                    );
                    g2.setColor(bgColor);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                
                if (!isActive) {
                    g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)(60 + hoverProgress * 60)));
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                }
                
                g2.dispose();
                super.paintComponent(g);
            }
        };
        
        btn.setFont(UITheme.FONT_SMALL_BOLD);
        btn.setForeground(filterType.equals(FILTRO_TODOS) ? Color.WHITE : UITheme.TEXT_SECONDARY);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        
        btn.addActionListener(e -> {
            currentFilter = filterType;
            updateFilterButtons();
            applyFilter();
        });
        
        return btn;
    }
    
    private void updateFilterButtons() {
        for (Component comp : filterPanel.getComponents()) {
            if (comp instanceof JButton) {
                JButton btn = (JButton) comp;
                String text = btn.getText();
                boolean isActive = isFilterActive(text);
                btn.setForeground(isActive ? Color.WHITE : UITheme.TEXT_SECONDARY);
                btn.repaint();
            }
        }
    }
    
    private boolean isFilterActive(String buttonText) {
        return switch (currentFilter) {
            case FILTRO_TODOS -> buttonText.equals("Todos");
            case "TRANSFERENCIA" -> buttonText.equals("Transferencias");
            case "DEPOSITO" -> buttonText.equals("Depósitos");
            case "RETIRO" -> buttonText.equals("Retiros");
            case "PAGO_SERVICIO" -> buttonText.equals("Pagos");
            case "RECARGA" -> buttonText.equals("Recargas");
            default -> false;
        };
    }
    
    private void applyFilter() {
        tableModel.setRowCount(0);
        if (allTransactions == null) return;
        
        List<Transaction> filteredList = new ArrayList<>();
        
        for (Transaction t : allTransactions) {
            if (currentFilter.equals(FILTRO_TODOS)) {
                filteredList.add(t);
            } else if (t.getTipoTransaccion().toString().equals(currentFilter)) {
                filteredList.add(t);
            }
        }
        
        aplicarDatosATabla(filteredList);
        lblTotalTransactions.setText(String.valueOf(filteredList.size()));
    }
    
    private Color getBadgeColor(String tipo) {
        if (tipo.contains("Transferencia")) return UITheme.ACCENT_CYAN;
        if (tipo.contains("Depósito")) return UITheme.SUCCESS;
        if (tipo.contains("Retiro")) return UITheme.ACCENT_ORANGE;
        if (tipo.contains("Pago")) return UITheme.ACCENT_PINK;
        if (tipo.contains("Recarga")) return UITheme.SECONDARY;
        return UITheme.TEXT_SECONDARY;
    }
    
    private String formatearTipo(String tipo) {
        return switch (tipo) {
            case "TRANSFERENCIA" -> "Transferencia Saliente";
            case "DEPOSITO" -> "Depósito Entrante";
            case "RETIRO" -> "Retiro ATM";
            case "PAGO_SERVICIO" -> "Pago de Servicio";
            case "RECARGA" -> "Recarga";
            default -> tipo;
        };
    }
    
    // --------------------------------------------------------------------------------
    // EXPORTAR A PDF
    // --------------------------------------------------------------------------------
    
    private JButton createExportButton() {
        JButton btn = new JButton("Exportar PDF") {
            private float hoverProgress = 0f;
            private Timer hoverTimer;
            private boolean hovering = false;
            
            {
                hoverTimer = new Timer(16, e -> {
                    if (hovering && hoverProgress < 1f) {
                        hoverProgress = Math.min(1f, hoverProgress + 0.15f);
                        repaint();
                    } else if (!hovering && hoverProgress > 0f) {
                        hoverProgress = Math.max(0f, hoverProgress - 0.15f);
                        repaint();
                    } else {
                        ((Timer)e.getSource()).stop();
                    }
                });
                
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovering = true;
                        hoverTimer.start();
                    }
                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovering = false;
                        hoverTimer.start();
                    }
                });
            }
            
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                Color baseColor = new Color(220, 38, 38);
                Color hoverColor = new Color(185, 28, 28);
                
                Color bgColor = new Color(
                    (int)(baseColor.getRed() + (hoverColor.getRed() - baseColor.getRed()) * hoverProgress),
                    (int)(baseColor.getGreen() + (hoverColor.getGreen() - baseColor.getGreen()) * hoverProgress),
                    (int)(baseColor.getBlue() + (hoverColor.getBlue() - baseColor.getBlue()) * hoverProgress)
                );
                
                g2.setColor(bgColor);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                
                g2.dispose();
                super.paintComponent(g);
            }
        };
        
        btn.setFont(UITheme.FONT_BODY_BOLD);
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(12, 24, 12, 24));
        btn.setPreferredSize(new Dimension(150, 44));
        
        return btn;
    }
    
    private void exportarPDF() {
        if (allTransactions == null || allTransactions.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "No hay transacciones para exportar.", 
                "Aviso", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Guardar Historial como PDF");
        fileChooser.setSelectedFile(new java.io.File("Historial_" + cuenta.getNumeroCuenta() + ".pdf"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Archivos PDF (*.pdf)", "pdf"));
        
        int result = fileChooser.showSaveDialog(this);
        
        if (result == JFileChooser.APPROVE_OPTION) {
            String rutaArchivo = fileChooser.getSelectedFile().getAbsolutePath();
            
            if (!rutaArchivo.toLowerCase().endsWith(".pdf")) {
                rutaArchivo += ".pdf";
            }
            
            boolean exito = PDFExporter.exportarHistorial(allTransactions, cuenta, rutaArchivo);
            
            if (exito) {
                int opcion = JOptionPane.showConfirmDialog(this,
                    "PDF exportado exitosamente.\n¿Desea abrir el archivo?",
                    "Éxito",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE);
                
                if (opcion == JOptionPane.YES_OPTION) {
                    try {
                        java.awt.Desktop.getDesktop().open(new java.io.File(rutaArchivo));
                    } catch (Exception e) {
                        System.err.println("No se pudo abrir el archivo: " + e.getMessage());
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this,
                    "Error al exportar el PDF. Revise la consola.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
