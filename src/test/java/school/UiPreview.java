package school;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import school.dao.SchoolDao;
import school.database.Database;
import school.service.SchoolService;
import school.ui.MainFrame;

/** Developer visual QA launcher; deliberately excluded from the application package. */
public final class UiPreview {
  public static void main(String[] args) throws Exception {
    FlatLightLaf.setup();
    UIManager.put("defaultFont", new java.awt.Font("Segoe UI", 0, 14));
    UIManager.put("Component.arc", 12);
    UIManager.put("Button.arc", 12);
    SchoolDao dao = new SchoolDao(Database.configured());
    String role = args.length == 0 ? "ADMIN" : args[0].toUpperCase(java.util.Locale.ROOT);
    String username =
        switch (role) {
          case "STUDENT" -> "student";
          case "PARENT" -> "parent";
          case "TEACHER" -> "teacher";
          default -> "admin";
        };
    String password =
        switch (role) {
          case "STUDENT" -> "Student@123";
          case "PARENT" -> "Parent@123";
          case "TEACHER" -> "Teacher@123";
          default -> "Admin@123";
        };
    var user = SchoolService.login(dao, username, password.toCharArray(), role);
    SwingUtilities.invokeLater(
        () -> {
          var service = new SchoolService(dao, user);
          if (user.portal()) new school.ui.FamilyPortalFrame(service).setVisible(true);
          else new MainFrame(service).setVisible(true);
        });
  }
}
