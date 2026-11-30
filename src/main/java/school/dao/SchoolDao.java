package school.dao;

import java.sql.*;
import java.util.*;
import school.database.Database;

/** JDBC boundary. Every value is bound; SQL structure is defined by services. */
public final class SchoolDao {
  private final Database database;

  public SchoolDao(Database database) {
    this.database = database;
  }

  public List<Map<String, Object>> query(String sql, Object... args) throws SQLException {
    try (Connection c = database.open()) {
      return query(c, sql, args);
    }
  }

  public static List<Map<String, Object>> query(Connection c, String sql, Object... args)
      throws SQLException {
    try (PreparedStatement s = c.prepareStatement(sql)) {
      bind(s, args);
      try (ResultSet r = s.executeQuery()) {
        List<Map<String, Object>> rows = new ArrayList<>();
        while (r.next()) {
          Map<String, Object> row = new LinkedHashMap<>();
          for (int i = 1; i <= r.getMetaData().getColumnCount(); i++)
            row.put(r.getMetaData().getColumnLabel(i).toLowerCase(Locale.ROOT), r.getObject(i));
          rows.add(row);
        }
        return rows;
      }
    }
  }

  public static int update(Connection c, String sql, Object... args) throws SQLException {
    try (PreparedStatement s = c.prepareStatement(sql)) {
      bind(s, args);
      return s.executeUpdate();
    }
  }

  private static void bind(PreparedStatement s, Object[] args) throws SQLException {
    for (int i = 0; i < args.length; i++) s.setObject(i + 1, args[i]);
  }

  @FunctionalInterface
  public interface Transaction<T> {
    T run(Connection c) throws Exception;
  }

  public <T> T transaction(Transaction<T> action) throws Exception {
    try (Connection c = database.open()) {
      c.setAutoCommit(false);
      try {
        T value = action.run(c);
        c.commit();
        return value;
      } catch (Exception e) {
        c.rollback();
        throw e;
      }
    }
  }
}
