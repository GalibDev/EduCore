package school;

import java.util.*;
import school.dao.SchoolDao;
import school.database.Database;
import school.service.*;

/** Verifies the shipped runtime using a seeded disposable portal-preview database. */
public final class PortalRuntimeSmoke {
  public static void main(String[] args) throws Exception {
    var dao = new SchoolDao(Database.configured());
    Database.configured().verifySchoolSchema();
    var student =
        new SchoolService(
            dao, SchoolService.login(dao, "student", "Student@123".toCharArray(), "STUDENT"));
    var parent =
        new SchoolService(
            dao, SchoolService.login(dao, "parent", "Parent@123".toCharArray(), "PARENT"));
    if (student.portal().students().size() != 1 || parent.portal().students().size() != 2)
      throw new AssertionError("Incorrect account links");
    if (!"Pass".equals(student.portal().result(1, 1).get("result")))
      throw new AssertionError("Incorrect result");
    if (student.portal().attendance(1).size() != 1) throw new AssertionError("Attendance missing");
    for (var portal : List.of(student.portal(), parent.portal()))
      try {
        portal.result(2, 1);
        throw new AssertionError("Unrelated student exposed");
      } catch (SecurityException expected) {
      }
    try {
      parent.records("students", "");
      throw new AssertionError("Staff access exposed");
    } catch (SecurityException expected) {
    }
    System.out.println(
        "Portal runtime: Student/Parent authentication, child links, attendance, results and"
            + " permissions OK");
  }
}
