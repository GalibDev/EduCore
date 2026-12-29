package school.service;

import static school.dao.SchoolDao.*;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import school.dao.SchoolDao;
import school.model.*;

/** All authorization and validation lives here, independent of Swing. */
public final class SchoolService {
  private final SchoolDao dao;
  private final User user;

  public SchoolService(SchoolDao dao, User user) {
    this.dao = dao;
    this.user = user;
  }

  public User user() {
    return user;
  }

  public static User login(SchoolDao dao, String username, char[] password, String role)
      throws Exception {
    try {
      if (Set.of("STUDENT", "PARENT").contains(role))
        return PortalService.login(dao, username, password, role);
      if (!Set.of("ADMIN", "TEACHER").contains(role))
        throw new IllegalArgumentException("Select a valid role.");
      var rows =
          dao.query("SELECT * FROM users WHERE username=? AND role=?", username.trim(), role);
      if (rows.isEmpty()
          || !Passwords.verify(password, rows.get(0).get("password_hash").toString()))
        throw new IllegalArgumentException("Incorrect username, password or role.");
      var r = rows.get(0);
      return new User(
          number(r, "id"),
          r.get("username").toString(),
          r.get("display_name").toString(),
          role,
          r.get("teacher_id") == null ? null : number(r, "teacher_id"));
    } finally {
      Arrays.fill(password, '\0');
    }
  }

  public static long number(Map<String, Object> r, String key) {
    return ((Number) r.get(key)).longValue();
  }

  private void admin() {
    if (user == null || !user.admin())
      throw new SecurityException("Only administrators can manage school records.");
  }

  private void teacher() {
    if (user == null || !user.teacher() || user.teacherId() == null)
      throw new SecurityException("Only an assigned teacher can record attendance or marks.");
  }

  private void access(Connection c, long section, Long subject) throws Exception {
    staff();
    if (user.admin()) return;
    String sql =
        "SELECT id FROM assignments WHERE teacher_id=? AND section_id=?"
            + (subject == null ? "" : " AND subject_id=?");
    Object[] args =
        subject == null
            ? new Object[] {user.teacherId(), section}
            : new Object[] {user.teacherId(), section, subject};
    if (query(c, sql, args).isEmpty())
      throw new SecurityException("You are not assigned to this class or subject.");
  }

  public List<Choice> choices(String type) throws Exception {
    staff();
    String sql =
        switch (type) {
          case "sections" ->
              "SELECT s.id, CONCAT(c.name, ' - Section ',s.name) AS label FROM sections s JOIN"
                  + " classes c ON c.id=s.class_id"
                  + (user.admin()
                      ? ""
                      : " WHERE s.id IN (SELECT section_id FROM assignments WHERE teacher_id=?)")
                  + " ORDER BY c.name,s.name";
          case "classes" -> "SELECT id,name AS label FROM classes ORDER BY name";
          case "subjects" -> "SELECT id,name AS label FROM subjects ORDER BY name";
          case "teachers" ->
              "SELECT id,CONCAT(teacher_code,' - ',name) AS label FROM teachers ORDER BY name";
          case "exams" -> "SELECT id,name AS label FROM exams ORDER BY id";
          default -> throw new IllegalArgumentException("Unknown list.");
        };
    if (!user.admin()
        && !type.equals("sections")
        && !type.equals("exams")
        && !type.equals("subjects")) admin();
    var rows =
        type.equals("sections") && !user.admin()
            ? dao.query(sql, user.teacherId())
            : dao.query(sql);
    return rows.stream().map(r -> new Choice(number(r, "id"), r.get("label").toString())).toList();
  }

  public List<Choice> subjects(long section) throws Exception {
    staff();
    if (user.admin()) return choices("subjects");
    return dao
        .query(
            "SELECT su.id,su.name AS label FROM subjects su JOIN assignments a ON"
                + " a.subject_id=su.id WHERE a.section_id=? AND a.teacher_id=? ORDER BY su.name",
            section,
            user.teacherId())
        .stream()
        .map(r -> new Choice(number(r, "id"), r.get("label").toString()))
        .toList();
  }

  public List<Map<String, Object>> records(String type, String search) throws Exception {
    admin();
    String like = "%" + search.trim() + "%";
    return switch (type) {
      case "students" ->
          dao.query(
              "SELECT st.id,st.student_code,st.name,st.roll,s.id AS section_id,CONCAT(c.name,' /"
                  + " ',s.name) AS class_section,st.gender,st.guardian_phone,st.admission_date FROM"
                  + " students st JOIN sections s ON s.id=st.section_id JOIN classes c ON"
                  + " c.id=s.class_id WHERE st.student_code LIKE ? OR st.name LIKE ? OR st.roll"
                  + " LIKE ? ORDER BY st.id DESC",
              like,
              like,
              like);
      case "teachers" ->
          dao.query(
              "SELECT id,teacher_code,name,specialty,phone,email FROM teachers WHERE teacher_code"
                  + " LIKE ? OR name LIKE ? ORDER BY id",
              like,
              like);
      case "classes" ->
          dao.query("SELECT id,name FROM classes WHERE name LIKE ? ORDER BY name", like);
      case "sections" ->
          dao.query(
              "SELECT s.id,s.class_id,c.name AS class_name,s.name FROM sections s JOIN classes c ON"
                  + " c.id=s.class_id WHERE c.name LIKE ? OR s.name LIKE ? ORDER BY c.name,s.name",
              like,
              like);
      case "subjects" ->
          dao.query("SELECT id,name FROM subjects WHERE name LIKE ? ORDER BY name", like);
      case "assignments" ->
          dao.query(
              "SELECT a.id,a.section_id,a.subject_id,a.teacher_id,CONCAT(c.name,' / ',s.name) AS"
                  + " class_section,su.name AS subject,t.name AS teacher FROM assignments a JOIN"
                  + " sections s ON s.id=a.section_id JOIN classes c ON c.id=s.class_id JOIN"
                  + " subjects su ON su.id=a.subject_id JOIN teachers t ON t.id=a.teacher_id ORDER"
                  + " BY c.name,s.name,su.name");
      default -> throw new IllegalArgumentException("Unknown record type.");
    };
  }

  private static String required(Map<String, String> values, String key) {
    String v = values.getOrDefault(key, "").trim();
    if (v.isEmpty()) throw new IllegalArgumentException(key.replace('_', ' ') + " is required.");
    if (v.length() > 150)
      throw new IllegalArgumentException(key + " is too long (maximum 150 characters).");
    return v;
  }

  /** Administrator's standard class list; repeatable and preserves all existing records. */
  public void ensureStandardClasses() throws Exception {
    admin();
    dao.transaction(
        c -> {
          query(c, "SELECT id FROM users WHERE role='ADMIN' ORDER BY id FOR UPDATE");
          var existing = query(c, "SELECT id,name FROM classes ORDER BY id");
          for (int grade = 1; grade <= 10; grade++) {
            String canonical = "Class " + grade;
            List<Long> matches = new ArrayList<>();
            for (var row : existing) {
              String normalized =
                  school.ui.I18n.asciiDigits(row.get("name").toString())
                      .trim()
                      .replaceAll("\\s+", "");
              if (normalized.equalsIgnoreCase("Class" + grade)
                  || normalized.equals(String.valueOf(grade))) matches.add(number(row, "id"));
            }
            if (matches.isEmpty()) {
              update(c, "INSERT INTO classes(name) VALUES(?)", canonical);
              matches.add(
                  number(query(c, "SELECT id FROM classes WHERE name=?", canonical).get(0), "id"));
            }
            for (long classId : matches) {
              if (query(c, "SELECT id FROM sections WHERE class_id=?", classId).isEmpty())
                update(c, "INSERT INTO sections(class_id,name) VALUES(?,?)", classId, "A");
            }
          }
          return null;
        });
  }

  public void save(String type, Long id, Map<String, String> v) throws Exception {
    admin();
    dao.transaction(
        c -> {
          switch (type) {
            case "students" -> {
              String code = required(v, "student_code"),
                  name = required(v, "name"),
                  roll = required(v, "roll"),
                  phone = required(v, "guardian_phone"),
                  gender = required(v, "gender");
              long section = Long.parseLong(required(v, "section_id"));
              LocalDate date = LocalDate.parse(required(v, "admission_date"));
              if (!List.of("Male", "Female", "Other").contains(gender))
                throw new IllegalArgumentException("Choose a valid gender.");
              if (id == null)
                update(
                    c,
                    "INSERT INTO"
                        + " students(student_code,name,roll,section_id,gender,guardian_phone,admission_date)"
                        + " VALUES(?,?,?,?,?,?,?)",
                    code,
                    name,
                    roll,
                    section,
                    gender,
                    phone,
                    date);
              else
                update(
                    c,
                    "UPDATE students SET"
                        + " student_code=?,name=?,roll=?,section_id=?,gender=?,guardian_phone=?,admission_date=?"
                        + " WHERE id=?",
                    code,
                    name,
                    roll,
                    section,
                    gender,
                    phone,
                    date,
                    id);
              long studentId =
                  number(
                      query(c, "SELECT id FROM students WHERE student_code=?", code).get(0), "id");
              saveInlineLogin(c, v, "student", studentId, name);
              saveInlineLogin(c, v, "parent", studentId, name);
            }
            case "teachers" -> {
              String code = required(v, "teacher_code"),
                  name = required(v, "name"),
                  specialty = required(v, "specialty"),
                  phone = required(v, "phone"),
                  email = required(v, "email");
              if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))
                throw new IllegalArgumentException("Enter a valid email address.");
              if (id == null) {
                String username = required(v, "username"), password = required(v, "password");
                query(c, "SELECT id FROM users WHERE role='ADMIN' ORDER BY id FOR UPDATE");
                if (!query(c, "SELECT id FROM portal_accounts WHERE username=?", username)
                    .isEmpty())
                  throw new IllegalArgumentException(
                      "This username is already used by a Student or Parent account.");
                if (password.length() < 8)
                  throw new IllegalArgumentException(
                      "Password must contain at least 8 characters.");
                update(
                    c,
                    "INSERT INTO teachers(teacher_code,name,specialty,phone,email)"
                        + " VALUES(?,?,?,?,?)",
                    code,
                    name,
                    specialty,
                    phone,
                    email);
                long teacherId =
                    number(
                        query(c, "SELECT id FROM teachers WHERE teacher_code=?", code).get(0),
                        "id");
                update(
                    c,
                    "INSERT INTO users(username,password_hash,display_name,role,teacher_id)"
                        + " VALUES(?,?,?,'TEACHER',?)",
                    username,
                    Passwords.hash(password.toCharArray()),
                    name,
                    teacherId);
              } else {
                update(
                    c,
                    "UPDATE teachers SET teacher_code=?,name=?,specialty=?,phone=?,email=? WHERE"
                        + " id=?",
                    code,
                    name,
                    specialty,
                    phone,
                    email,
                    id);
                update(c, "UPDATE users SET display_name=? WHERE teacher_id=?", name, id);
                String password = v.getOrDefault("password", "");
                if (!password.isBlank()) {
                  if (password.length() < 8)
                    throw new IllegalArgumentException(
                        "Password must contain at least 8 characters.");
                  update(
                      c,
                      "UPDATE users SET password_hash=? WHERE teacher_id=?",
                      Passwords.hash(password.toCharArray()),
                      id);
                }
              }
            }
            case "classes", "subjects" -> {
              String name = required(v, "name");
              if (id == null) update(c, "INSERT INTO " + type + "(name) VALUES(?)", name);
              else update(c, "UPDATE " + type + " SET name=? WHERE id=?", name, id);
              if (type.equals("classes") && id == null) {
                String sectionName = v.getOrDefault("initial_section", "").trim();
                if (!sectionName.isEmpty()) {
                  long classId =
                      number(query(c, "SELECT id FROM classes WHERE name=?", name).get(0), "id");
                  update(
                      c, "INSERT INTO sections(class_id,name) VALUES(?,?)", classId, sectionName);
                }
              }
            }
            case "sections" -> {
              long classId = Long.parseLong(required(v, "class_id"));
              String name = required(v, "name");
              if (id == null)
                update(c, "INSERT INTO sections(class_id,name) VALUES(?,?)", classId, name);
              else update(c, "UPDATE sections SET class_id=?,name=? WHERE id=?", classId, name, id);
            }
            case "assignments" -> {
              long section = Long.parseLong(required(v, "section_id")),
                  subject = Long.parseLong(required(v, "subject_id")),
                  teacherId = Long.parseLong(required(v, "teacher_id"));
              if (id == null)
                update(
                    c,
                    "INSERT INTO assignments(section_id,subject_id,teacher_id) VALUES(?,?,?)",
                    section,
                    subject,
                    teacherId);
              else
                update(
                    c,
                    "UPDATE assignments SET section_id=?,subject_id=?,teacher_id=? WHERE id=?",
                    section,
                    subject,
                    teacherId,
                    id);
            }
            default -> throw new IllegalArgumentException("Unknown record type.");
          }
          return null;
        });
  }

  /**
   * Optional account creation is part of the student transaction: failures roll back everything.
   */
  private void saveInlineLogin(
      java.sql.Connection c,
      Map<String, String> values,
      String kind,
      long studentId,
      String studentName)
      throws Exception {
    String username = values.getOrDefault(kind + "_username", "").trim();
    String password = values.getOrDefault(kind + "_password", "");
    String display = values.getOrDefault("parent_name", "").trim();
    if (username.isEmpty() && password.isEmpty() && (!kind.equals("parent") || display.isEmpty()))
      return;
    if (username.isEmpty() || username.length() > 150 || password.length() < 8)
      throw new IllegalArgumentException(
          kind
              + " login needs a username (maximum 150 characters) and password of at least 8"
              + " characters.");
    if (kind.equals("parent") && (display.isEmpty() || display.length() > 150))
      throw new IllegalArgumentException("Enter the parent's name (maximum 150 characters).");
    query(c, "SELECT id FROM users WHERE role='ADMIN' ORDER BY id FOR UPDATE");
    if (!query(c, "SELECT id FROM users WHERE username=?", username).isEmpty()
        || !query(c, "SELECT id FROM portal_accounts WHERE username=?", username).isEmpty())
      throw new IllegalArgumentException(
          "This username is already in use. Use Login / Parent Accounts to edit an existing"
              + " account.");
    if (kind.equals("student")
        && !query(c, "SELECT id FROM portal_accounts WHERE student_id=?", studentId).isEmpty())
      throw new IllegalArgumentException(
          "This student already has a login. Use Login / Parent Accounts to reset its password.");
    char[] secret = password.toCharArray();
    String hash;
    try {
      hash = Passwords.hash(secret);
    } finally {
      Arrays.fill(secret, '\0');
    }
    update(
        c,
        "INSERT INTO portal_accounts(username,password_hash,display_name,role,student_id,active)"
            + " VALUES(?,?,?,?,?,?)",
        username,
        hash,
        kind.equals("student") ? studentName : display,
        kind.equals("student") ? "STUDENT" : "PARENT",
        kind.equals("student") ? studentId : null,
        true);
    if (kind.equals("parent")) {
      long account =
          number(
              query(c, "SELECT id FROM portal_accounts WHERE username=?", username).get(0), "id");
      update(
          c, "INSERT INTO parent_students(account_id,student_id) VALUES(?,?)", account, studentId);
    }
  }

  public void delete(String type, long id) throws Exception {
    admin();
    if (!Set.of("students", "teachers", "classes", "sections", "subjects", "assignments")
        .contains(type)) throw new IllegalArgumentException("Unknown record type.");
    dao.transaction(
        c -> {
          if (type.equals("teachers")) update(c, "DELETE FROM users WHERE teacher_id=?", id);
          update(c, "DELETE FROM " + type + " WHERE id=?", id);
          return null;
        });
  }

  public List<Map<String, Object>> roster(long section, LocalDate date) throws Exception {
    return dao.transaction(
        c -> {
          access(c, section, null);
          return query(
              c,
              "SELECT st.id,st.roll,st.name,a.present FROM students st LEFT JOIN attendance a ON"
                  + " a.student_id=st.id AND a.attendance_date=? WHERE st.section_id=? ORDER BY"
                  + " st.roll",
              date,
              section);
        });
  }

  public void saveAttendance(
      long section, LocalDate date, Map<Long, Boolean> entries, boolean replace) throws Exception {
    teacher();
    if (date.isAfter(LocalDate.now()))
      throw new IllegalArgumentException("Attendance date cannot be in the future.");
    dao.transaction(
        c -> {
          access(c, section, null);
          validateRoster(c, section, entries.keySet());
          for (var e : entries.entrySet()) {
            if (e.getValue() == null)
              throw new IllegalArgumentException("Choose attendance for every student.");
            var existing =
                query(
                    c,
                    "SELECT id FROM attendance WHERE student_id=? AND attendance_date=?",
                    e.getKey(),
                    date);
            if (!existing.isEmpty()) {
              if (!replace)
                throw new IllegalArgumentException(
                    "Attendance already exists for this date. Reload and choose Update saved"
                        + " attendance.");
              update(
                  c,
                  "UPDATE attendance SET present=?,recorded_by=? WHERE student_id=? AND"
                      + " attendance_date=?",
                  e.getValue(),
                  user.id(),
                  e.getKey(),
                  date);
            } else
              update(
                  c,
                  "INSERT INTO attendance(student_id,attendance_date,present,recorded_by)"
                      + " VALUES(?,?,?,?)",
                  e.getKey(),
                  date,
                  e.getValue(),
                  user.id());
          }
          return null;
        });
  }

  private void validateRoster(Connection c, long section, Set<Long> ids) throws Exception {
    Set<Long> expected = new HashSet<>();
    for (var r : query(c, "SELECT id FROM students WHERE section_id=?", section))
      expected.add(number(r, "id"));
    if (expected.isEmpty() || !expected.equals(ids))
      throw new IllegalArgumentException(
          "The class roster changed or is empty. Reload before saving.");
  }

  public List<Map<String, Object>> attendanceSummary(long section) throws Exception {
    return dao.transaction(
        c -> {
          access(c, section, null);
          return query(
              c,
              "SELECT st.id,st.roll,st.name,COUNT(a.id) AS recorded_days,COALESCE(SUM(CASE WHEN"
                  + " a.present=TRUE THEN 1 ELSE 0 END),0) AS present_days FROM students st LEFT"
                  + " JOIN attendance a ON a.student_id=st.id WHERE st.section_id=? GROUP BY"
                  + " st.id,st.roll,st.name ORDER BY st.roll",
              section);
        });
  }

  public List<Map<String, Object>> marks(long section, long subject, long exam) throws Exception {
    return dao.transaction(
        c -> {
          access(c, section, subject);
          return query(
              c,
              "SELECT st.id,st.roll,st.name,m.score,e.maximum_marks,e.pass_marks FROM students st"
                  + " CROSS JOIN exams e LEFT JOIN marks m ON m.student_id=st.id AND m.subject_id=?"
                  + " AND m.exam_id=e.id WHERE st.section_id=? AND e.id=? ORDER BY st.roll",
              subject,
              section,
              exam);
        });
  }

  public void saveMarks(long section, long subject, long exam, Map<Long, Double> entries)
      throws Exception {
    teacher();
    dao.transaction(
        c -> {
          access(c, section, subject);
          validateRoster(c, section, entries.keySet());
          var exams = query(c, "SELECT maximum_marks FROM exams WHERE id=?", exam);
          if (exams.isEmpty()) throw new IllegalArgumentException("Select an examination.");
          double max = ((Number) exams.get(0).get("maximum_marks")).doubleValue();
          for (var e : entries.entrySet()) {
            if (e.getValue() == null)
              throw new IllegalArgumentException("Enter marks for every student.");
            Results.validate(e.getValue(), max);
            if (query(
                    c,
                    "SELECT id FROM marks WHERE student_id=? AND subject_id=? AND exam_id=?",
                    e.getKey(),
                    subject,
                    exam)
                .isEmpty())
              update(
                  c,
                  "INSERT INTO marks(student_id,subject_id,exam_id,score,recorded_by)"
                      + " VALUES(?,?,?,?,?)",
                  e.getKey(),
                  subject,
                  exam,
                  e.getValue(),
                  user.id());
            else
              update(
                  c,
                  "UPDATE marks SET score=?,recorded_by=? WHERE student_id=? AND subject_id=? AND"
                      + " exam_id=?",
                  e.getValue(),
                  user.id(),
                  e.getKey(),
                  subject,
                  exam);
          }
          return null;
        });
  }

  public List<Map<String, Object>> results(long section, long exam) throws Exception {
    return dao.transaction(
        c -> {
          access(c, section, null);
          var subjects = query(c, "SELECT subject_id FROM assignments WHERE section_id=?", section);
          int expected = subjects.size();
          var rows =
              query(
                  c,
                  "SELECT st.id,st.roll,st.name,COUNT(m.id) AS entered,COALESCE(SUM(m.score),0) AS"
                      + " total,e.maximum_marks,e.pass_marks,COALESCE(MIN(m.score),0) AS lowest"
                      + " FROM students st CROSS JOIN exams e LEFT JOIN marks m ON"
                      + " m.student_id=st.id AND m.exam_id=e.id AND m.subject_id IN (SELECT"
                      + " subject_id FROM assignments WHERE section_id=?) WHERE st.section_id=? AND"
                      + " e.id=? GROUP BY st.id,st.roll,st.name,e.maximum_marks,e.pass_marks ORDER"
                      + " BY st.roll",
                  section,
                  section,
                  exam);
          for (var r : rows) Results.summarize(r, expected);
          return rows;
        });
  }

  public List<Map<String, Object>> assignedClasses() throws Exception {
    staff();
    if (user.admin()) return records("assignments", "");
    return dao.query(
        "SELECT a.id,CONCAT(c.name,' / ',s.name) AS class_section,su.name AS subject FROM"
            + " assignments a JOIN sections s ON s.id=a.section_id JOIN classes c ON"
            + " c.id=s.class_id JOIN subjects su ON su.id=a.subject_id WHERE a.teacher_id=? ORDER"
            + " BY c.name,s.name,su.name",
        user.teacherId());
  }

  public long[] counts() throws Exception {
    staff();
    if (!user.admin()) return new long[] {choices("sections").size(), assignedClasses().size(), 0};
    return new long[] {
      number(dao.query("SELECT COUNT(*) AS n FROM students").get(0), "n"),
      number(dao.query("SELECT COUNT(*) AS n FROM teachers").get(0), "n"),
      number(dao.query("SELECT COUNT(*) AS n FROM classes").get(0), "n")
    };
  }

  private void staff() {
    if (user == null || (!user.admin() && !user.teacher()))
      throw new SecurityException(
          "Only administrators and teachers can access class-wide school records.");
  }

  public PortalService portal() {
    return new PortalService(dao, user);
  }

  public LibraryService library() {
    return new LibraryService(dao, user);
  }
}
