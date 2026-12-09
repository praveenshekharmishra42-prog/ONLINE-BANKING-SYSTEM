package online.banking.system.db;

import online.banking.system.exception.DatabaseException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Central JDBC connection factory (Singleton). Credentials are never defaulted in source code. */
public final class DBConnection {
    private static DBConnection instance;
    private final String url;
    private final String user;
    private final String password;

    private DBConnection() {
        Properties props = new Properties();
        try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read db.properties", e);
        }
        url = setting("db.url", "DB_URL", props,
                "jdbc:mysql://localhost:3306/online_banking?sslMode=DISABLED&allowPublicKeyRetrieval=true");
        user = setting("db.user", "DB_USER", props, null);
        password = setting("db.password", "DB_PASSWORD", props, null);
        if (user == null || user.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Database credentials are missing. Set DB_USER/DB_PASSWORD "
                    + "environment variables or configure db.properties (never commit real credentials).");
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL Connector/J is missing from the runtime classpath.", e);
        }
    }

    private static String setting(String key, String env, Properties props, String fallback) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) value = System.getenv(env);
        if (value == null || value.isBlank()) value = props.getProperty(key);
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    public static synchronized DBConnection getInstance() {
        if (instance == null) instance = new DBConnection();
        return instance;
    }

    public Connection getConnection() throws DatabaseException {
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException | IllegalStateException e) {
            throw new DatabaseException("Could not connect to the database. Check MySQL and DB_URL, DB_USER, DB_PASSWORD. "
                    + e.getMessage(), e);
        }
    }

    public static void rollbackQuietly(Connection con) {
        if (con != null) try { con.rollback(); } catch (SQLException ignored) {}
    }

    public static void closeQuietly(Connection con) {
        if (con != null) try { con.close(); } catch (SQLException ignored) {}
    }
}
