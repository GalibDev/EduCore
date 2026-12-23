package school;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.*;
import school.dao.SchoolDao;
import school.database.Database;
import school.service.*;

class LibraryWorkflowTest {
  private SchoolDao dao;
  private SchoolService admin, teacher, student, parent;
  private LibraryService library;

  @BeforeEach
  void setup() throws Exception {
    var database =
        new Database(
            System.getProperty(
                "test.db.url",
                "jdbc:h2:mem:library"
                    + UUID.randomUUID()
                    + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"),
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
    admin = login("admin", "Admin@123", "ADMIN");
    teacher = login("teacher", "Teacher@123", "TEACHER");
    student = login("student", "Student@123", "STUDENT");
    parent = login("parent", "Parent@123", "PARENT");
    library = admin.library();
  }

  private SchoolService login(String username, String password, String role) throws Exception {
    return new SchoolService(dao, SchoolService.login(dao, username, password.toCharArray(), role));
  }

  private long book(String code) throws Exception {
    return SchoolService.number(
        library.books(code).stream()
            .filter(r -> code.equals(r.get("book_code")))
            .findFirst()
            .orElseThrow(),
        "id");
  }

  private long loan(long studentId) throws Exception {
    return SchoolService.number(
        library.loans("", false).stream()
            .filter(r -> SchoolService.number(r, "student_id") == studentId)
            .findFirst()
            .orElseThrow(),
        "id");
  }

  @Test
  void catalogueSavesSearchesReopensAndValidates() throws Exception {
    library.saveBook(null, "BN001", "বাংলা গল্প", "রবীন্দ্রনাথ", "ISBN-TEST", 2);
    long id = book("BN001");
    assertEquals(1, library.books("বাংলা গল্প").size());
    library.saveBook(id, "BN001", "বাংলা গল্প সংকলন", "রবীন্দ্রনাথ", "ISBN-EDIT", 3);
    var reopened = login("admin", "Admin@123", "ADMIN").library().books("BN001").get(0);
    assertEquals("বাংলা গল্প সংকলন", reopened.get("title"));
    assertEquals(3, SchoolService.number(reopened, "available"));
    assertThrows(
        Exception.class, () -> library.saveBook(null, "BN001", "Duplicate", "Author", "", 1));
    assertThrows(
        IllegalArgumentException.class, () -> library.saveBook(null, "", "Title", "Author", "", 1));
    assertThrows(
        IllegalArgumentException.class,
        () -> library.saveBook(null, "NEW", "Title", "Author", "", -1));
    assertThrows(
        IllegalArgumentException.class,
        () -> library.saveBook(null, "NEW", "Title", "Author", "", 100001));
    assertTrue(library.books("' OR 1=1 --").isEmpty());
    library.deleteBook(id);
    assertTrue(library.books("BN001").isEmpty());
  }

  @Test
  void issueReturnAndAvailabilityPersist() throws Exception {
    long book = book("B001");
    library.issue(book, 1, LocalDate.now().plusDays(7));
    assertEquals(4, SchoolService.number(library.books("B001").get(0), "available"));
    assertEquals("On loan", library.loans("S1001", false).get(0).get("status"));
    assertEquals(1, login("student", "Student@123", "STUDENT").library().studentLoans(1).size());
    library.returnBook(loan(1));
    assertEquals(5, SchoolService.number(library.books("B001").get(0), "available"));
    assertEquals("Returned", parent.library().studentLoans(1).get(0).get("status"));
    assertThrows(IllegalArgumentException.class, () -> library.returnBook(loan(1)));
    library.issue(book, 1, LocalDate.now());
    assertEquals(2, library.loans("S1001", false).size());
  }

  @Test
  void duplicateStockLimitsAndInvalidBorrowersCannotChangeInventory() throws Exception {
    library.saveBook(null, "ONE", "Single Copy", "Author", "", 1);
    long id = book("ONE");
    library.issue(id, 1, LocalDate.now().plusDays(1));
    assertThrows(IllegalArgumentException.class, () -> library.issue(id, 1, LocalDate.now()));
    assertThrows(IllegalArgumentException.class, () -> library.issue(id, 2, LocalDate.now()));
    assertThrows(
        IllegalArgumentException.class, () -> library.issue(book("B001"), 999, LocalDate.now()));
    assertThrows(
        IllegalArgumentException.class,
        () -> library.issue(book("B001"), 2, LocalDate.now().minusDays(1)));
    assertThrows(
        IllegalArgumentException.class,
        () -> library.saveBook(id, "ONE", "Single Copy", "Author", "", 0));
    assertEquals(0, SchoolService.number(library.books("ONE").get(0), "available"));
    assertEquals(1, library.loans("", false).size());
  }

  @Test
  void overdueFilterAndLoanHistoryAreCorrect() throws Exception {
    long id = book("B001");
    library.issue(id, 1, LocalDate.now());
    long loan = loan(1);
    dao.transaction(
        c -> {
          SchoolDao.update(
              c,
              "UPDATE library_loans SET issued_date=?,due_date=? WHERE id=?",
              LocalDate.now().minusDays(10),
              LocalDate.now().minusDays(1),
              loan);
          return null;
        });
    assertEquals("Overdue", library.loans("", true).get(0).get("status"));
    assertEquals("Overdue", parent.library().studentLoans(1).get(0).get("status"));
    library.returnBook(loan);
    assertTrue(library.loans("", true).isEmpty());
    assertThrows(IllegalArgumentException.class, () -> library.deleteBook(id));
    assertThrows(Exception.class, () -> admin.delete("students", 1));
  }

  @Test
  void roleAndChildIsolationAreEnforcedOutsideTheUi() throws Exception {
    library.issue(book("B001"), 1, LocalDate.now());
    library.issue(book("B002"), 2, LocalDate.now());
    library.issue(book("B003"), 6, LocalDate.now());
    for (var service : List.of(teacher, student, parent)) {
      assertFalse(service.library().books("").isEmpty());
      assertThrows(
          SecurityException.class,
          () -> service.library().saveBook(null, "ILLEGAL", "Title", "Author", "", 1));
      assertThrows(SecurityException.class, () -> service.library().deleteBook(book("B001")));
      assertThrows(
          SecurityException.class, () -> service.library().issue(book("B001"), 1, LocalDate.now()));
      assertThrows(SecurityException.class, () -> service.library().returnBook(loan(1)));
      assertThrows(SecurityException.class, () -> service.library().loans("", false));
      assertThrows(SecurityException.class, service.library()::students);
    }
    assertEquals(1, student.library().studentLoans(1).size());
    assertEquals(1, parent.library().studentLoans(6).size());
    assertThrows(SecurityException.class, () -> student.library().studentLoans(2));
    assertThrows(SecurityException.class, () -> parent.library().studentLoans(2));
    assertThrows(SecurityException.class, () -> teacher.library().studentLoans(1));
  }

  @Test
  void disablingParentRevokesLibraryReads() throws Exception {
    long id =
        SchoolService.number(
            admin.portal().accounts().stream()
                .filter(r -> "parent".equals(r.get("username")))
                .findFirst()
                .orElseThrow(),
            "id");
    admin
        .portal()
        .saveAccount(id, "PARENT", "parent", "Parent", new char[0], null, Set.of(1L), false);
    assertThrows(SecurityException.class, () -> parent.library().books(""));
    assertThrows(SecurityException.class, () -> parent.library().studentLoans(1));
  }

  @Test
  void simultaneousIssuesNeverExceedOneAvailableCopy() throws Exception {
    library.saveBook(null, "RACE", "Concurrent Copy", "Author", "", 1);
    long id = book("RACE");
    CountDownLatch gate = new CountDownLatch(1);
    var executor = Executors.newFixedThreadPool(2);
    try {
      var tasks = new ArrayList<Future<Boolean>>();
      for (long studentId : List.of(1L, 2L))
        tasks.add(
            executor.submit(
                () -> {
                  gate.await();
                  try {
                    library.issue(id, studentId, LocalDate.now());
                    return true;
                  } catch (IllegalArgumentException e) {
                    return false;
                  }
                }));
      gate.countDown();
      int success = 0;
      for (var task : tasks) if (task.get(15, TimeUnit.SECONDS)) success++;
      assertEquals(1, success);
      assertEquals(0, SchoolService.number(library.books("RACE").get(0), "available"));
      assertEquals(1, library.loans("RACE", false).size());
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  void upgradeIsRepeatableAndPreservesExistingSchoolRecords() throws Exception {
    dao.transaction(
        c -> {
          try (var s = c.createStatement()) {
            s.execute("DROP TABLE library_loans");
            s.execute("DROP TABLE library_books");
          }
          return null;
        });
    String sql =
        Files.readString(Path.of("database/upgrade-1.4.0.sql")).replaceAll("(?m)^--.*$", "");
    for (int i = 0; i < 2; i++)
      dao.transaction(
          c -> {
            try (var s = c.createStatement()) {
              for (String part : sql.split(";")) if (!part.isBlank()) s.execute(part);
            }
            return null;
          });
    assertEquals(8, admin.records("students", "").size());
    assertEquals(2, admin.portal().accounts().size());
    assertEquals(5, admin.roster(1, LocalDate.of(2026, 11, 29)).size());
    assertTrue(library.books("").isEmpty());
    library.saveBook(null, "AFTER", "After upgrade", "Author", "", 1);
    library.issue(book("AFTER"), 1, LocalDate.now());
    assertEquals(1, student.library().studentLoans(1).size());
  }

  @Test
  void suppliedIconHasValidMultiSizeWindowsFramesAndPackagedPng() throws Exception {
    byte[] data = Files.readAllBytes(Path.of("assets/educore.ico"));
    ByteBuffer icon = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
    assertEquals(0, icon.getShort());
    assertEquals(1, icon.getShort());
    assertEquals(7, icon.getShort());
    for (int i = 0; i < 7; i++) {
      int width = Byte.toUnsignedInt(icon.get()), height = Byte.toUnsignedInt(icon.get());
      icon.get();
      icon.get();
      assertEquals(1, icon.getShort());
      assertEquals(32, icon.getShort());
      int length = icon.getInt(), offset = icon.getInt();
      assertTrue(offset + length <= data.length);
      var image = ImageIO.read(new java.io.ByteArrayInputStream(data, offset, length));
      assertEquals(width == 0 ? 256 : width, image.getWidth());
      assertEquals(height == 0 ? 256 : height, image.getHeight());
    }
    try (var resource = getClass().getResourceAsStream("/school/ui/educore.png")) {
      assertNotNull(resource);
      assertEquals(256, ImageIO.read(resource).getWidth());
    }
  }
}
