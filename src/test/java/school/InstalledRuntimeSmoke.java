package school;

import java.nio.file.*;
import java.util.*;
import school.dao.SchoolDao;
import school.database.*;
import school.service.SchoolService;

/** Run only against the disposable seeded installer-test database, never a live school database. */
public final class InstalledRuntimeSmoke {
  public static void main(String[] args) throws Exception {
    DatabaseSettings settings = DatabaseSettings.from(Configuration.read(Path.of(args[0])));
    if (!settings.database().equals("school_install_test"))
      throw new IllegalArgumentException("Smoke test requires school_install_test.");
    Path profiles = Path.of(args[1]);
    System.setProperty("school.installed", "true");
    Path clientA = profiles.resolve("client-a/database.properties"),
        clientB = profiles.resolve("client-b/database.properties");
    Database.from(settings).verifySchoolSchema();
    Configuration.save(clientA, settings);
    Configuration.save(clientB, settings);
    System.setProperty("school.config", clientA.toString());
    SchoolDao first = new SchoolDao(Database.configured());
    var admin = SchoolService.login(first, "admin", "Admin@123".toCharArray(), "ADMIN");
    var firstService = new SchoolService(first, admin);
    String code = "INSTALL-" + UUID.randomUUID().toString().substring(0, 8);
    firstService.save(
        "students",
        null,
        Map.of(
            "student_code",
            code,
            "name",
            "Installer Smoke",
            "roll",
            "SMOKE",
            "section_id",
            "1",
            "gender",
            "Other",
            "guardian_phone",
            "01700000000",
            "admission_date",
            "2026-01-01"));
    try {
      System.setProperty("school.config", clientB.toString());
      SchoolDao second = new SchoolDao(Database.configured());
      var secondService =
          new SchoolService(
              second, SchoolService.login(second, "admin", "Admin@123".toCharArray(), "ADMIN"));
      if (secondService.records("students", code).size() != 1)
        throw new AssertionError("Second client cannot see the saved student.");
      var teacher =
          new SchoolService(
              second,
              SchoolService.login(second, "teacher", "Teacher@123".toCharArray(), "TEACHER"));
      if (teacher.roster(1, java.time.LocalDate.of(2026, 11, 29)).size() != 6)
        throw new AssertionError("Shared roster incorrect.");
      if (!"Pass".equals(teacher.results(1, 1).get(0).get("result")))
        throw new AssertionError("Shared results incorrect.");
      try {
        teacher.records("students", "");
        throw new AssertionError("Teacher permission bypassed.");
      } catch (SecurityException expected) {
      }
    } finally {
      var records = firstService.records("students", code);
      if (!records.isEmpty())
        firstService.delete("students", SchoolService.number(records.get(0), "id"));
    }
    System.out.println(
        "Installed runtime: TLS connection, settings persistence, two client profiles, shared"
            + " record save/reopen, attendance, results and role permissions OK");
  }
}
