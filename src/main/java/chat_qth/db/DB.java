package chat_qth.db;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Simple database helper.
 * - Reads settings from src/main/resources/db.properties
 * - Provides DB.get() to obtain a JDBC Connection
 */
public final class DB {
    private static String URL;
    private static String USER;
    private static String PASS;

    private DB() {}

    static {
        try {
            // Ensure MySQL driver is loaded (MySQL Connector/J 8/9)
            Class.forName("com.mysql.cj.jdbc.Driver");

            Properties p = new Properties();
            try (InputStream is = DB.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (is == null) {
                    throw new IllegalStateException("Missing db.properties on classpath (src/main/resources)");
                }
                p.load(is);
            }
            URL = p.getProperty("db.url");
            USER = p.getProperty("db.user");
            PASS = p.getProperty("db.pass");
            if (URL == null || USER == null || PASS == null) {
                throw new IllegalStateException("db.properties must contain db.url, db.user, db.pass");
            }
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Get a new JDBC connection. Caller should close() it when done (try-with-resources recommended).
     */
    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}

