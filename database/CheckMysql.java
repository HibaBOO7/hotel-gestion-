import java.sql.*;
import java.util.Arrays;
import javax.swing.*;

class CheckMysql {
    static String prompt() throws Exception {
        String[] result = new String[1];
        SwingUtilities.invokeAndWait(() -> {
            JPasswordField field = new JPasswordField(32);
            char mask = field.getEchoChar();
            JCheckBox show = new JCheckBox("Show password");
            show.addActionListener(e -> field.setEchoChar(show.isSelected() ? (char)0 : mask));
            field.addHierarchyListener(e -> {
                if (field.isShowing()) SwingUtilities.invokeLater(field::requestFocusInWindow);
            });
            Object[] items = {"MySQL password for hotelia@localhost", "Type or paste with Ctrl+V.", field, show};
            if (JOptionPane.showConfirmDialog(null, items, "Hotelia - MySQL",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                char[] value = field.getPassword();
                result[0] = new String(value);
                Arrays.fill(value, (char)0);
            }
            field.setText("");
        });
        return result[0];
    }
    public static void main(String[] args) throws Exception {
        while (true) {
            String password = prompt();
            if (password == null) return;
            if (password.isEmpty()) continue;
            try (Connection db = DriverManager.getConnection(System.getenv("HOTEL_URL"),
                    System.getenv("HOTEL_USER"), password);
                 Statement query = db.createStatement()) {
                query.executeQuery("SELECT id FROM utilisateur LIMIT 1").close();
            } catch (SQLException e) {
                if (e.getErrorCode() == 1045) {
                    JOptionPane.showMessageDialog(null, "MySQL rejected hotelia@localhost (1045). Check the password or reset it in Workbench.");
                    continue;
                }
                System.err.println("MySQL error " + e.getErrorCode() + " / " + e.getSQLState() + ". Check MySQL80, database and grants.");
                System.exit(1);
            }
            System.out.println("MySQL OK. Use your application email and password in Hotelia.");
            ProcessBuilder launcher = new ProcessBuilder("cmd.exe", "/d", "/c", "mvnw.cmd -ntp javafx:run").inheritIO();
            launcher.environment().put("HOTEL_PASSWORD", password);
            System.exit(launcher.start().waitFor());
        }
    }
}
