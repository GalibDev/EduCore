package school;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import school.dao.SchoolDao;
import school.database.Database;
import school.model.User;
import school.service.*;

/** Runs unchanged on a disposable MySQL database when -Dtest.db.url is supplied. */
public class WorkflowTest {
  private SchoolDao dao;
  private Database database;
  private SchoolService admin, teacher, other;

  @Test
  void bengaliStudentDetailsPersistAndReopen() throws Exception {
    var values = student("BN-01");
    values.put("name", "আরাফাত রহমান");
    values.put("guardian_phone", "০১৭১২৩৪৫৬৭৮");
    admin.save("students", null, values);
    var rows = admin.records("students", "আরাফাত");
    assertEquals(1, rows.size());
    assertEquals("আরাফাত রহমান", rows.get(0).get("name"));
    assertEquals("০১৭১২৩৪৫৬৭৮", rows.get(0).get("guardian_phone"));
  }

  @Test
  void studentAndFamilyLoginsSaveTogetherAndShowClass() throws Exception {
    var values = student("FAMILY-01");
    values.put("student_username", "child_new");
    values.put("student_password", "Child@2026");
    values.put("parent_name", "New Guardian");
    values.put("parent_username", "guardian_new");
    values.put("parent_password", "Guardian@2026");
    admin.save("students", null, values);
    var child = SchoolService.login(dao, "child_new", "Child@2026".toCharArray(), "STUDENT");
    assertTrue(child.portal());
    assertTrue(
        SchoolService.login(dao, "guardian_new", "Guardian@2026".toCharArray(), "PARENT").portal());
    long id = SchoolService.number(admin.records("students", "FAMILY-01").get(0), "id");
    var accounts = admin.portal().accountsForStudent(id);
    assertEquals(2, accounts.size());
    assertTrue(
        accounts.stream().allMatch(a -> a.get("children_details").toString().contains("Section")));
    var parent =
        accounts.stream().filter(a -> a.get("role").equals("PARENT")).findFirst().orElseThrow();
    assertTrue(admin.portal().linkedStudents(SchoolService.number(parent, "id")).contains(id));
    admin
        .portal()
        .saveAccount(
            SchoolService.number(parent, "id"),
            "PARENT",
            "guardian_new",
            "New Guardian",
            "Changed@2026".toCharArray(),
            null,
            Set.of(id),
            true);
    assertTrue(
        SchoolService.login(dao, "guardian_new", "Changed@2026".toCharArray(), "PARENT").portal());
  }

  @Test
  void invalidInlineLoginRollsBackStudentAndClassHasInitialSection() throws Exception {
    var values = student("ROLLBACK-LOGIN");
    values.put("student_username", "admin");
    values.put("student_password", "Child@2026");
    assertThrows(IllegalArgumentException.class, () -> admin.save("students", null, values));
    assertTrue(admin.records("students", "ROLLBACK-LOGIN").isEmpty());
    admin.save("classes", null, Map.of("name", "Class 1", "initial_section", "A"));
    assertTrue(
        admin.choices("sections").stream()
            .anyMatch(c -> c.toString().contains("Class 1 - Section A")));
    assertThrows(
        SecurityException.class,
        () -> teacher.save("classes", null, Map.of("name", "Illegal", "initial_section", "A")));
  }

  @Test
  void standardClassesAreRepeatablePreserveAliasesAndCreateMissingSections() throws Exception {
    admin.save("classes", null, Map.of("name", "7"));
    long alias = SchoolService.number(admin.records("classes", "7").get(0), "id");
    admin.ensureStandardClasses();
    admin.ensureStandardClasses();
    assertEquals(10, admin.records("classes", "").size());
    assertTrue(dao.query("SELECT id FROM classes WHERE name='Class 7'").isEmpty());
    assertEquals(1, dao.query("SELECT id FROM sections WHERE class_id=?", alias).size());
    assertEquals(8, admin.records("students", "").size());
    assertEquals(11, admin.choices("sections").size());
    assertThrows(SecurityException.class, () -> teacher.ensureStandardClasses());
  }

  @BeforeEach
  void setup() throws Exception {
    String url =
        System.getProperty(
            "test.db.url",
            "jdbc:h2:mem:school"
                + UUID.randomUUID()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
    Database db =
        new Database(
            url,
            System.getProperty("test.db.user", "sa"),
            System.getProperty("test.db.password", ""));
    dao = new SchoolDao(db);
    database = db;
    try (var c = db.open();
        var s = c.createStatement()) {
      for (String table :
          List.of(
              "library_loans",
              "library_books",
              "parent_students",
              "portal_accounts",
              "marks",
              "attendance",
              "assignments",
              "students",
              "users",
              "teachers",
              "exams",
              "subjects",
              "sections",
              "classes")) s.execute("DROP TABLE IF EXISTS " + table);
      for (String file : List.of("schema.sql", "sample-data.sql")) {
        String sql = Files.readString(Path.of("database", file)).replaceAll("(?m)^--.*$", "");
        for (String part : sql.split(";")) if (!part.isBlank()) s.execute(part);
      }
    }
    admin =
        new SchoolService(
            dao, SchoolService.login(dao, "admin", "Admin@123".toCharArray(), "ADMIN"));
    teacher =
        new SchoolService(
            dao, SchoolService.login(dao, "teacher", "Teacher@123".toCharArray(), "TEACHER"));
    other =
        new SchoolService(
            dao, SchoolService.login(dao, "nusrat", "Teacher@123".toCharArray(), "TEACHER"));
  }

  private Map<String, String> student(String code) {
    return new HashMap<>(
        Map.of(
            "student_code",
            code,
            "name",
            "Test Student",
            "roll",
            "99",
            "section_id",
            "1",
            "gender",
            "Other",
            "guardian_phone",
            "01700000000",
            "admission_date",
            "2026-01-01"));
  }

  @Test
  void connectionSetupChecksSchemaWithoutWritingSchoolData() throws Exception {
    database.verifySchoolSchema();
    assertEquals(8, admin.records("students", "").size());
    try (var connection = database.open();
        var statement = connection.createStatement()) {
      statement.execute("DROP TABLE marks");
    }
    assertThrows(java.sql.SQLException.class, database::verifySchoolSchema);
    assertEquals(8, admin.records("students", "").size());
  }

  @Test
  void loginAndPasswordSecurity() throws Exception {
    assertThrows(
        IllegalArgumentException.class,
        () -> SchoolService.login(dao, "admin", "wrong".toCharArray(), "ADMIN"));
    assertThrows(
        IllegalArgumentException.class,
        () -> SchoolService.login(dao, "admin", "Admin@123".toCharArray(), "TEACHER"));
    assertThrows(
        IllegalArgumentException.class,
        () -> SchoolService.login(dao, "' OR 1=1 --", "Admin@123".toCharArray(), "ADMIN"));
    char[] password = "secret".toCharArray();
    String hash = Passwords.hash(password);
    assertTrue(Passwords.verify(password, hash));
    assertFalse(Passwords.verify("bad".toCharArray(), hash));
    assertNotEquals(hash, Passwords.hash(password));
  }

  @Test
  void recordsPersistAcrossConnectionsAndSearch() throws Exception {
    var values = student("TEST-01");
    admin.save("students", null, values);
    var reopened = new SchoolService(dao, admin.user());
    var r = reopened.records("students", "TEST-01").get(0);
    long id = SchoolService.number(r, "id");
    assertEquals("Test Student", r.get("name"));
    values.put("name", "Changed Name");
    admin.save("students", id, values);
    assertEquals("Changed Name", reopened.records("students", "TEST-01").get(0).get("name"));
    admin.delete("students", id);
    assertTrue(reopened.records("students", "TEST-01").isEmpty());
  }

  @Test
  void duplicateIdentifiersRollsAndRequiredFields() throws Exception {
    var values = student("S1001");
    assertThrows(Exception.class, () -> admin.save("students", null, values));
    values.put("student_code", "NEW");
    values.put("roll", "01");
    assertThrows(Exception.class, () -> admin.save("students", null, values));
    values.put("name", "");
    assertThrows(IllegalArgumentException.class, () -> admin.save("students", null, values));
    assertEquals(8, admin.records("students", "").size());
  }

  @Test
  void teacherCreationAndPasswordReset() throws Exception {
    Map<String, String> v =
        new HashMap<>(
            Map.of(
                "teacher_code",
                "T999",
                "name",
                "New Teacher",
                "specialty",
                "Science",
                "phone",
                "123",
                "email",
                "new@school.edu",
                "username",
                "newteacher",
                "password",
                "NewPass123"));
    admin.save("teachers", null, v);
    User u = SchoolService.login(dao, "newteacher", "NewPass123".toCharArray(), "TEACHER");
    assertNotNull(u.teacherId());
    v.put("password", "ResetPass123");
    admin.save("teachers", u.teacherId(), v);
    assertThrows(
        IllegalArgumentException.class,
        () -> SchoolService.login(dao, "newteacher", "NewPass123".toCharArray(), "TEACHER"));
    assertNotNull(SchoolService.login(dao, "newteacher", "ResetPass123".toCharArray(), "TEACHER"));
  }

  @Test
  void classesSectionsSubjectsAndAssignments() throws Exception {
    admin.save("classes", null, Map.of("name", "Class 11"));
    long classId = SchoolService.number(admin.records("classes", "Class 11").get(0), "id");
    admin.save("sections", null, Map.of("class_id", "" + classId, "name", "A"));
    long section =
        admin.choices("sections").stream()
            .filter(c -> c.label().equals("Class 11 - Section A"))
            .findFirst()
            .orElseThrow()
            .id();
    admin.save("subjects", null, Map.of("name", "Biology"));
    long subject =
        admin.choices("subjects").stream()
            .filter(c -> c.label().equals("Biology"))
            .findFirst()
            .orElseThrow()
            .id();
    Map<String, String> a =
        Map.of("section_id", "" + section, "subject_id", "" + subject, "teacher_id", "1");
    admin.save("assignments", null, a);
    assertThrows(Exception.class, () -> admin.save("assignments", null, a));
    assertTrue(teacher.choices("sections").stream().anyMatch(c -> c.id() == section));
  }

  private Map<Long, Boolean> attendance() {
    return new LinkedHashMap<>(Map.of(1L, true, 2L, true, 3L, false, 4L, true, 5L, true));
  }

  private Map<Long, Double> scores() {
    return new LinkedHashMap<>(Map.of(1L, 90.0, 2L, 80.0, 3L, 70.0, 4L, 30.0, 5L, 100.0));
  }

  @Test
  void attendanceSaveReopenDuplicatesUpdatesSummary() throws Exception {
    LocalDate day = LocalDate.of(2026, 1, 20);
    teacher.saveAttendance(1, day, attendance(), false);
    assertEquals(5, teacher.roster(1, day).size());
    assertEquals(Boolean.FALSE, teacher.roster(1, day).get(2).get("present"));
    assertThrows(
        IllegalArgumentException.class, () -> teacher.saveAttendance(1, day, attendance(), false));
    var entries = attendance();
    entries.put(3L, true);
    teacher.saveAttendance(1, day, entries, true);
    assertEquals(Boolean.TRUE, teacher.roster(1, day).get(2).get("present"));
    assertEquals(2, SchoolService.number(teacher.attendanceSummary(1).get(0), "recorded_days"));
    assertThrows(
        IllegalArgumentException.class,
        () -> teacher.saveAttendance(1, LocalDate.now().plusDays(1), entries, false));
  }

  @Test
  void marksPersistValidateAndRollback() throws Exception {
    teacher.saveMarks(1, 1, 2, scores());
    assertEquals(90, ((Number) teacher.marks(1, 1, 2).get(0).get("score")).intValue());
    var bad = scores();
    bad.put(5L, 101.0);
    assertThrows(IllegalArgumentException.class, () -> teacher.saveMarks(1, 1, 2, bad));
    assertEquals(100, ((Number) teacher.marks(1, 1, 2).get(4).get("score")).intValue());
    assertThrows(IllegalArgumentException.class, () -> Results.validate(-1, 100));
    assertThrows(IllegalArgumentException.class, () -> Results.validate(Double.NaN, 100));
    var partial = scores();
    partial.remove(5L);
    assertThrows(IllegalArgumentException.class, () -> teacher.saveMarks(1, 1, 2, partial));
  }

  @Test
  void resultCalculationsIncompletePassFailAndGrades() throws Exception {
    teacher.saveMarks(1, 1, 2, scores());
    assertEquals("Incomplete", teacher.results(1, 2).get(0).get("result"));
    other.saveMarks(1, 2, 2, scores());
    var results = admin.results(1, 2);
    assertEquals(180, ((Number) results.get(0).get("total")).intValue());
    assertEquals(200, ((Number) results.get(0).get("maximum")).intValue());
    assertEquals("A+", results.get(0).get("grade"));
    assertEquals("Pass", results.get(0).get("result"));
    assertEquals("Fail", results.get(3).get("result"));
    assertEquals("A", Results.grade(80));
    assertEquals("F", Results.grade(39));
  }

  @Test
  void permissionsEnforcedOutsideUi() throws Exception {
    assertThrows(SecurityException.class, () -> teacher.records("students", ""));
    assertThrows(SecurityException.class, () -> teacher.save("students", null, student("ILLEGAL")));
    assertThrows(SecurityException.class, () -> teacher.delete("students", 1));
    assertThrows(SecurityException.class, () -> teacher.roster(2, LocalDate.now()));
    assertThrows(SecurityException.class, () -> teacher.results(2, 1));
    assertThrows(SecurityException.class, () -> teacher.saveMarks(1, 2, 1, scores()));
    assertThrows(SecurityException.class, () -> admin.saveMarks(1, 1, 1, scores()));
    assertThrows(
        SecurityException.class,
        () -> admin.saveAttendance(1, LocalDate.now(), attendance(), false));
    assertEquals(3, teacher.choices("sections").size());
  }

  @Test
  void transactionalTeacherCreationAndForeignKeys() throws Exception {
    Map<String, String> v =
        Map.of(
            "teacher_code",
            "T999",
            "name",
            "Rollback",
            "specialty",
            "Science",
            "phone",
            "123",
            "email",
            "rollback@school.edu",
            "username",
            "admin",
            "password",
            "NewPass123");
    assertThrows(Exception.class, () -> admin.save("teachers", null, v));
    assertTrue(admin.records("teachers", "T999").isEmpty());
    assertThrows(Exception.class, () -> admin.delete("students", 1));
    assertEquals(8, admin.records("students", "").size());
  }
}
