package db;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/ecommerce?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASS = "Koti@2002";

    public DBConnection() {
    }

    public static Connection getConnection() throws Exception {
        String url = System.getenv("DB_URL");
        if (url == null || url.isBlank()) {
            url = System.getProperty("db.url", DEFAULT_URL);
        }

        String user = System.getenv("DB_USER");
        if (user == null || user.isBlank()) {
            user = System.getProperty("db.user", DEFAULT_USER);
        }

        String password = System.getenv("DB_PASSWORD");
        if (password == null || password.isBlank()) {
            password = System.getProperty("db.password", DEFAULT_PASS);
        }

        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(url, user, password);
    }
}
