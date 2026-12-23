package school;

import java.nio.file.*;
import java.time.LocalDate;
import school.dao.SchoolDao;
import school.database.*;
import school.service.*;

/** Only use with the disposable school_portal_preview database. */
public final class LibraryRuntimeSmoke {
  public static void main(String[] args) throws Exception {
    if (!DatabaseSettings.from(Configuration.read(Configuration.path()))
        .database()
        .equals("school_portal_preview"))
      throw new IllegalArgumentException("Use the disposable preview database.");
    SchoolDao dao = new SchoolDao(Database.configured());
    Database.configured().verifySchoolSchema();
    var admin =
        new SchoolService(
            dao, SchoolService.login(dao, "admin", "Admin@123".toCharArray(), "ADMIN"));
    var student =
        new SchoolService(
            dao, SchoolService.login(dao, "student", "Student@123".toCharArray(), "STUDENT"));
    String code = "SMOKE-" + System.nanoTime();
    var library = admin.library();
    library.saveBook(null, code, "Library Runtime Check", "Preview only", "", 1);
    long book = SchoolService.number(library.books(code).get(0), "id");
    library.issue(book, 1, LocalDate.now().plusDays(1));
    long loan = SchoolService.number(library.loans(code, false).get(0), "id");
    if (student.library().studentLoans(1).stream()
        .noneMatch(r -> SchoolService.number(r, "id") == loan))
      throw new AssertionError("Student loan missing");
    if (SchoolService.number(library.books(code).get(0), "available") != 0)
      throw new AssertionError("Stock incorrect");
    library.returnBook(loan);
    if (SchoolService.number(library.books(code).get(0), "available") != 1)
      throw new AssertionError("Return stock incorrect");
    try {
      student.library().studentLoans(2);
      throw new AssertionError("Unrelated student exposed");
    } catch (SecurityException expected) {
    }
    if (school.ui.AppIcon.logo(32).getIconWidth() != 32)
      throw new AssertionError("Application icon missing");
    System.out.println(
        "Installed runtime: library save/reopen, issue/return, stock, student isolation and app"
            + " icon OK");
  }
}
