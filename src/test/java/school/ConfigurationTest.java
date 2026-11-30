package school;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.Properties;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import school.database.*;

class ConfigurationTest {
  @TempDir Path temporary;
  private String oldExplicit, oldInstalled;

  @BeforeEach
  void rememberProperties() {
    oldExplicit = System.getProperty("school.config");
    oldInstalled = System.getProperty("school.installed");
  }

  @AfterEach
  void restoreProperties() {
    restore("school.config", oldExplicit);
    restore("school.installed", oldInstalled);
  }

  private void restore(String key, String value) {
    if (value == null) System.clearProperty(key);
    else System.setProperty(key, value);
  }

  @Test
  void settingsRoundTripRetainsSpecialCharactersAndTls() throws Exception {
    Path path = temporary.resolve("user-settings/database.properties");
    var settings =
        new DatabaseSettings(
            "school-db.example",
            3307,
            "school_management",
            "school_app",
            "p@ss:=\\বাংলা",
            "VERIFY_IDENTITY");
    Configuration.save(path, settings);
    assertEquals(settings, DatabaseSettings.from(Configuration.read(path)));
    Configuration.save(
        path,
        new DatabaseSettings(
            "192.168.1.20", 3306, "school_management", "school_app", "changed", "REQUIRED"));
    assertEquals("192.168.1.20", DatabaseSettings.from(Configuration.read(path)).host());
    try (var files = Files.list(path.getParent())) {
      assertEquals(1, files.count());
    }
  }

  @Test
  void explicitPathIsHonoredAndInstalledSettingsIgnoreWorkingDirectory() {
    System.clearProperty("school.config");
    System.setProperty("school.installed", "true");
    Path normal = Configuration.path();
    assertTrue(normal.endsWith(Path.of("EduCore", "database.properties")));
    Path explicit = temporary.resolve("override.properties");
    System.setProperty("school.config", explicit.toString());
    assertEquals(explicit.toAbsolutePath(), Configuration.path());
  }

  @Test
  void invalidConnectionDetailsCannotInjectUrlOptions() {
    for (String host : new String[] {"", "http://school", "server:3306", "server/other?x=y"})
      assertThrows(
          IllegalArgumentException.class,
          () ->
              new DatabaseSettings(host, 3306, "school", "user", "password", "REQUIRED")
                  .validate());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DatabaseSettings("server", 0, "school", "user", "password", "REQUIRED").validate());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DatabaseSettings("server", 65536, "school", "user", "password", "REQUIRED")
                .validate());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DatabaseSettings(
                    "server", 3306, "school?allowMultiQueries=true", "user", "password", "REQUIRED")
                .validate());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DatabaseSettings("server", 3306, "school", " ", "password", "REQUIRED").validate());
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new DatabaseSettings("server", 3306, "school", "user", "password", "PREFERRED")
                .validate());
  }

  @Test
  void legacySettingsCanBeOpenedAndCredentialsAreRedacted() {
    Properties properties = new Properties();
    properties.setProperty("db.url", "jdbc:mysql://localhost:3307/school_management?useSSL=false");
    var settings = DatabaseSettings.from(properties);
    assertEquals("DISABLED", settings.sslMode());
    assertEquals(3307, settings.port());
    assertFalse(settings.toString().contains(settings.username()));
  }

  @Test
  void invalidSaveKeepsExistingFileAndMissingConfigurationHasUsefulError() throws Exception {
    Path path = temporary.resolve("database.properties");
    Configuration.save(path, DatabaseSettings.defaults());
    String original = Files.readString(path);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            Configuration.save(
                path,
                new DatabaseSettings("bad/url", 3306, "school", "user", "password", "REQUIRED")));
    assertEquals(original, Files.readString(path));
    System.setProperty("school.config", temporary.resolve("absent.properties").toString());
    assertTrue(
        assertThrows(java.io.IOException.class, Database::configured)
            .getMessage()
            .contains("Database Settings"));
  }
}
