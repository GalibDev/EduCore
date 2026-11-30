package school.database;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The connection details supported by the first-run wizard. Never log this record. */
public record DatabaseSettings(
    String host, int port, String database, String username, String password, String sslMode) {
  public static DatabaseSettings defaults() {
    return new DatabaseSettings(
        "localhost", 3306, "school_management", "school_app", "", "REQUIRED");
  }

  public void validate() {
    if (host == null || !host.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,252}"))
      throw new IllegalArgumentException(
          "Enter a server IP address or hostname, without http:// or a port.");
    if (port < 1 || port > 65535)
      throw new IllegalArgumentException("Port must be between 1 and 65535.");
    if (database == null || !database.matches("[A-Za-z0-9_]{1,64}"))
      throw new IllegalArgumentException(
          "Database name may contain letters, numbers and underscores (up to 64 characters).");
    if (username == null || username.isBlank())
      throw new IllegalArgumentException("Database username is required.");
    if (password == null) throw new IllegalArgumentException("Enter a database password.");
    if (!Set.of("REQUIRED", "VERIFY_IDENTITY", "DISABLED").contains(sslMode))
      throw new IllegalArgumentException("Choose a supported connection security mode.");
  }

  public String url() {
    validate();
    return "jdbc:mysql://"
        + host
        + ":"
        + port
        + "/"
        + database
        + "?connectTimeout=5000&socketTimeout=15000&sslMode="
        + sslMode;
  }

  public Properties properties() {
    Properties properties = new Properties();
    properties.setProperty("db.url", url());
    properties.setProperty("db.user", username);
    properties.setProperty("db.password", password);
    return properties;
  }

  public static DatabaseSettings from(Properties properties) {
    URI uri = URI.create(properties.getProperty("db.url", defaults().url()).substring(5));
    Map<String, String> options = new HashMap<>();
    if (uri.getRawQuery() != null)
      for (String pair : uri.getRawQuery().split("&")) {
        String[] parts = pair.split("=", 2);
        if (parts.length == 2)
          options.put(parts[0], URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
      }
    String sslMode =
        options.getOrDefault(
            "sslMode", "false".equalsIgnoreCase(options.get("useSSL")) ? "DISABLED" : "REQUIRED");
    return new DatabaseSettings(
        uri.getHost(),
        uri.getPort() < 0 ? 3306 : uri.getPort(),
        uri.getPath() == null ? "school_management" : uri.getPath().replaceFirst("^/", ""),
        properties.getProperty("db.user", "school_app"),
        properties.getProperty("db.password", ""),
        sslMode);
  }

  @Override
  public String toString() {
    return "DatabaseSettings[credentials redacted]";
  }
}
