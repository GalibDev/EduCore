package school;

import school.dao.SchoolDao;
import school.database.Database;
import school.service.SchoolService;

/** Verifies the shipped minimal runtime supports JDBC, crypto and demo data. */
public final class RuntimeSmoke {
  public static void main(String[] args) throws Exception {
    SchoolDao dao = new SchoolDao(Database.configured());
    var user = SchoolService.login(dao, "teacher", "Teacher@123".toCharArray(), "TEACHER");
    SchoolService service = new SchoolService(dao, user);
    if (service.roster(1, java.time.LocalDate.of(2026, 11, 29)).size() != 5)
      throw new AssertionError("Roster missing");
    if (!"Pass".equals(service.results(1, 1).get(0).get("result")))
      throw new AssertionError("Result incorrect");
    System.out.println("Bundled runtime: authentication, MySQL roster and results OK");
  }
}
