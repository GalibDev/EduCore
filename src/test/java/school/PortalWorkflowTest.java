package school;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import school.dao.SchoolDao;
import school.database.Database;
import school.service.*;

class PortalWorkflowTest {
  private SchoolDao dao;
  private SchoolService staff, student, parent;
  private PortalService management;

  @BeforeEach
  void setup() throws Exception {
    String url =
        System.getProperty(
            "test.db.url",
            "jdbc:h2:mem:portal"
                + UUID.randomUUID()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
    Database database =
        new Database(
            url,
            System.getProperty("test.db.user", "sa"),
            System.getProperty("test.db.password", ""));
    dao = new SchoolDao(database);
    try (var c = database.open();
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
    staff = login("admin", "Admin@123", "ADMIN");
    student = login("student", "Student@123", "STUDENT");
    parent = login("parent", "Parent@123", "PARENT");
    management = staff.portal();
  }

  private SchoolService login(String username, String password, String role) throws Exception {
    return new SchoolService(dao, SchoolService.login(dao, username, password.toCharArray(), role));
  }

  private long account(String username) throws Exception {
    return SchoolService.number(
        management.accounts().stream()
            .filter(r -> username.equals(r.get("username")))
            .findFirst()
            .orElseThrow(),
        "id");
  }

  @Test
  void demoLoginsRequireCorrectRoleAndClearPassword() throws Exception {
    assertEquals("STUDENT", student.user().role());
    assertEquals("PARENT", parent.user().role());
    char[] password = "Student@123".toCharArray();
    assertThrows(
        IllegalArgumentException.class,
        () -> SchoolService.login(dao, "student", password, "PARENT"));
    assertEquals('\0', password[0]);
    assertThrows(IllegalArgumentException.class, () -> login("student", "wrong", "STUDENT"));
    assertThrows(
        IllegalArgumentException.class, () -> login("' OR 1=1 --", "Student@123", "STUDENT"));
  }

  @Test
  void studentSeesOnlyOwnProfileAttendanceAndResults() throws Exception {
    var portal = student.portal();
    assertEquals(1, portal.students().size());
    assertEquals(1, SchoolService.number(portal.students().get(0), "id"));
    assertEquals(1, portal.attendance(1).size());
    assertEquals(2, portal.marks(1, 1).size());
    assertEquals("Pass", portal.result(1, 1).get("result"));
    assertEquals(174, ((Number) portal.result(1, 1).get("total")).intValue());
    assertEquals("A", portal.result(1, 1).get("grade"));
    assertThrows(SecurityException.class, () -> portal.attendance(2));
    assertThrows(SecurityException.class, () -> portal.marks(2, 1));
    assertThrows(SecurityException.class, () -> portal.result(2, 1));
    assertEquals("Incomplete", portal.result(1, 2).get("result"));
    assertThrows(IllegalArgumentException.class, () -> portal.result(1, 999));
  }

  @Test
  void parentSeesMultipleLinkedChildrenButNotUnrelatedStudents() throws Exception {
    assertEquals(
        Set.of(1L, 6L),
        parent.portal().students().stream()
            .map(r -> SchoolService.number(r, "id"))
            .collect(java.util.stream.Collectors.toSet()));
    assertEquals(1, parent.portal().attendance(1).size());
    assertTrue(parent.portal().attendance(6).isEmpty());
    assertEquals("Incomplete", parent.portal().result(6, 1).get("result"));
    assertThrows(SecurityException.class, () -> parent.portal().attendance(2));
    assertThrows(SecurityException.class, () -> parent.portal().result(2, 1));
  }

  @Test
  void portalUsersCannotReachStaffReadsOrWrites() throws Exception {
    for (var service : List.of(student, parent)) {
      assertThrows(SecurityException.class, () -> service.records("students", ""));
      assertThrows(SecurityException.class, () -> service.choices("subjects"));
      assertThrows(SecurityException.class, () -> service.subjects(1));
      assertThrows(SecurityException.class, service::counts);
      assertThrows(SecurityException.class, service::assignedClasses);
      assertThrows(SecurityException.class, () -> service.roster(1, LocalDate.now()));
      assertThrows(SecurityException.class, () -> service.attendanceSummary(1));
      assertThrows(SecurityException.class, () -> service.marks(1, 1, 1));
      assertThrows(SecurityException.class, () -> service.results(1, 1));
      assertThrows(
          SecurityException.class,
          () -> service.saveAttendance(1, LocalDate.now(), Map.of(1L, true), false));
      assertThrows(SecurityException.class, () -> service.saveMarks(1, 1, 1, Map.of(1L, 10.0)));
      assertThrows(SecurityException.class, () -> service.delete("students", 1));
      assertThrows(
          SecurityException.class, () -> service.save("classes", null, Map.of("name", "ILLEGAL")));
      assertThrows(SecurityException.class, service.portal()::accounts);
      assertThrows(SecurityException.class, () -> service.portal().linkedStudents(2));
      assertThrows(SecurityException.class, () -> service.portal().deleteAccount(2));
      assertThrows(
          SecurityException.class,
          () ->
              service
                  .portal()
                  .saveAccount(
                      null,
                      "PARENT",
                      "illegal",
                      "Illegal",
                      "Password123".toCharArray(),
                      null,
                      Set.of(1L),
                      true));
    }
    assertThrows(SecurityException.class, staff.portal()::students);
    assertThrows(
        SecurityException.class,
        () -> login("teacher", "Teacher@123", "TEACHER").portal().accounts());
  }

  @Test
  void adminCreatesEditsAndResetsStudentLoginAndDuplicateStudentIsRejected() throws Exception {
    management.saveAccount(
        null,
        "STUDENT",
        "student2",
        "Second Student",
        "Second@123".toCharArray(),
        2L,
        Set.of(),
        true);
    long id = account("student2");
    assertEquals(
        2,
        SchoolService.number(
            login("student2", "Second@123", "STUDENT").portal().students().get(0), "id"));
    assertThrows(
        Exception.class,
        () ->
            management.saveAccount(
                null,
                "STUDENT",
                "duplicate",
                "Duplicate",
                "Password123".toCharArray(),
                2L,
                Set.of(),
                true));
    management.saveAccount(
        id, "STUDENT", "student2", "Renamed Student", new char[0], 2L, Set.of(), true);
    assertEquals("Renamed Student", login("student2", "Second@123", "STUDENT").user().name());
    management.saveAccount(
        id,
        "STUDENT",
        "student2",
        "Renamed Student",
        "Reset@123".toCharArray(),
        2L,
        Set.of(),
        true);
    assertThrows(IllegalArgumentException.class, () -> login("student2", "Second@123", "STUDENT"));
    assertNotNull(login("student2", "Reset@123", "STUDENT"));
  }

  @Test
  void parentLinkReplacementAndDisableRevokeExistingSessionAccess() throws Exception {
    long id = account("parent");
    management.saveAccount(
        id, "PARENT", "parent", "Demo Parent", new char[0], null, Set.of(2L, 3L), true);
    assertThrows(SecurityException.class, () -> parent.portal().attendance(1));
    assertEquals(2, parent.portal().students().size());
    assertNotNull(parent.portal().result(2, 1));
    management.saveAccount(
        id, "PARENT", "parent", "Demo Parent", new char[0], null, Set.of(2L), false);
    assertThrows(SecurityException.class, parent.portal()::students);
    assertThrows(SecurityException.class, () -> parent.portal().result(2, 1));
    assertThrows(IllegalArgumentException.class, () -> login("parent", "Parent@123", "PARENT"));
    management.saveAccount(
        id, "PARENT", "parent", "Demo Parent", new char[0], null, Set.of(2L), true);
    assertEquals(1, login("parent", "Parent@123", "PARENT").portal().students().size());
  }

  @Test
  void invalidAccountChangesRollBackAndUsernamesStayUniqueAcrossRoles() throws Exception {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            management.saveAccount(
                null,
                "PARENT",
                "empty",
                "Empty",
                "Password123".toCharArray(),
                null,
                Set.of(),
                true));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            management.saveAccount(
                null,
                "PARENT",
                "admin",
                "Duplicate",
                "Password123".toCharArray(),
                null,
                Set.of(1L),
                true));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            management.saveAccount(
                null, "STUDENT", "short", "Short", "123".toCharArray(), 2L, Set.of(), true));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            management.saveAccount(
                null,
                "PARENT",
                "orphan",
                "Orphan",
                "Password123".toCharArray(),
                null,
                Set.of(999L),
                true));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            management.saveAccount(
                account("parent"),
                "PARENT",
                "parent",
                "Changed",
                new char[0],
                null,
                Set.of(1L, 999L),
                true));
    assertEquals(Set.of(1L, 6L), management.linkedStudents(account("parent")));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            staff.save(
                "teachers",
                null,
                Map.of(
                    "teacher_code",
                    "T999",
                    "name",
                    "Collision",
                    "specialty",
                    "Science",
                    "phone",
                    "123",
                    "email",
                    "collision@example.com",
                    "username",
                    "student",
                    "password",
                    "Password123")));
    assertTrue(staff.records("teachers", "T999").isEmpty());
  }

  @Test
  void deletingAccountRevokesSessionWithoutDeletingStudentRecords() throws Exception {
    management.deleteAccount(account("parent"));
    assertThrows(SecurityException.class, parent.portal()::students);
    assertEquals(8, staff.records("students", "").size());
    management.deleteAccount(account("student"));
    assertThrows(SecurityException.class, () -> student.portal().attendance(1));
    assertEquals(8, staff.records("students", "").size());
  }

  @Test
  void portalResultsMatchStaffCalculationIncludingFailedAndIncomplete() throws Exception {
    for (long child : List.of(1L, 6L))
      for (long exam : List.of(1L, 2L)) {
        long section = child == 1 ? 1 : 3;
        var expected =
            staff.results(section, exam).stream()
                .filter(r -> SchoolService.number(r, "id") == child)
                .findFirst()
                .orElseThrow();
        var actual = parent.portal().result(child, exam);
        for (String key : List.of("result", "grade", "total", "maximum", "percentage"))
          assertEquals(expected.get(key), actual.get(key), key);
      }
    management.saveAccount(
        account("parent"), "PARENT", "parent", "Parent", new char[0], null, Set.of(4L), true);
    assertEquals("Fail", parent.portal().result(4, 1).get("result"));
  }

  @Test
  void upgradeScriptIsRepeatableAndPreservesExistingRecords() throws Exception {
    dao.transaction(
        c -> {
          try (var statement = c.createStatement()) {
            statement.execute("DROP TABLE parent_students");
            statement.execute("DROP TABLE portal_accounts");
          }
          return null;
        });
    assertThrows(IllegalArgumentException.class, () -> login("student", "Student@123", "STUDENT"));
    String script =
        Files.readString(Path.of("database/upgrade-1.2.0.sql")).replaceAll("(?m)^--.*$", "");
    for (int run = 0; run < 2; run++)
      dao.transaction(
          c -> {
            try (var statement = c.createStatement()) {
              for (String sql : script.split(";")) if (!sql.isBlank()) statement.execute(sql);
            }
            return null;
          });
    assertEquals(8, staff.records("students", "").size());
    assertEquals(5, staff.roster(1, LocalDate.of(2026, 11, 29)).size());
    assertEquals("Pass", staff.results(1, 1).get(0).get("result"));
    assertTrue(management.accounts().isEmpty());
    management.saveAccount(
        null, "STUDENT", "migrated", "Migrated", "Migrated123".toCharArray(), 1L, Set.of(), true);
    assertEquals(1, login("migrated", "Migrated123", "STUDENT").portal().students().size());
  }
}
