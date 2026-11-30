package school.database;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.Properties;

public final class Database {
  private final String url, user, password;

  public Database(String url, String user, String password) {
    this.url = url;
    this.user = user;
    this.password = password;
  }

  public static Database configured() throws IOException {
    Path path = Path.of(System.getProperty("school.config", "config/database.properties"));
    Properties p = new Properties();
    if (!Files.exists(path))
      throw new IOException(
          "Database configuration missing. Copy config/database.properties.example to"
              + " config/database.properties and edit it.");
    try (InputStream in = Files.newInputStream(path)) {
      p.load(in);
    }
    String url = p.getProperty("db.url", "");
    if (!url.startsWith("jdbc:mysql://")) throw new IOException("db.url must be a MySQL JDBC URL.");
    return new Database(url, p.getProperty("db.user", ""), p.getProperty("db.password", ""));
  }

  public Connection open() throws SQLException {
    return DriverManager.getConnection(url, user, password);
  }
}
