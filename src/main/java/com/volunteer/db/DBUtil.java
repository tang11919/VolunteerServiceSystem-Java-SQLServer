package com.volunteer.db;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** 数据库连接工具：优先读取程序运行目录下的 db.properties。 */
public final class DBUtil {

    private static final String DEFAULT_URL =
            "jdbc:sqlserver://localhost:1433;databaseName=VolunteerServiceDB;"
                    + "encrypt=false;trustServerCertificate=true;loginTimeout=10";
    private static final String DEFAULT_USER = "volunteer_app";
    private static final String DEFAULT_PASSWORD = "Volunteer@2026";

    private static String url;
    private static String username;
    private static String password;

    static {
        Properties props = new Properties();
        File externalConfig = new File("db.properties");

        if (externalConfig.isFile()) {
            try (FileInputStream in = new FileInputStream(externalConfig)) {
                props.load(in);
            } catch (IOException e) {
                throw new ExceptionInInitializerError("读取 db.properties 失败：" + e.getMessage());
            }
        } else {
            try (InputStream in = DBUtil.class.getResourceAsStream("/db.properties")) {
                if (in != null) {
                    props.load(in);
                }
            } catch (IOException e) {
                throw new ExceptionInInitializerError("读取类路径 db.properties 失败：" + e.getMessage());
            }
        }

        url = props.getProperty("db.url", DEFAULT_URL);
        username = props.getProperty("db.user", DEFAULT_USER);
        password = props.getProperty("db.password", DEFAULT_PASSWORD);

        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                    "未找到 SQL Server JDBC 驱动，请确认 lib 目录中存在 mssql-jdbc jar。");
        }
    }

    private DBUtil() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    /** 安静回滚，供异常处理路径使用。 */
    public static void rollbackQuietly(Connection connection) {
        if (connection != null) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
                // 触发器可能已经回滚事务，这里无需再次抛出。
            }
        }
    }

    public static void closeQuietly(AutoCloseable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception ignored) {
                // 关闭异常不影响主业务提示。
            }
        }
    }

    /** 提取 SQL 异常链中最有价值的信息。 */
    public static String rootMessage(Throwable error) {
        Throwable current = error;
        String message = error.getMessage();
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
            if (current.getMessage() != null && !current.getMessage().trim().isEmpty()) {
                message = current.getMessage();
            }
        }
        if (message == null) {
            return error.getClass().getSimpleName();
        }
        int newline = message.indexOf('\n');
        return newline > 0 ? message.substring(0, newline).trim() : message.trim();
    }
}
