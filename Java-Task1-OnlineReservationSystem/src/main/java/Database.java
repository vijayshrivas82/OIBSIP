import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.*;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

public class Database {
    private static final String URL = "jdbc:sqlite:reservation.db";

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void init() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS users(username TEXT PRIMARY KEY, password TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS trains(number INTEGER PRIMARY KEY, name TEXT NOT NULL)");
            s.execute("CREATE TABLE IF NOT EXISTS reservations(pnr TEXT PRIMARY KEY, passenger TEXT, "
                    + "train_no INTEGER, train_name TEXT, class_type TEXT, journey_date TEXT, "
                    + "source TEXT, destination TEXT)");
            s.execute("INSERT OR IGNORE INTO trains VALUES (12627,'Karnataka Express'),"
                    + "(12639,'Brindavan Express'),(12007,'Mysuru Shatabdi'),"
                    + "(12951,'Mumbai Rajdhani'),(12301,'Howrah Rajdhani')");
            try (PreparedStatement p = c.prepareStatement("INSERT OR IGNORE INTO users VALUES (?,?)")) {
                p.setString(1, "admin");
                p.setString(2, hash("admin123"));
                p.executeUpdate();
            }
        }
    }

    // Plain SHA-256 keeps the demo short; real systems use a salted, slow hash.
    private static String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean login(String user, String password) throws SQLException {
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("SELECT 1 FROM users WHERE username=? AND password=?")) {
            p.setString(1, user);
            p.setString(2, hash(password));
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    public static String trainName(int number) throws SQLException {
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("SELECT name FROM trains WHERE number=?")) {
            p.setInt(1, number);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getString(1) : null;
            }
        }
    }

    public static String book(String passenger, int trainNo, String trainName, String classType,
                              String date, String source, String destination) throws SQLException {
        String pnr = String.valueOf(1_000_000_000L + new SecureRandom().nextLong(9_000_000_000L));
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("INSERT INTO reservations VALUES (?,?,?,?,?,?,?,?)")) {
            p.setString(1, pnr);
            p.setString(2, passenger);
            p.setInt(3, trainNo);
            p.setString(4, trainName);
            p.setString(5, classType);
            p.setString(6, date);
            p.setString(7, source);
            p.setString(8, destination);
            p.executeUpdate(); // the primary key rejects a duplicate PNR
        }
        return pnr;
    }

    public static Map<String, String> find(String pnr) throws SQLException {
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("SELECT * FROM reservations WHERE pnr=?")) {
            p.setString(1, pnr);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                Map<String, String> row = new LinkedHashMap<>();
                ResultSetMetaData m = r.getMetaData();
                for (int i = 1; i <= m.getColumnCount(); i++) {
                    row.put(m.getColumnName(i), r.getString(i));
                }
                return row;
            }
        }
    }

    public static boolean cancel(String pnr) throws SQLException {
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("DELETE FROM reservations WHERE pnr=?")) {
            p.setString(1, pnr);
            return p.executeUpdate() == 1;
        }
    }
}
