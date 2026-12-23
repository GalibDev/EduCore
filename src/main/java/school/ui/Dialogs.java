package school.ui;

import java.awt.Component;
import javax.swing.*;

/** Localizes modal messages immediately, before they are shown. */
public final class Dialogs {
  private Dialogs() {}

  public static void showMessageDialog(Component owner, Object message) {
    showMessageDialog(owner, message, "Message", JOptionPane.INFORMATION_MESSAGE);
  }

  public static void showMessageDialog(Component owner, Object message, String title, int type) {
    JOptionPane pane = new JOptionPane(message instanceof String s ? I18n.text(s) : message, type);
    JDialog dialog = pane.createDialog(owner, I18n.text(title));
    I18n.bindWindow(dialog);
    dialog.setVisible(true);
    dialog.dispose();
  }

  public static int showConfirmDialog(Component owner, Object message, String title, int options) {
    JOptionPane pane =
        new JOptionPane(
            message instanceof String s ? I18n.text(s) : message,
            JOptionPane.QUESTION_MESSAGE,
            options);
    JDialog dialog = pane.createDialog(owner, I18n.text(title));
    I18n.bindWindow(dialog);
    dialog.setVisible(true);
    dialog.dispose();
    Object value = pane.getValue();
    return value instanceof Integer i ? i : JOptionPane.CLOSED_OPTION;
  }
}
