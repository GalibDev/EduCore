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
    Path path = Configuration.path();
    if (!Files.exists(path))
      throw new IOException(
          "Database configuration missing. Open Database Settings to connect to your school"
              + " server.");
    Properties p = Configuration.read(path);
    String url = p.getProperty("db.url", "");
    if (!url.startsWith("jdbc:mysql://")) throw new IOException("db.url must be a MySQL JDBC URL.");
    return new Database(url, p.getProperty("db.user", ""), p.getProperty("db.password", ""));
  }

  public Connection open() throws SQLException {
    return DriverManager.getConnection(url, user, password);
  }

  public static Database from(DatabaseSettings settings) {
    return new Database(settings.url(), settings.username(), settings.password());
  }

  /** Verify both credentials and the deployed schema without changing the shared database. */
  public void verifySchoolSchema() throws SQLException {
    try (Connection connection = open()) {
      for (String table :
          new String[] {
            "classes",
            "sections",
            "subjects",
            "teachers",
            "students",
            "assignments",
            "exams",
            "attendance",
            "marks",
            "portal_accounts",
            "parent_students",
            "library_books",
            "library_loans"
          }) {
        try (PreparedStatement statement =
            connection.prepareStatement(
                "SELECT "
                    + (table.equals("parent_students") ? "account_id,student_id" : "id")
                    + " FROM "
                    + table
                    + " WHERE 1=0")) {
          statement.executeQuery().close();
        }
      }
      try (PreparedStatement statement =
          connection.prepareStatement(
              "SELECT id,username,password_hash,display_name,role,teacher_id FROM users WHERE"
                  + " 1=0")) {
        statement.executeQuery().close();
      }
    }
  }
}
