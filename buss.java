package com;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;


public class Buss {

    // --- DATABASE CONFIG ---
    private static final String URL = "jdbc:mysql://localhost:3306/bus_reservation?useSSL=false&allowPublicKeyRetrieval=true";
    private static final String USER = "root";        // change to your MySQL username
    private static final String PASS = "MYSQL10";     // change to your MySQL password

    public static void main(String[] args) {
        SwingUtilities.invokeLater(LoginFrame::new);
    }

    // ---------- LOGIN FRAME ----------
    static class LoginFrame extends JFrame {
        JTextField usernameField;
        JPasswordField passwordField;

        LoginFrame() {
            setTitle("🚌 Bus Reservation Login");
            setSize(400, 250);
            setDefaultCloseOperation(EXIT_ON_CLOSE);
            setLocationRelativeTo(null);
            setLayout(new GridLayout(4, 2, 10, 10));
            getContentPane().setBackground(new Color(240, 250, 255));

            add(new JLabel("Username:"));
            usernameField = new JTextField();
            add(usernameField);

            add(new JLabel("Password:"));
            passwordField = new JPasswordField();
            add(passwordField);

            JButton loginBtn = new JButton("Login");
            JButton exitBtn = new JButton("Exit");

            add(exitBtn);
            add(loginBtn);

            loginBtn.addActionListener(e -> authenticate());
            exitBtn.addActionListener(e -> System.exit(0));

            setVisible(true);
        }

        private void authenticate() {
            String username = usernameField.getText();
            String password = new String(passwordField.getPassword());

            try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
                String sql = "SELECT role FROM users WHERE username=? AND password=?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, username);
                ps.setString(2, password);
                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    String role = rs.getString("role");
                    JOptionPane.showMessageDialog(this, "Login Successful as " + role);
                    dispose();
                    if ("admin".equalsIgnoreCase(role)) new AdminPanel();
                    else new UserPanel(username);
                } else {
                    JOptionPane.showMessageDialog(this, "Invalid Credentials", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database Connection Failed:\n" + ex.getMessage());
            }
        }
    }

    // ---------- ADMIN PANEL ----------
    static class AdminPanel extends JFrame {
        JTable busTable;
        DefaultTableModel busModel;

        AdminPanel() {
            setTitle("Admin Panel 🧑‍💼 - Manage Buses");
            setSize(700, 400);
            setLayout(new BorderLayout());
            getContentPane().setBackground(new Color(235, 247, 255));

            busModel = new DefaultTableModel(new String[]{"ID", "Bus Name", "Source", "Destination", "Seats"}, 0);
            busTable = new JTable(busModel);
            loadBusData();

            JPanel topPanel = new JPanel();
            JButton addBtn = new JButton("Add Bus");
            JButton editBtn = new JButton("Edit");
            JButton deleteBtn = new JButton("Delete");
            JButton refreshBtn = new JButton("Refresh");
            JButton logoutBtn = new JButton("Logout");

            topPanel.add(addBtn);
            topPanel.add(editBtn);
            topPanel.add(deleteBtn);
            topPanel.add(refreshBtn);
            topPanel.add(logoutBtn);

            add(topPanel, BorderLayout.NORTH);
            add(new JScrollPane(busTable), BorderLayout.CENTER);

            addBtn.addActionListener(e -> new BusForm(this, null));
            editBtn.addActionListener(e -> editBus());
            deleteBtn.addActionListener(e -> deleteBus());
            refreshBtn.addActionListener(e -> loadBusData());
            logoutBtn.addActionListener(e -> {
                dispose();
                new LoginFrame();
            });

            setVisible(true);
        }

        private void loadBusData() {
            busModel.setRowCount(0);
            try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT * FROM buses")) {
                while (rs.next()) {
                    busModel.addRow(new Object[]{
                            rs.getInt("id"),
                            rs.getString("bus_name"),
                            rs.getString("source"),
                            rs.getString("destination"),
                            rs.getInt("total_seats")
                    });
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        private void editBus() {
            int row = busTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Select a bus to edit!");
                return;
            }
            int id = (int) busModel.getValueAt(row, 0);
            new BusForm(this, id);
        }

        private void deleteBus() {
            int row = busTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Select a bus to delete!");
                return;
            }
            int id = (int) busModel.getValueAt(row, 0);
            try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
                PreparedStatement ps = conn.prepareStatement("DELETE FROM buses WHERE id=?");
                ps.setInt(1, id);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Bus deleted!");
                loadBusData();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // ---------- ADD/EDIT BUS FORM ----------
    static class BusForm extends JFrame {
        JTextField nameField, sourceField, destField, seatsField;
        Integer editId;
        AdminPanel parent;

        BusForm(AdminPanel parent, Integer editId) {
            this.parent = parent;
            this.editId = editId;

            setTitle(editId == null ? "Add Bus" : "Edit Bus");
            setSize(350, 250);
            setLayout(new GridLayout(5, 2, 10, 10));
            getContentPane().setBackground(new Color(245, 252, 255));

            add(new JLabel("Bus Name:"));
            nameField = new JTextField();
            add(nameField);

            add(new JLabel("Source:"));
            sourceField = new JTextField();
            add(sourceField);

            add(new JLabel("Destination:"));
            destField = new JTextField();
            add(destField);

            add(new JLabel("Seats:"));
            seatsField = new JTextField();
            add(seatsField);

            JButton saveBtn = new JButton("Save");
            add(new JLabel(""));
            add(saveBtn);

            saveBtn.addActionListener(e -> saveBus());

            if (editId != null) loadBusDetails();

            setVisible(true);
        }

        private void loadBusDetails() {
            try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
                PreparedStatement ps = conn.prepareStatement("SELECT * FROM buses WHERE id=?");
                ps.setInt(1, editId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    nameField.setText(rs.getString("bus_name"));
                    sourceField.setText(rs.getString("source"));
                    destField.setText(rs.getString("destination"));
                    seatsField.setText(String.valueOf(rs.getInt("total_seats")));
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        private void saveBus() {
            try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
                if (editId == null) {
                    PreparedStatement ps = conn.prepareStatement("INSERT INTO buses (bus_name, source, destination, total_seats) VALUES (?,?,?,?)");
                    ps.setString(1, nameField.getText());
                    ps.setString(2, sourceField.getText());
                    ps.setString(3, destField.getText());
                    ps.setInt(4, Integer.parseInt(seatsField.getText()));
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Bus added successfully!");
                } else {
                    PreparedStatement ps = conn.prepareStatement("UPDATE buses SET bus_name=?, source=?, destination=?, total_seats=? WHERE id=?");
                    ps.setString(1, nameField.getText());
                    ps.setString(2, sourceField.getText());
                    ps.setString(3, destField.getText());
                    ps.setInt(4, Integer.parseInt(seatsField.getText()));
                    ps.setInt(5, editId);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "Bus updated successfully!");
                }
                parent.loadBusData();
                dispose();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // ---------- USER PANEL ----------
    static class UserPanel extends JFrame {
        JTable busTable;
        DefaultTableModel busModel;

        UserPanel(String username) {
            setTitle("Welcome " + username + " 🧍‍♂️");
            setSize(600, 350);
            setLayout(new BorderLayout());
            getContentPane().setBackground(new Color(255, 250, 245));

            busModel = new DefaultTableModel(new String[]{"Bus Name", "Source", "Destination", "Seats Available"}, 0);
            busTable = new JTable(busModel);
            loadBusData();

            JButton logoutBtn = new JButton("Logout");
            logoutBtn.addActionListener(e -> {
                dispose();
                new LoginFrame();
            });

            add(new JScrollPane(busTable), BorderLayout.CENTER);
            add(logoutBtn, BorderLayout.SOUTH);

            setVisible(true);
        }

        private void loadBusData() {
            busModel.setRowCount(0);
            try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
                 Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT bus_name, source, destination, total_seats FROM buses")) {
                while (rs.next()) {
                    busModel.addRow(new Object[]{
                            rs.getString("bus_name"),
                            rs.getString("source"),
                            rs.getString("destination"),
                            rs.getInt("total_seats")
                    });
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
