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

public final class AttendancePanel extends JPanel {
  private final SchoolService service;
  private final JComboBox<Choice> sections = new JComboBox<>();
  private final JTextField date = new JTextField(LocalDate.now().toString(), 10);
  private final DefaultTableModel model;
  private final JTable table;
  private final JLabel summary = label("Select a class and load attendance.", 18);
  private final JCheckBox replace = new JCheckBox("Update saved attendance");
  private List<Map<String, Object>> rows = List.of();
  private Long loadedSection;
  private LocalDate loadedDate;

  public AttendancePanel(SchoolService service) {
    super(new BorderLayout(0, 18));
    this.service = service;
    setOpaque(false);
    JPanel top = panel(new BorderLayout(0, 16));
    top.add(
        banner("Student Attendance", "Record daily attendance for a selected class and section."),
        BorderLayout.NORTH);
    top.add(
        row(
            new JLabel("Select Class"),
            sections,
            new JLabel("Date (YYYY-MM-DD)"),
            date,
            button("Load / Reset", this::load),
            button("All-time Summary", this::history)));
    add(top, BorderLayout.NORTH);
    model =
        new DefaultTableModel(new String[] {"Roll", "Student Name", "Attendance"}, 0) {
          public boolean isCellEditable(int r, int c) {
            return c == 2 && !service.user().admin();
          }
        };
    table = table(model);
    JComboBox<String> status = new JComboBox<>(new String[] {"Present", "Absent"});
    table.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(status));
    model.addTableModelListener(e -> summarize());
    JPanel roster = card("Attendance Register");
    roster.add(new JScrollPane(table));
    add(roster);
    JPanel side = card("Attendance Summary");
    side.setPreferredSize(new Dimension(320, 0));
    side.add(summary);
    JPanel actions = panel(new GridLayout(0, 1, 0, 12));
    if (!service.user().admin()) {
      actions.add(replace);
      actions.add(button("Save Attendance", this::save));
    } else actions.add(new JLabel("Administrator • view only"));
    side.add(actions, BorderLayout.SOUTH);
    add(side, BorderLayout.EAST);
    sections.addActionListener(e -> invalidateLoaded());
    date.getDocument()
        .addDocumentListener(
            new javax.swing.event.DocumentListener() {
              public void insertUpdate(javax.swing.event.DocumentEvent e) {
                invalidateLoaded();
              }

              public void removeUpdate(javax.swing.event.DocumentEvent e) {
                invalidateLoaded();
              }

              public void changedUpdate(javax.swing.event.DocumentEvent e) {
                invalidateLoaded();
              }
            });
    work(
        this,
        () -> service.choices("sections"),
        choices -> {
          choices.forEach(sections::addItem);
          if (!choices.isEmpty()) load();
        });
  }

  private void invalidateLoaded() {
    loadedSection = null;
  }

  private void load() {
    Choice section = (Choice) sections.getSelectedItem();
    if (section == null) return;
    try {
      LocalDate day = LocalDate.parse(I18n.asciiDigits(date.getText().trim()));
      work(
          this,
          () -> service.roster(section.id(), day),
          data -> {
            rows = data;
            model.setRowCount(0);
            for (var r : rows) {
              Object present = r.get("present");
              model.addRow(
                  new Object[] {
                    r.get("roll"),
                    r.get("name"),
                    present == null
                        ? (service.user().admin() ? "Not recorded" : "Present")
                        : Boolean.TRUE.equals(present)
                                || present instanceof Number n && n.intValue() == 1
                            ? "Present"
                            : "Absent"
                  });
            }
            loadedSection = section.id();
            loadedDate = day;
            replace.setSelected(false);
            summarize();
          });
    } catch (Exception e) {
      error(this, e);
    }
  }

  private void summarize() {
    int present = 0, absent = 0;
    for (int i = 0; i < model.getRowCount(); i++) {
      if ("Present".equals(model.getValueAt(i, 2))) present++;
      if ("Absent".equals(model.getValueAt(i, 2))) absent++;
    }
    summary.setText(
        "<html>Present: "
            + present
            + "<br><br>Absent: "
            + absent
            + "<br><br>Total Students: "
            + model.getRowCount()
            + "<br><br>Attendance Rate: "
            + String.format(
                Locale.ROOT,
                "%.2f%%",
                present + absent == 0 ? 0 : 100.0 * present / (present + absent))
            + "</html>");
  }

  private void save() {
    if (table.isEditing() && !table.getCellEditor().stopCellEditing()) return;
    if (loadedSection == null) {
      error(
          this,
          new IllegalArgumentException(
              "Load attendance for the selected class and date before saving."));
      return;
    }
    Map<Long, Boolean> entries = new LinkedHashMap<>();
    for (int i = 0; i < rows.size(); i++)
      entries.put(
          SchoolService.number(rows.get(i), "id"), "Present".equals(model.getValueAt(i, 2)));
    long section = loadedSection;
    LocalDate day = loadedDate;
    boolean update = replace.isSelected();
    work(
        this,
        () -> {
          service.saveAttendance(section, day, entries, update);
          return null;
        },
        x -> {
          Dialogs.showMessageDialog(this, "Attendance saved successfully.");
          load();
        });
  }

  private void history() {
    Choice section = (Choice) sections.getSelectedItem();
    if (section == null) return;
    work(
        this,
        () -> service.attendanceSummary(section.id()),
        data -> {
          var m = model("Roll", "Student Name", "Recorded Days", "Present", "Absent", "Rate");
          for (var r : data) {
            long days = SchoolService.number(r, "recorded_days"),
                present = SchoolService.number(r, "present_days");
            m.addRow(
                new Object[] {
                  r.get("roll"),
                  r.get("name"),
                  days,
                  present,
                  days - present,
                  days == 0 ? "—" : String.format(Locale.ROOT, "%.2f%%", 100.0 * present / days)
                });
          }
          JScrollPane scroll = new JScrollPane(table(m));
          scroll.setPreferredSize(new Dimension(780, 400));
          Dialogs.showMessageDialog(
              this, scroll, "Attendance Summary • " + section, JOptionPane.PLAIN_MESSAGE);
        });
  }
}
