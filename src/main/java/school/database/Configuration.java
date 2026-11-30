package school.database;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/** Installed apps store settings outside the installation directory, separately for each user. */
public final class Configuration {
  private Configuration() {}

  public static Path path() {
    String explicit = System.getProperty("school.config");
    if (explicit != null && !explicit.isBlank()) return Path.of(explicit).toAbsolutePath();
    Path local = Path.of("config/database.properties");
    if (!Boolean.getBoolean("school.installed") && Files.isRegularFile(local))
      return local.toAbsolutePath();
    String appData = System.getenv("APPDATA");
    Path base =
        appData == null || appData.isBlank()
            ? Path.of(System.getProperty("user.home"), ".config")
            : Path.of(appData);
    return base.resolve("EduCore").resolve("database.properties");
  }

  public static Properties read(Path path) throws IOException {
    Properties properties = new Properties();
    try (InputStream input = Files.newInputStream(path)) {
      properties.load(input);
    }
    return properties;
  }

  public static void save(Path path, DatabaseSettings settings) throws IOException {
    Properties properties = settings.properties();
    Path target = path.toAbsolutePath();
    Files.createDirectories(target.getParent());
    Path temporary = Files.createTempFile(target.getParent(), "database-", ".tmp");
    try {
      try (OutputStream output = Files.newOutputStream(temporary)) {
        properties.store(output, "EduCore database connection - keep this file private");
      }
      try {
        Files.move(
            temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(temporary);
    }
  }
}
