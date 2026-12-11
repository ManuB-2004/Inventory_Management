
package db;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

    private static final String DEFAULT_URL =
        "jdbc:mysql://localhost:3306/ecommerce?serverTimezone=UTC";

    private static final String DEFAULT_USER = "root";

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
            password = System.getProperty("db.password");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                "Set DB_PASSWORD environment variable."
            );
        }

        String trustStore = System.getenv("DB_TRUSTSTORE");
        String trustPassword = System.getenv("DB_TRUSTSTORE_PASSWORD");

        if (trustStore != null && !trustStore.isBlank()) {
            System.setProperty("javax.net.ssl.trustStore", trustStore);
            System.setProperty("javax.net.ssl.trustStoreType", "PKCS12");

            if (trustPassword != null) {
                System.setProperty(
                    "javax.net.ssl.trustStorePassword", trustPassword
                );
            }
        }

        Class.forName("com.mysql.cj.jdbc.Driver");

        return DriverManager.getConnection(url, user, password);
    }
}
