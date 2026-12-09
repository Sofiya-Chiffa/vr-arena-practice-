package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Подключение к базе данных PostgreSQL.
public final class DBConnection {
    public static final String DEFAULT_URL  = "jdbc:postgresql://localhost:5432/vr_arena";
    public static final String DEFAULT_USER = "postgres";
    public static final String DEFAULT_PASS = "postgres";

    private DBConnection() {}

    // Открывает новое соединение с базой
    public static Connection getConnection() throws SQLException {
        String url  = System.getenv().getOrDefault("DB_URL",      DEFAULT_URL);
        String user = System.getenv().getOrDefault("DB_USER",      DEFAULT_USER);
        String pass = System.getenv().getOrDefault("DB_PASSWORD",  DEFAULT_PASS);

        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "Драйвер PostgreSQL JDBC не найден. Добавьте postgresql-*.jar в classpath.", e);
        }

        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", pass);
        return DriverManager.getConnection(url, props);
    }

    // Проверяет, доступна ли база
    public static boolean isAvailable() {
        try (Connection ignored = getConnection()) {
            return true;
        } catch (SQLException e) {
            return false;
        }
    }
}
