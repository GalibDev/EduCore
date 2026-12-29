package school.service;

import static school.dao.SchoolDao.*;
import static school.service.SchoolService.number;

import java.sql.*;
import java.util.*;
import school.dao.SchoolDao;
import school.model.*;

/** Student/parent reads always constrain the student in SQL; no class roster is exposed. */
public final class PortalService {
  private final SchoolDao dao;
  private final User user;

  public PortalService(SchoolDao dao, User user) {
    this.dao = dao;
    this.user = user;
  }

  public static User login(SchoolDao dao, String username, char[] password, String role)
      throws Exception {
    try {
      if (!Set.of("STUDENT", "PARENT").contains(role))
        throw new SecurityException("Select Student or Parent.");
      List<Map<String, Object>> rows;
      try {
        rows =
            dao.query(
                "SELECT id,username,display_name,password_hash FROM portal_accounts WHERE"
                    + " username=? AND role=? AND active=TRUE",
                username.trim(),
                role);
      } catch (SQLException e) {
        if (e.getSQLState() != null && e.getSQLState().startsWith("42"))
          throw new IllegalArgumentException(
              "Student/Parent accounts require the database update. Ask your administrator to run"
                  + " database/upgrade-1.2.0.sql once.",
              e);
        throw e;
      }
      if (rows.isEmpty()
          || !Passwords.verify(password, rows.get(0).get("password_hash").toString()))
        throw new IllegalArgumentException(
            "Incorrect username, password or role, or account is disabled.");
      var row = rows.get(0);
      return new User(
          number(row, "id"),
          row.get("username").toString(),
          row.get("display_name").toString(),
          role,
          null);
    } finally {
      Arrays.fill(password, '\0');
    }
  }

  private void admin() {
    if (user == null || !user.admin())
      throw new SecurityException("Only administrators can manage portal accounts.");
  }

  void active(Connection c) throws Exception {
    if (user == null || !user.portal())
      throw new SecurityException("Student or Parent login required.");
    if (query(
            c,
            "SELECT id FROM portal_accounts WHERE id=? AND username=? AND role=? AND active=TRUE",
            user.id(),
            user.username(),
            user.role())
        .isEmpty())
      throw new SecurityException("This account has been disabled or changed. Sign in again.");
  }

  private String scope() {
    return user.role().equals("STUDENT")
        ? "st.id IN (SELECT student_id FROM portal_accounts WHERE id=?)"
        : "st.id IN (SELECT student_id FROM parent_students WHERE account_id=?)";
  }

  void studentAccess(Connection c, long student) throws Exception {
    active(c);
    if (query(c, "SELECT st.id FROM students st WHERE st.id=? AND " + scope(), student, user.id())
        .isEmpty())
      throw new SecurityException("You do not have access to this student's information.");
  }

  public List<Map<String, Object>> students() throws Exception {
    return dao.transaction(
        c -> {
          active(c);
          return query(
              c,
              "SELECT"
                  + " st.id,st.student_code,st.name,st.roll,st.gender,st.guardian_phone,st.admission_date,CONCAT(cl.name,'"
                  + " / ',s.name) AS class_section FROM students st JOIN sections s ON"
                  + " s.id=st.section_id JOIN classes cl ON cl.id=s.class_id WHERE "
                  + scope()
                  + " ORDER BY st.name",
              user.id());
        });
  }

  public List<Choice> exams() throws Exception {
    return dao.transaction(
        c -> {
          active(c);
          return query(c, "SELECT id,name FROM exams ORDER BY id").stream()
              .map(r -> new Choice(number(r, "id"), r.get("name").toString()))
              .toList();
        });
  }

  public List<Map<String, Object>> attendance(long student) throws Exception {
    return dao.transaction(
        c -> {
          studentAccess(c, student);
          return query(
              c,
              "SELECT attendance_date,present FROM attendance WHERE student_id=? ORDER BY"
                  + " attendance_date DESC",
              student);
        });
  }

  public List<Map<String, Object>> marks(long student, long exam) throws Exception {
    return dao.transaction(
        c -> {
          studentAccess(c, student);
          return query(
              c,
              "SELECT su.name AS subject,m.score,e.maximum_marks,e.pass_marks FROM students st JOIN"
                  + " assignments a ON a.section_id=st.section_id JOIN subjects su ON"
                  + " su.id=a.subject_id CROSS JOIN exams e LEFT JOIN marks m ON m.student_id=st.id"
                  + " AND m.subject_id=su.id AND m.exam_id=e.id WHERE st.id=? AND e.id=? ORDER BY"
                  + " su.name",
              student,
              exam);
        });
  }

  public Map<String, Object> result(long student, long exam) throws Exception {
    return dao.transaction(
        c -> {
          studentAccess(c, student);
          var rows =
              query(
                  c,
                  "SELECT st.id,st.name,COUNT(m.id) AS entered,COALESCE(SUM(m.score),0) AS"
                      + " total,e.maximum_marks,e.pass_marks,COALESCE(MIN(m.score),0) AS lowest"
                      + " FROM students st CROSS JOIN exams e LEFT JOIN marks m ON"
                      + " m.student_id=st.id AND m.exam_id=e.id AND m.subject_id IN (SELECT"
                      + " subject_id FROM assignments WHERE section_id=st.section_id) WHERE st.id=?"
                      + " AND e.id=? GROUP BY st.id,st.name,e.maximum_marks,e.pass_marks",
                  student,
                  exam);
          if (rows.isEmpty()) throw new IllegalArgumentException("Select a valid examination.");
          int expected =
              ((Number)
                      query(
                              c,
                              "SELECT COUNT(*) AS n FROM assignments a JOIN students st ON"
                                  + " st.section_id=a.section_id WHERE st.id=?",
                              student)
                          .get(0)
                          .get("n"))
                  .intValue();
          var row = rows.get(0);
          Results.summarize(row, expected);
          return row;
        });
  }

  public List<Map<String, Object>> accounts() throws Exception {
    admin();
    return dao.query(
        "SELECT p.id,p.username,p.display_name,p.role,p.student_id,p.active,st.student_code FROM"
            + " portal_accounts p LEFT JOIN students st ON st.id=p.student_id ORDER BY"
            + " p.role,p.display_name");
  }

  public List<Map<String, Object>> accountsForStudent(Long student) throws Exception {
    admin();
    List<Map<String, Object>> result = new ArrayList<>();
    for (var account : accounts()) {
      long id = number(account, "id");
      var children =
          dao.query(
              "SELECT st.id,CONCAT(st.student_code,' - ',st.name,' | ',cl.name,' - Section"
                  + " ',se.name) AS label FROM students st JOIN sections se ON se.id=st.section_id"
                  + " JOIN classes cl ON cl.id=se.class_id WHERE st.id=? OR st.id IN (SELECT"
                  + " student_id FROM parent_students WHERE account_id=?) ORDER BY st.name",
              account.get("student_id"),
              id);
      if (student != null && children.stream().noneMatch(ch -> number(ch, "id") == student))
        continue;
      account.put(
          "children_details",
          children.stream()
              .map(ch -> ch.get("label").toString())
              .collect(java.util.stream.Collectors.joining("; ")));
      result.add(account);
    }
    return result;
  }

  public List<Choice> studentChoices() throws Exception {
    admin();
    return dao
        .query(
            "SELECT st.id,CONCAT(st.student_code,' - ',st.name,' | ',cl.name,' - Section ',se.name)"
                + " AS label FROM students st JOIN sections se ON se.id=st.section_id JOIN classes"
                + " cl ON cl.id=se.class_id ORDER BY st.name")
        .stream()
        .map(r -> new Choice(number(r, "id"), r.get("label").toString()))
        .toList();
  }

  public Set<Long> linkedStudents(long account) throws Exception {
    admin();
    Set<Long> ids = new HashSet<>();
    for (var row : dao.query("SELECT student_id FROM parent_students WHERE account_id=?", account))
      ids.add(number(row, "student_id"));
    return ids;
  }

  private static String required(String value, String label) {
    if (value == null || value.isBlank() || value.trim().length() > 150)
      throw new IllegalArgumentException(label + " is required (maximum 150 characters).");
    return value.trim();
  }

  /** Creates or updates an account and all child links atomically. Roles cannot change on edit. */
  public void saveAccount(
      Long id,
      String role,
      String username,
      String name,
      char[] password,
      Long studentId,
      Set<Long> children,
      boolean enabled)
      throws Exception {
    try {
      admin();
      if (!Set.of("STUDENT", "PARENT").contains(role))
        throw new IllegalArgumentException("Choose Student or Parent.");
      String login = required(username, "Username"), display = required(name, "Name");
      if (password == null || ((id == null || password.length > 0) && password.length < 8))
        throw new IllegalArgumentException("A new password must contain at least 8 characters.");
      if (role.equals("STUDENT") && (studentId == null || children == null || !children.isEmpty()))
        throw new IllegalArgumentException("Select exactly one student for a Student account.");
      if (role.equals("PARENT") && (studentId != null || children == null || children.isEmpty()))
        throw new IllegalArgumentException("Select at least one child for a Parent account.");
      final String hash = password.length == 0 ? null : Passwords.hash(password);
      dao.transaction(
          c -> {
            query(c, "SELECT id FROM users WHERE role='ADMIN' ORDER BY id FOR UPDATE");
            if (!query(c, "SELECT id FROM users WHERE username=?", login).isEmpty())
              throw new IllegalArgumentException(
                  "This username is already used by a staff account.");
            if (!query(
                    c,
                    "SELECT id FROM portal_accounts WHERE username=? AND id<>?",
                    login,
                    id == null ? -1 : id)
                .isEmpty()) throw new IllegalArgumentException("This username is already in use.");
            if (id != null
                && query(c, "SELECT id FROM portal_accounts WHERE id=? AND role=?", id, role)
                    .isEmpty())
              throw new IllegalArgumentException(
                  "Account was removed or its role does not match. Refresh the list.");
            Set<Long> targets = role.equals("STUDENT") ? Set.of(studentId) : Set.copyOf(children);
            for (long child : targets)
              if (query(c, "SELECT id FROM students WHERE id=?", child).isEmpty())
                throw new IllegalArgumentException(
                    "A selected student no longer exists. Refresh the list.");
            long account;
            if (id == null) {
              update(
                  c,
                  "INSERT INTO"
                      + " portal_accounts(username,password_hash,display_name,role,student_id,active)"
                      + " VALUES(?,?,?,?,?,?)",
                  login,
                  hash,
                  display,
                  role,
                  studentId,
                  enabled);
              account =
                  number(
                      query(c, "SELECT id FROM portal_accounts WHERE username=?", login).get(0),
                      "id");
            } else {
              account = id;
              update(
                  c,
                  "UPDATE portal_accounts SET username=?,display_name=?,student_id=?,active=? WHERE"
                      + " id=?",
                  login,
                  display,
                  studentId,
                  enabled,
                  id);
              if (hash != null)
                update(c, "UPDATE portal_accounts SET password_hash=? WHERE id=?", hash, id);
            }
            update(c, "DELETE FROM parent_students WHERE account_id=?", account);
            if (role.equals("PARENT"))
              for (long child : targets)
                update(
                    c,
                    "INSERT INTO parent_students(account_id,student_id) VALUES(?,?)",
                    account,
                    child);
            return null;
          });
    } finally {
      if (password != null) Arrays.fill(password, '\0');
    }
  }

  public void deleteAccount(long id) throws Exception {
    admin();
    dao.transaction(
        c -> {
          update(c, "DELETE FROM parent_students WHERE account_id=?", id);
          update(c, "DELETE FROM portal_accounts WHERE id=?", id);
          return null;
        });
  }
}
