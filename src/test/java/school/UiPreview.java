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
    boolean teacher = args.length > 0 && args[0].equals("teacher");
    var user =
        SchoolService.login(
            dao,
            teacher ? "teacher" : "admin",
            (teacher ? "Teacher@123" : "Admin@123").toCharArray(),
            teacher ? "TEACHER" : "ADMIN");
    SwingUtilities.invokeLater(() -> new MainFrame(new SchoolService(dao, user)).setVisible(true));
  }
}
