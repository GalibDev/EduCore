package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import school.model.Choice;
import school.service.SchoolService;

/** Shared record browser; forms are described explicitly per entity. */
public final class RecordsPanel extends JPanel {
  private final SchoolService service;
  private final String type;
  private final JTextField search = new JTextField(22);
  private final DefaultTableModel model;
  private final JTable table;
  private List<Map<String, Object>> rows = new ArrayList<>();
  private final String[] keys;
  private final JLabel count = new JLabel();

  public RecordsPanel(SchoolService service, String type) {
    super(new BorderLayout(0, 16));
    setOpaque(false);
    this.service = service;
    this.type = type;
    keys =
        switch (type) {
          case "students" ->
              new String[] {
                "student_code",
                "name",
                "roll",
                "class_section",
                "gender",
                "guardian_phone",
                "admission_date"
              };
          case "teachers" -> new String[] {"teacher_code", "name", "specialty", "phone", "email"};
          case "sections" -> new String[] {"class_name", "name"};
          case "assignments" -> new String[] {"class_section", "subject", "teacher"};
          default -> new String[] {"name"};
        };
    String title =
        switch (type) {
          case "students" -> "Student Management";
          case "teachers" -> "Teacher Records";
          case "assignments" -> "Assign Teachers to Classes";
          default -> "Manage " + type;
        };
    JPanel top = panel(new BorderLayout(0, 15));
    top.add(banner(title, "Add, update, search and manage school records."), BorderLayout.NORTH);
    top.add(
        row(
            search,
            button("Search", this::reload),
            button("Add", () -> edit(null)),
            button("Edit", () -> selected(false)),
            button("Delete", () -> selected(true)),
            button("Refresh", this::reload)));
    if (type.equals("students")) {
      top.add(button("Login / Parent Accounts", this::studentAccounts), BorderLayout.SOUTH);
    }
    search.putClientProperty("JTextField.placeholderText", "Search by name or identifier…");
    search.addActionListener(e -> reload());
    add(top, BorderLayout.NORTH);
    model = model(Arrays.stream(keys).map(RecordsPanel::caption).toArray(String[]::new));
    table = table(model);
    add(new JScrollPane(table));
    add(count, BorderLayout.SOUTH);
    reload();
  }

  private static String caption(String key) {
    return switch (key) {
      case "student_code" -> "Student ID";
      case "teacher_code" -> "Teacher ID";
      case "section_id" -> "Class / Section";
      case "class_id" -> "Class";
      case "subject_id" -> "Subject";
      case "teacher_id" -> "Teacher";
      default ->
          Arrays.stream(key.split("_"))
              .map(s -> s.substring(0, 1).toUpperCase() + s.substring(1))
              .reduce((a, b) -> a + " " + b)
              .orElse(key);
    };
  }

  private void reload() {
    String term = search.getText();
    work(
        this,
        () -> {
          if (type.equals("classes")) service.ensureStandardClasses();
          return service.records(type, term);
        },
        data -> {
          rows = data;
          model.setRowCount(0);
          for (var r : rows) model.addRow(Arrays.stream(keys).map(r::get).toArray());
          count.setText("Showing " + rows.size() + " records");
        });
  }

  private void selected(boolean delete) {
    int index = table.getSelectedRow();
    if (index < 0) {
      error(this, new IllegalArgumentException("Select a record first."));
      return;
    }
    var record = rows.get(table.convertRowIndexToModel(index));
    if (!delete) {
      edit(record);
      return;
    }
    if (Dialogs.showConfirmDialog(
            this,
            "Delete the selected record? Related attendance or marks prevent deletion.",
            "Confirm deletion",
            JOptionPane.YES_NO_OPTION)
        == JOptionPane.YES_OPTION)
      work(
          this,
          () -> {
            service.delete(type, SchoolService.number(record, "id"));
            return null;
          },
          x -> {
            Dialogs.showMessageDialog(this, "Record deleted.");
            reload();
          });
  }

  private void studentAccounts() {
    int index = table.getSelectedRow();
    if (index < 0) {
      error(this, new IllegalArgumentException("Select a student first."));
      return;
    }
    long id = SchoolService.number(rows.get(table.convertRowIndexToModel(index)), "id");
    JDialog dialog =
        new JDialog(
            SwingUtilities.getWindowAncestor(this),
            "Student and Parent Accounts",
            Dialog.ModalityType.APPLICATION_MODAL);
    dialog.setContentPane(new PortalAccountsPanel(service, id));
    dialog.setSize(1000, 650);
    dialog.setLocationRelativeTo(this);
    dialog.setVisible(true);
  }

  private void edit(Map<String, Object> record) {
    work(
        this,
        () -> {
          Map<String, List<Choice>> lists = new HashMap<>();
          for (String t :
              switch (type) {
                case "students" -> new String[] {"sections"};
                case "sections" -> new String[] {"classes"};
                case "assignments" -> new String[] {"sections", "subjects", "teachers"};
                default -> new String[0];
              }) lists.put(t, service.choices(t));
          return lists;
        },
        lists -> showForm(record, lists));
  }

  private void showForm(Map<String, Object> record, Map<String, List<Choice>> lists) {
    JDialog dialog =
        new JDialog(
            SwingUtilities.getWindowAncestor(this),
            (record == null ? "Add " : "Edit ") + type,
            Dialog.ModalityType.APPLICATION_MODAL);
    JPanel card = card((record == null ? "Add " : "Edit ") + type);
    dialog.setContentPane(card);
    String[] fields =
        switch (type) {
          case "students" ->
              new String[] {
                "student_code",
                "name",
                "roll",
                "section_id",
                "gender",
                "guardian_phone",
                "admission_date",
                "student_username",
                "student_password",
                "parent_name",
                "parent_username",
                "parent_password"
              };
          case "teachers" ->
              record == null
                  ? new String[] {
                    "teacher_code", "name", "specialty", "phone", "email", "username", "password"
                  }
                  : new String[] {
                    "teacher_code", "name", "specialty", "phone", "email", "password"
                  };
          case "classes" ->
              record == null ? new String[] {"name", "initial_section"} : new String[] {"name"};
          case "sections" -> new String[] {"class_id", "name"};
          case "assignments" -> new String[] {"section_id", "subject_id", "teacher_id"};
          default -> new String[] {"name"};
        };
    JPanel form = panel(new GridBagLayout());
    Map<String, JComponent> controls = new LinkedHashMap<>();
    int row = 0;
    for (String f : fields) {
      JComponent control;
      String list =
          switch (f) {
            case "section_id" -> "sections";
            case "class_id" -> "classes";
            case "subject_id" -> "subjects";
            case "teacher_id" -> "teachers";
            default -> "";
          };
      if (!list.isEmpty()) {
        JComboBox<Choice> combo = new JComboBox<>(lists.get(list).toArray(Choice[]::new));
        if (record != null)
          for (int i = 0; i < combo.getItemCount(); i++)
            if (combo.getItemAt(i).id() == SchoolService.number(record, f))
              combo.setSelectedIndex(i);
        control = combo;
      } else if (f.equals("gender")) {
        JComboBox<String> combo = new JComboBox<>(new String[] {"Male", "Female", "Other"});
        if (record != null) combo.setSelectedItem(record.get(f));
        control = combo;
      } else {
        JTextField text = f.endsWith("password") ? new JPasswordField(24) : new JTextField(24);
        if (record != null && record.get(f) != null) text.setText(record.get(f).toString());
        else if (f.equals("admission_date")) text.setText(LocalDate.now().toString());
        else if (f.equals("initial_section")) text.setText("A");
        control = text;
      }
      GridBagConstraints gc = new GridBagConstraints();
      gc.gridx = 0;
      gc.gridy = row;
      gc.anchor = GridBagConstraints.WEST;
      gc.insets = new Insets(7, 4, 7, 18);
      form.add(
          new JLabel(
              caption(f)
                  + (f.startsWith("student_") && !f.equals("student_code")
                          || f.startsWith("parent_")
                          || f.equals("initial_section")
                          || f.equals("password") && record != null
                      ? " (optional)"
                      : " *")),
          gc);
      gc.gridx = 1;
      gc.weightx = 1;
      gc.fill = GridBagConstraints.HORIZONTAL;
      form.add(control, gc);
      controls.put(f, control);
      row++;
    }
    if (type.equals("students")) {
      card.add(new JScrollPane(form));
      card.add(
          new JLabel(
              "Optional: create new logins below. For existing accounts use Login / Parent"
                  + " Accounts."),
          BorderLayout.NORTH);
    } else card.add(form);
    JButton save =
        button(
            "Save",
            () -> {
              Map<String, String> values = new HashMap<>();
              controls.forEach(
                  (f, c) -> {
                    if (c instanceof JComboBox<?> combo) {
                      Object v = combo.getSelectedItem();
                      values.put(
                          f,
                          v instanceof Choice ch
                              ? String.valueOf(ch.id())
                              : v == null ? "" : v.toString());
                    } else {
                      String value = ((JTextField) c).getText();
                      values.put(f, f.equals("admission_date") ? I18n.asciiDigits(value) : value);
                    }
                  });
              Long id = record == null ? null : SchoolService.number(record, "id");
              work(
                  dialog,
                  () -> {
                    service.save(type, id, values);
                    return null;
                  },
                  x -> {
                    dialog.dispose();
                    Dialogs.showMessageDialog(this, "Record saved successfully.");
                    reload();
                  });
            });
    card.add(row(save, button("Cancel", dialog::dispose)), BorderLayout.SOUTH);
    dialog.getRootPane().setDefaultButton(save);
    I18n.bindWindow(dialog);
    dialog.pack();
    dialog.setMinimumSize(new Dimension(510, type.equals("students") ? 500 : dialog.getHeight()));
    if (type.equals("students"))
      dialog.setSize(
          Math.max(760, dialog.getWidth()),
          Math.min(
              850,
              GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height
                  - 60));
    dialog.setLocationRelativeTo(this);
    dialog.setVisible(true);
  }
}
