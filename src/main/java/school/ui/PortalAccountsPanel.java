package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import school.model.Choice;
import school.service.*;

/** Administrator provisions accounts; users cannot self-assign a student or child. */
public final class PortalAccountsPanel extends JPanel {
  private final PortalService portal;
  private final DefaultTableModel model =
      model("Username", "Name", "Role", "Student ID", "Status", "Children / Class / Section");
  private final JTable table = table(model);
  private List<Map<String, Object>> rows = List.of();
  private final Long selectedStudent;

  public PortalAccountsPanel(SchoolService service) {
    this(service, null);
  }

  public PortalAccountsPanel(SchoolService service, Long selectedStudent) {
    super(new BorderLayout(0, 16));
    this.selectedStudent = selectedStudent;
    setOpaque(false);
    portal = service.portal();
    JPanel top = panel(new BorderLayout(0, 15));
    top.add(
        banner(
            "Student & Parent Accounts",
            "Create logins, reset passwords and control which children a parent can view."),
        BorderLayout.NORTH);
    top.add(
        row(
            button("Add Student Login", () -> edit(null, "STUDENT")),
            button("Add Parent Login", () -> edit(null, "PARENT")),
            button("Edit / Reset / Links", () -> selected(false)),
            button("Delete Account", () -> selected(true)),
            button("Refresh", this::reload)));
    add(top, BorderLayout.NORTH);
    add(new JScrollPane(table));
    add(
        new JLabel(
            "Student and Parent accounts are read-only. Disable an account in Edit to revoke its"
                + " access."),
        BorderLayout.SOUTH);
    reload();
  }

  private boolean truth(Object value) {
    return Boolean.TRUE.equals(value) || value instanceof Number n && n.intValue() == 1;
  }

  private void reload() {
    work(
        this,
        () -> portal.accountsForStudent(selectedStudent),
        data -> {
          rows = data;
          model.setRowCount(0);
          for (var row : rows)
            model.addRow(
                new Object[] {
                  row.get("username"),
                  row.get("display_name"),
                  row.get("role"),
                  row.get("student_code"),
                  truth(row.get("active")) ? "Enabled" : "Disabled",
                  row.get("children_details")
                });
        });
  }

  private void selected(boolean delete) {
    int index = table.getSelectedRow();
    if (index < 0) {
      error(this, new IllegalArgumentException("Select an account first."));
      return;
    }
    var row = rows.get(table.convertRowIndexToModel(index));
    if (!delete) {
      edit(row, row.get("role").toString());
      return;
    }
    if (Dialogs.showConfirmDialog(
            this,
            "Delete this login and its child links? School records will remain.",
            "Delete account",
            JOptionPane.YES_NO_OPTION)
        == JOptionPane.YES_OPTION)
      work(
          this,
          () -> {
            portal.deleteAccount(SchoolService.number(row, "id"));
            return null;
          },
          ignored -> {
            Dialogs.showMessageDialog(this, "Account deleted.");
            reload();
          });
  }

  private void edit(Map<String, Object> row, String role) {
    work(
        this,
        () ->
            new Object[] {
              portal.studentChoices(),
              row == null
                  ? (selectedStudent == null ? Set.of() : Set.of(selectedStudent))
                  : portal.linkedStudents(SchoolService.number(row, "id"))
            },
        data -> {
          @SuppressWarnings("unchecked")
          List<Choice> students = (List<Choice>) data[0];
          @SuppressWarnings("unchecked")
          Set<Long> linked = (Set<Long>) data[1];
          if (students.isEmpty()) {
            error(
                this, new IllegalArgumentException("Add student records before creating a login."));
            return;
          }
          JDialog dialog =
              new JDialog(
                  SwingUtilities.getWindowAncestor(this),
                  (row == null ? "Add " : "Edit ")
                      + (role.equals("STUDENT") ? "Student" : "Parent")
                      + " Login",
                  Dialog.ModalityType.APPLICATION_MODAL);
          JPanel root = card("Account Details");
          dialog.setContentPane(root);
          JTextField
              username = new JTextField(row == null ? "" : row.get("username").toString(), 24),
              name = new JTextField(row == null ? "" : row.get("display_name").toString(), 24);
          JPasswordField password = new JPasswordField(24);
          JCheckBox enabled =
              new JCheckBox("Account enabled", row == null || truth(row.get("active")));
          JComboBox<Choice> student = new JComboBox<>(students.toArray(Choice[]::new));
          JList<Choice> children = new JList<>(students.toArray(Choice[]::new));
          children.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
          children.setVisibleRowCount(7);
          if (role.equals("STUDENT") && (row != null || selectedStudent != null))
            for (int i = 0; i < student.getItemCount(); i++)
              if (student.getItemAt(i).id()
                  == (row == null ? selectedStudent : SchoolService.number(row, "student_id")))
                student.setSelectedIndex(i);
          if (role.equals("PARENT")) {
            int[] indices =
                java.util.stream.IntStream.range(0, students.size())
                    .filter(i -> linked.contains(students.get(i).id()))
                    .toArray();
            children.setSelectedIndices(indices);
          }
          JPanel fields = panel(new GridBagLayout());
          String[] labels = {
            "Username *",
            "Display Name *",
            row == null ? "Password * (8+ characters)" : "New Password (blank = keep)",
            role.equals("STUDENT") ? "Student *" : "Children * (Ctrl-click for multiple)",
            "Status"
          };
          JComponent[] controls = {
            username,
            name,
            password,
            role.equals("STUDENT") ? student : new JScrollPane(children),
            enabled
          };
          for (int i = 0; i < labels.length; i++) {
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = 0;
            gc.gridy = i;
            gc.anchor = GridBagConstraints.WEST;
            gc.insets = new Insets(8, 0, 8, 18);
            fields.add(new JLabel(labels[i]), gc);
            gc.gridx = 1;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.weightx = 1;
            fields.add(controls[i], gc);
          }
          root.add(fields);
          root.add(
              row(
                  button(
                      "Save Account",
                      () -> {
                        Long id = row == null ? null : SchoolService.number(row, "id");
                        Long studentId =
                            role.equals("STUDENT")
                                ? ((Choice) student.getSelectedItem()).id()
                                : null;
                        Set<Long> ids = new LinkedHashSet<>();
                        if (role.equals("PARENT"))
                          children.getSelectedValuesList().forEach(ch -> ids.add(ch.id()));
                        String login = username.getText(), display = name.getText();
                        char[] secret = password.getPassword();
                        boolean active = enabled.isSelected();
                        work(
                            dialog,
                            () -> {
                              portal.saveAccount(
                                  id, role, login, display, secret, studentId, ids, active);
                              return null;
                            },
                            ignored -> {
                              dialog.dispose();
                              Dialogs.showMessageDialog(this, "Account and student links saved.");
                              reload();
                            });
                      }),
                  button("Cancel", dialog::dispose)),
              BorderLayout.SOUTH);
          I18n.bindWindow(dialog);
          dialog.pack();
          dialog.setMinimumSize(new Dimension(660, dialog.getHeight()));
          dialog.setLocationRelativeTo(this);
          dialog.setVisible(true);
        });
  }
}
