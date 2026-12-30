import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Database.init();
                showLogin();
            } catch (SQLException e) {
                error(null, "Database error: " + e.getMessage());
            }
        });
    }

    private static void showLogin() {
        JFrame frame = new JFrame("Login");
        JTextField user = new JTextField(15);
        JPasswordField pass = new JPasswordField(15);
        JButton login = new JButton("Login");

        JPanel panel = form();
        row(panel, "Username", user);
        row(panel, "Password", pass);
        row(panel, "", login);

        login.addActionListener(e -> {
            String name = user.getText().trim();
            String password = new String(pass.getPassword());
            if (name.isEmpty() || password.isEmpty()) {
                error(frame, "Enter username and password.");
                return;
            }
            try {
                if (Database.login(name, password)) {
                    frame.dispose();
                    showMain();
                } else {
                    error(frame, "Access denied: invalid credentials.");
                    pass.setText("");
                }
            } catch (SQLException ex) {
                error(frame, "Database error: " + ex.getMessage());
            }
        });
        frame.getRootPane().setDefaultButton(login);
        show(frame, panel);
    }

    private static void showMain() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Reservation", reservationPanel());
        tabs.addTab("Cancellation", cancellationPanel());
        show(new JFrame("Online Reservation System"), tabs);
    }

    private static JPanel reservationPanel() {
        JTextField passenger = new JTextField(18), trainNo = new JTextField(18),
                trainName = new JTextField(18), date = new JTextField(18),
                source = new JTextField(18), destination = new JTextField(18);
        trainName.setEditable(false);
        JComboBox<String> classType = new JComboBox<>(
                new String[]{"Sleeper", "AC 3 Tier", "AC 2 Tier", "AC First Class", "Chair Car"});
        JButton book = new JButton("Book Ticket");

        onChange(trainNo, () -> {
            String text = trainNo.getText().trim();
            String name = null;
            if (text.matches("\\d{1,6}")) {
                try {
                    name = Database.trainName(Integer.parseInt(text));
                } catch (SQLException ex) {
                    error(trainNo, "Database error: " + ex.getMessage());
                }
            }
            trainName.setText(name == null ? "" : name);
        });

        JPanel panel = form();
        row(panel, "Passenger name", passenger);
        row(panel, "Train number", trainNo);
        row(panel, "Train name", trainName);
        row(panel, "Class", classType);
        row(panel, "Journey date (YYYY-MM-DD)", date);
        row(panel, "Source station", source);
        row(panel, "Destination station", destination);
        row(panel, "", book);

        book.addActionListener(e -> {
            String p = passenger.getText().trim(), t = trainNo.getText().trim(),
                    d = date.getText().trim(), from = source.getText().trim(),
                    to = destination.getText().trim();
            if (p.isEmpty() || t.isEmpty() || d.isEmpty() || from.isEmpty() || to.isEmpty()) {
                error(panel, "All fields are required.");
                return;
            }
            if (!t.matches("\\d+")) {
                error(panel, "Train number must be numeric.");
                return;
            }
            if (trainName.getText().isEmpty()) {
                error(panel, "Train not found. Try 12627, 12639, 12007, 12951 or 12301.");
                return;
            }
            try {
                if (LocalDate.parse(d).isBefore(LocalDate.now())) {
                    error(panel, "Journey date cannot be in the past.");
                    return;
                }
            } catch (DateTimeParseException ex) {
                error(panel, "Enter a valid date as YYYY-MM-DD.");
                return;
            }
            if (from.equalsIgnoreCase(to)) {
                error(panel, "Source and destination must be different.");
                return;
            }
            try {
                String pnr = Database.book(p, Integer.parseInt(t), trainName.getText(),
                        (String) classType.getSelectedItem(), d, from, to);
                JOptionPane.showMessageDialog(panel, details(Database.find(pnr)),
                        "Booking Confirmed", JOptionPane.INFORMATION_MESSAGE);
                for (JTextField f : new JTextField[]{passenger, trainNo, date, source, destination}) {
                    f.setText("");
                }
            } catch (SQLException ex) {
                error(panel, "Booking failed: " + ex.getMessage());
            }
        });
        return panel;
    }

    private static JPanel cancellationPanel() {
        JTextField pnr = new JTextField(14);
        JButton fetch = new JButton("Fetch");
        JButton cancel = new JButton("Confirm Cancellation");
        JTextArea info = new JTextArea(9, 30);
        info.setEditable(false);
        cancel.setEnabled(false);

        // Editing the PNR clears old details, so the wrong ticket cannot be cancelled.
        onChange(pnr, () -> {
            info.setText("");
            cancel.setEnabled(false);
        });

        JPanel top = new JPanel();
        top.add(new JLabel("PNR number"));
        top.add(pnr);
        top.add(fetch);
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(info), BorderLayout.CENTER);
        panel.add(cancel, BorderLayout.SOUTH);

        fetch.addActionListener(e -> {
            String id = pnr.getText().trim();
            if (!id.matches("\\d{10}")) {
                error(panel, "PNR must be a 10-digit number.");
                return;
            }
            try {
                Map<String, String> row = Database.find(id);
                if (row == null) {
                    error(panel, "No booking found for this PNR.");
                    return;
                }
                info.setText(details(row));
                cancel.setEnabled(true);
            } catch (SQLException ex) {
                error(panel, "Database error: " + ex.getMessage());
            }
        });

        cancel.addActionListener(e -> {
            int answer = JOptionPane.showConfirmDialog(panel, "Are you sure you want to cancel this ticket?",
                    "Confirm", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) return;
            try {
                boolean done = Database.cancel(pnr.getText().trim());
                pnr.setText("");
                JOptionPane.showMessageDialog(panel, done ? "Ticket cancelled." : "Booking no longer exists.");
            } catch (SQLException ex) {
                error(panel, "Cancellation failed: " + ex.getMessage());
            }
        });
        return panel;
    }

    private static String details(Map<String, String> r) {
        return "PNR: " + r.get("pnr") + "\nPassenger: " + r.get("passenger")
                + "\nTrain: " + r.get("train_no") + " - " + r.get("train_name")
                + "\nClass: " + r.get("class_type") + "\nDate: " + r.get("journey_date")
                + "\nFrom: " + r.get("source") + "\nTo: " + r.get("destination");
    }

    private static JPanel form() {
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        return p;
    }

    private static void row(JPanel p, String label, JComponent field) {
        p.add(new JLabel(label));
        p.add(field);
    }

    private static void show(JFrame frame, JComponent content) {
        frame.setContentPane(content);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private static void onChange(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { action.run(); }
            public void removeUpdate(DocumentEvent e) { action.run(); }
            public void changedUpdate(DocumentEvent e) { action.run(); }
        });
    }
}
