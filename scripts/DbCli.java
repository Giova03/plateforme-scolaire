import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;

/** Mini-client SQL (remplace psql, absent du sandbox). Usage : java DbCli.java "SELECT ..." */
public class DbCli {
    public static void main(String[] args) throws Exception {
        String url = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://127.0.0.1:5433/postgres");
        String user = System.getenv().getOrDefault("DB_USER", "postgres");
        String sql = args.length > 0 ? args[0] : "SELECT 1";
        try (Connection c = DriverManager.getConnection(url, user, "");
             Statement s = c.createStatement()) {
            String t = sql.trim().toUpperCase();
            if (t.startsWith("SELECT") || t.startsWith("SHOW")) {
                try (ResultSet r = s.executeQuery(sql)) {
                    ResultSetMetaData md = r.getMetaData();
                    int n = md.getColumnCount();
                    StringBuilder entetes = new StringBuilder();
                    for (int i = 1; i <= n; i++) {
                        entetes.append(md.getColumnName(i)).append(i < n ? " | " : "");
                    }
                    System.out.println(entetes);
                    int limite = 0;
                    while (r.next() && limite++ < 100) {
                        StringBuilder ligne = new StringBuilder();
                        for (int i = 1; i <= n; i++) {
                            ligne.append(r.getString(i)).append(i < n ? " | " : "");
                        }
                        System.out.println(ligne);
                    }
                }
            } else {
                int nb = s.executeUpdate(sql);
                System.out.println("OK (" + nb + " ligne(s))");
            }
        }
    }
}
