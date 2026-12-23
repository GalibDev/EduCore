package school;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.*;
import java.nio.file.Files;
import javax.swing.*;
import school.database.Configuration;
import school.ui.DatabaseSetupDialog;
import school.ui.I18n;
import school.ui.LoginFrame;

public final class App {
  public static void main(String[] args) {
    FlatLightLaf.setup();
    UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));
    UIManager.put("Component.arc", 12);
    UIManager.put("Button.arc", 12);
    UIManager.put("TextComponent.arc", 10);
    I18n.setLanguage(I18n.language(), false);
    SwingUtilities.invokeLater(
        () -> {
          if (Files.isRegularFile(Configuration.path())) new LoginFrame().setVisible(true);
          else
            new DatabaseSetupDialog(null, () -> new LoginFrame().setVisible(true)).setVisible(true);
        });
  }
}
