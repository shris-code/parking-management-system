package com.shrishti.parking;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ParkingManagementApp extends JFrame {
    private static final String DB_URL = "jdbc:sqlite:parking.db";
    private static final int TOTAL_SLOTS = 20;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final DefaultTableModel activeModel = new DefaultTableModel(
            new String[]{"ID", "Vehicle No.", "Type", "Owner", "Slot", "Entry Time"}, 0) {
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new String[]{"ID", "Vehicle No.", "Type", "Owner", "Slot", "Entry", "Exit", "Fee (₹)"}, 0) {
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private JTable activeTable, historyTable;
    private JLabel totalLabel, availableLabel, occupiedLabel, incomeLabel;

    public ParkingManagementApp() {
        setTitle("Parking Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 680);
        setMinimumSize(new Dimension(850, 580));
        setLocationRelativeTo(null);
        initializeDatabase();
        buildUi();
        refreshAll();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void initializeDatabase() {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS parking_slots (
                    slot_no INTEGER PRIMARY KEY,
                    vehicle_type TEXT,
                    is_occupied INTEGER NOT NULL DEFAULT 0
                )""");
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS parking_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    vehicle_no TEXT NOT NULL,
                    vehicle_type TEXT NOT NULL,
                    owner_name TEXT NOT NULL,
                    slot_no INTEGER NOT NULL,
                    entry_time TEXT NOT NULL,
                    exit_time TEXT,
                    fee REAL DEFAULT 0,
                    status TEXT NOT NULL DEFAULT 'PARKED'
                )""");
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT OR IGNORE INTO parking_slots(slot_no,is_occupied) VALUES(?,0)")) {
                for (int i = 1; i <= TOTAL_SLOTS; i++) {
                    ps.setInt(1, i);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        } catch (SQLException e) {
            showError("Could not initialize database: " + e.getMessage());
        }
    }

    private void buildUi() {
        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBorder(new EmptyBorder(16, 18, 16, 18));
        main.setBackground(new Color(245, 247, 250));
        setContentPane(main);

        JLabel title = new JLabel("PARKING MANAGEMENT SYSTEM");
        title.setFont(new Font("SansSerif", Font.BOLD, 23));
        title.setForeground(new Color(29, 53, 87));
        JLabel subtitle = new JLabel("Vehicle entry • Slot allocation • Fee calculation • Parking history");
        subtitle.setForeground(new Color(90, 100, 115));
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 3));
        heading.setOpaque(false);
        heading.add(title);
        heading.add(subtitle);
        main.add(heading, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);
        main.add(center, BorderLayout.CENTER);

        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 0));
        stats.setOpaque(false);
        totalLabel = statCard(stats, "TOTAL SLOTS");
        availableLabel = statCard(stats, "AVAILABLE");
        occupiedLabel = statCard(stats, "OCCUPIED");
        incomeLabel = statCard(stats, "TOTAL COLLECTION");
        center.add(stats, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Active Parking", buildActivePanel());
        tabs.addTab("Parking History", buildHistoryPanel());
        center.add(tabs, BorderLayout.CENTER);

        JLabel footer = new JLabel("Rates: Bike ₹20/hour  |  Car ₹40/hour  |  Minimum charge: 1 hour");
        footer.setForeground(new Color(90, 100, 115));
        footer.setBorder(new EmptyBorder(3, 2, 0, 2));
        main.add(footer, BorderLayout.SOUTH);
    }

    private JLabel statCard(JPanel parent, String caption) {
        JPanel card = new JPanel(new BorderLayout(0, 5));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 237)),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel value = new JLabel("0");
        value.setFont(new Font("SansSerif", Font.BOLD, 23));
        value.setForeground(new Color(29, 53, 87));
        JLabel label = new JLabel(caption);
        label.setFont(new Font("SansSerif", Font.BOLD, 10));
        label.setForeground(new Color(105, 115, 130));
        card.add(value, BorderLayout.CENTER);
        card.add(label, BorderLayout.SOUTH);
        parent.add(card);
        return value;
    }

    private JPanel buildActivePanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(12, 4, 4, 4));
        activeTable = new JTable(activeModel);
        styleTable(activeTable);
        panel.add(new JScrollPane(activeTable), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton entry = new JButton(" + Vehicle Entry ");
        JButton exit = new JButton("Vehicle Exit / Calculate Fee");
        JButton refresh = new JButton("Refresh");
        entry.addActionListener(e -> showEntryDialog());
        exit.addActionListener(e -> processExit());
        refresh.addActionListener(e -> refreshAll());
        actions.add(entry); actions.add(exit); actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(12, 4, 4, 4));
        historyTable = new JTable(historyModel);
        styleTable(historyTable);
        panel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        JButton refresh = new JButton("Refresh History");
        refresh.addActionListener(e -> loadHistory());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(refresh);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(27);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(230, 236, 244));
        table.setSelectionBackground(new Color(215, 230, 245));
        table.setFillsViewportHeight(true);
    }

    private void showEntryDialog() {
        JTextField vehicleNo = new JTextField(15);
        JTextField owner = new JTextField(15);
        JComboBox<String> type = new JComboBox<>(new String[]{"Car", "Bike"});
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 9));
        form.add(new JLabel("Vehicle number:")); form.add(vehicleNo);
        form.add(new JLabel("Owner name:")); form.add(owner);
        form.add(new JLabel("Vehicle type:")); form.add(type);

        int result = JOptionPane.showConfirmDialog(this, form, "New Vehicle Entry",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String number = vehicleNo.getText().trim().toUpperCase();
        String ownerName = owner.getText().trim();
        String vehicleType = (String) type.getSelectedItem();
        if (number.isEmpty() || ownerName.isEmpty()) {
            showError("Please enter both vehicle number and owner name.");
            return;
        }

        try (Connection c = connect()) {
            try (PreparedStatement check = c.prepareStatement(
                    "SELECT COUNT(*) FROM parking_records WHERE vehicle_no=? AND status='PARKED'")) {
                check.setString(1, number);
                ResultSet rs = check.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    showError("This vehicle is already parked.");
                    return;
                }
            }

            int slot = findAvailableSlot(c);
            if (slot == -1) {
                showError("Parking is full. No slot is currently available.");
                return;
            }

            c.setAutoCommit(false);
            try (PreparedStatement update = c.prepareStatement(
                    "UPDATE parking_slots SET is_occupied=1, vehicle_type=? WHERE slot_no=?");
                 PreparedStatement insert = c.prepareStatement(
                    "INSERT INTO parking_records(vehicle_no,vehicle_type,owner_name,slot_no,entry_time,status) VALUES(?,?,?,?,?,'PARKED')")) {
                update.setString(1, vehicleType); update.setInt(2, slot); update.executeUpdate();
                insert.setString(1, number); insert.setString(2, vehicleType);
                insert.setString(3, ownerName); insert.setInt(4, slot);
                insert.setString(5, LocalDateTime.now().format(FORMAT)); insert.executeUpdate();
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
            JOptionPane.showMessageDialog(this, "Vehicle parked successfully!\nAllocated Slot: " + slot,
                    "Entry Successful", JOptionPane.INFORMATION_MESSAGE);
            refreshAll();
        } catch (SQLException e) {
            showError("Entry failed: " + e.getMessage());
        }
    }

    private int findAvailableSlot(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT slot_no FROM parking_slots WHERE is_occupied=0 ORDER BY slot_no LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("slot_no") : -1;
        }
    }

    private void processExit() {
        int row = activeTable.getSelectedRow();
        if (row < 0) {
            showError("Please select a parked vehicle from the table first.");
            return;
        }
        int recordId = (int) activeModel.getValueAt(activeTable.convertRowIndexToModel(row), 0);
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            int slot;
            String vehicle, type, entry;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT vehicle_no,vehicle_type,slot_no,entry_time FROM parking_records WHERE id=? AND status='PARKED'")) {
                ps.setInt(1, recordId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) { showError("This parking record is no longer active."); c.rollback(); return; }
                vehicle=rs.getString("vehicle_no"); type=rs.getString("vehicle_type");
                slot=rs.getInt("slot_no"); entry=rs.getString("entry_time");
            }

            LocalDateTime start = LocalDateTime.parse(entry, FORMAT);
            LocalDateTime end = LocalDateTime.now();
            long minutes = Math.max(1, Duration.between(start, end).toMinutes());
            long hours = Math.max(1, (long)Math.ceil(minutes / 60.0));
            double rate = type.equalsIgnoreCase("Car") ? 40.0 : 20.0;
            double fee = hours * rate;

            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE parking_records SET exit_time=?,fee=?,status='COMPLETED' WHERE id=?");
                 PreparedStatement slotPs = c.prepareStatement(
                    "UPDATE parking_slots SET is_occupied=0,vehicle_type=NULL WHERE slot_no=?")) {
                ps.setString(1, end.format(FORMAT)); ps.setDouble(2, fee); ps.setInt(3, recordId); ps.executeUpdate();
                slotPs.setInt(1, slot); slotPs.executeUpdate();
                c.commit();
            } catch (SQLException ex) { c.rollback(); throw ex; }

            JOptionPane.showMessageDialog(this,
                    "Vehicle: " + vehicle + "\nDuration charged: " + hours + " hour(s)\nParking fee: ₹" + String.format("%.2f", fee),
                    "Exit & Fee Receipt", JOptionPane.INFORMATION_MESSAGE);
            refreshAll();
        } catch (SQLException e) {
            showError("Exit failed: " + e.getMessage());
        }
    }

    private void refreshAll() {
        loadActive();
        loadHistory();
        loadStats();
    }

    private void loadActive() {
        activeModel.setRowCount(0);
        String sql = "SELECT id,vehicle_no,vehicle_type,owner_name,slot_no,entry_time FROM parking_records WHERE status='PARKED' ORDER BY entry_time";
        try (Connection c=connect(); Statement s=c.createStatement(); ResultSet rs=s.executeQuery(sql)) {
            while (rs.next()) activeModel.addRow(new Object[]{
                    rs.getInt("id"), rs.getString("vehicle_no"), rs.getString("vehicle_type"),
                    rs.getString("owner_name"), rs.getInt("slot_no"), rs.getString("entry_time")});
        } catch (SQLException e) { showError(e.getMessage()); }
    }

    private void loadHistory() {
        historyModel.setRowCount(0);
        String sql = "SELECT id,vehicle_no,vehicle_type,owner_name,slot_no,entry_time,exit_time,fee FROM parking_records ORDER BY id DESC";
        try (Connection c=connect(); Statement s=c.createStatement(); ResultSet rs=s.executeQuery(sql)) {
            while (rs.next()) historyModel.addRow(new Object[]{
                    rs.getInt("id"), rs.getString("vehicle_no"), rs.getString("vehicle_type"),
                    rs.getString("owner_name"), rs.getInt("slot_no"), rs.getString("entry_time"),
                    rs.getString("exit_time")==null ? "—" : rs.getString("exit_time"),
                    String.format("%.2f",rs.getDouble("fee"))});
        } catch (SQLException e) { showError(e.getMessage()); }
    }

    private void loadStats() {
        try (Connection c=connect(); Statement s=c.createStatement()) {
            ResultSet rs=s.executeQuery("SELECT COUNT(*) AS total, SUM(CASE WHEN is_occupied=0 THEN 1 ELSE 0 END) AS available FROM parking_slots");
            if (rs.next()) {
                int total=rs.getInt("total"), available=rs.getInt("available");
                totalLabel.setText(String.valueOf(total));
                availableLabel.setText(String.valueOf(available));
                occupiedLabel.setText(String.valueOf(total-available));
            }
            rs=s.executeQuery("SELECT COALESCE(SUM(fee),0) AS income FROM parking_records WHERE status='COMPLETED'");
            if (rs.next()) incomeLabel.setText("₹"+String.format("%.0f",rs.getDouble("income")));
        } catch (SQLException e) { showError(e.getMessage()); }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Parking Management System", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new ParkingManagementApp().setVisible(true);
        });
    }
}
