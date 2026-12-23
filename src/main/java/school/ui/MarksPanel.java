package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import school.model.Choice;
import school.service.SchoolService;

public final class MarksPanel extends JPanel {
  private final SchoolService service;
  private final JComboBox<Choice> sections = new JComboBox<>(),
      subjects = new JComboBox<>(),
      exams = new JComboBox<>();
  private final DefaultTableModel marksModel,
      resultModel = model("Roll", "Student Name", "Total", "Maximum", "Result", "Grade");
  private final JTable marksTable;
  private final JLabel summary = label("Load a class to view results.", 16);
  private List<Map<String, Object>> rows = List.of();
  private Long loadedSection, loadedSubject, loadedExam;
  private boolean initializing = true;

  public MarksPanel(SchoolService service) {
    super(new BorderLayout(0, 18));
    this.service = service;
    setOpaque(false);
    JPanel top = panel(new BorderLayout(0, 16));
    top.add(
        banner(
            "Marks and Results", "Enter examination marks and view class results and performance."),
        BorderLayout.NORTH);
    top.add(
        row(
            new JLabel("Class"),
            sections,
            new JLabel("Examination"),
            exams,
            new JLabel("Subject"),
            subjects,
            button("Load", this::load)));
    add(top, BorderLayout.NORTH);
    marksModel =
        new DefaultTableModel(
            new String[] {"Roll", "Student Name", "Marks Obtained", "Maximum Marks"}, 0) {
          public boolean isCellEditable(int r, int c) {
            return c == 2 && !service.user().admin();
          }
        };
    marksTable = table(marksModel);
    JPanel entry = card("Enter Marks");
    entry.add(new JScrollPane(marksTable));
    JPanel buttons = row();
    if (!service.user().admin()) buttons.add(button("Save Marks", this::save));
    else buttons.add(new JLabel("Administrator • view only"));
    buttons.add(button("View Results", this::results));
    entry.add(buttons, BorderLayout.SOUTH);
    JPanel result = card("Class Result Summary");
    JPanel details = panel(new BorderLayout(0, 16));
    details.add(summary, BorderLayout.NORTH);
    details.add(new JScrollPane(table(resultModel)));
    JLabel note =
        new JLabel(
            "<html>Pass requires the pass mark in every assigned subject.<br>Incomplete subjects"
                + " are never counted as a pass.</html>");
    details.add(note, BorderLayout.SOUTH);
    result.add(details);
    JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, entry, result);
    split.setResizeWeight(.48);
    split.setBorder(null);
    add(split);
    sections.addActionListener(
        e -> {
          loadedSection = null;
          if (!initializing) loadSubjects();
        });
    subjects.addActionListener(e -> loadedSection = null);
    exams.addActionListener(e -> loadedSection = null);
    work(
        this,
        () -> List.of(service.choices("sections"), service.choices("exams")),
        data -> {
          data.get(0).forEach(sections::addItem);
          data.get(1).forEach(exams::addItem);
          initializing = false;
          loadSubjects();
        });
  }

  private void loadSubjects() {
    Choice section = (Choice) sections.getSelectedItem();
    subjects.removeAllItems();
    if (section == null) return;
    work(
        this,
        () -> service.subjects(section.id()),
        data -> {
          data.forEach(subjects::addItem);
          load();
        });
  }

  private void load() {
    Choice s = (Choice) sections.getSelectedItem(),
        sub = (Choice) subjects.getSelectedItem(),
        exam = (Choice) exams.getSelectedItem();
    if (s == null || sub == null || exam == null) return;
    work(
        this,
        () -> service.marks(s.id(), sub.id(), exam.id()),
        data -> {
          rows = data;
          marksModel.setRowCount(0);
          for (var r : rows)
            marksModel.addRow(
                new Object[] {
                  r.get("roll"), r.get("name"), r.get("score"), r.get("maximum_marks")
                });
          loadedSection = s.id();
          loadedSubject = sub.id();
          loadedExam = exam.id();
          results();
        });
  }

  private void save() {
    if (marksTable.isEditing() && !marksTable.getCellEditor().stopCellEditing()) return;
    if (loadedSection == null) {
      error(
          this,
          new IllegalArgumentException(
              "Load marks for the selected class, subject and examination before saving."));
      return;
    }
    try {
      Map<Long, Double> entries = new LinkedHashMap<>();
      for (int i = 0; i < rows.size(); i++) {
        Object value = marksModel.getValueAt(i, 2);
        if (value == null || value.toString().isBlank())
          throw new IllegalArgumentException("Enter marks for every student.");
        entries.put(
            SchoolService.number(rows.get(i), "id"),
            Double.parseDouble(I18n.asciiDigits(value.toString())));
      }
      long s = loadedSection, sub = loadedSubject, exam = loadedExam;
      work(
          this,
          () -> {
            service.saveMarks(s, sub, exam, entries);
            return null;
          },
          x -> {
            Dialogs.showMessageDialog(this, "Marks saved successfully.");
            load();
          });
    } catch (Exception e) {
      error(this, e);
    }
  }

  private void results() {
    Choice s = (Choice) sections.getSelectedItem(), exam = (Choice) exams.getSelectedItem();
    if (s == null || exam == null) return;
    work(
        this,
        () -> service.results(s.id(), exam.id()),
        data -> {
          resultModel.setRowCount(0);
          int passed = 0, failed = 0, complete = 0;
          double percentage = 0;
          for (var r : data) {
            resultModel.addRow(
                new Object[] {
                  r.get("roll"),
                  r.get("name"),
                  r.get("total"),
                  r.get("maximum"),
                  r.get("result"),
                  r.get("grade")
                });
            if ("Pass".equals(r.get("result"))) passed++;
            if ("Fail".equals(r.get("result"))) failed++;
            if (!"Incomplete".equals(r.get("result"))) {
              complete++;
              percentage += ((Number) r.get("percentage")).doubleValue();
            }
          }
          summary.setText(
              "<html>Total Students: "
                  + data.size()
                  + " &nbsp; Passed: "
                  + passed
                  + " &nbsp; Failed: "
                  + failed
                  + "<br>Incomplete: "
                  + (data.size() - complete)
                  + " &nbsp; Class Average: "
                  + (complete == 0
                      ? "—"
                      : String.format(Locale.ROOT, "%.2f%%", percentage / complete))
                  + "</html>");
        });
  }
}
