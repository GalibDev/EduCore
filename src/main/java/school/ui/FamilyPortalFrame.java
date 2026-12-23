package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import school.model.Choice;
import school.service.*;

/** Separate read-only shell: no staff roster, management, attendance editor or marks editor. */
public final class FamilyPortalFrame extends JFrame {
  private final SchoolService service;
  private final PortalService portal;
  private final JComboBox<Choice> students = new JComboBox<>(), exams = new JComboBox<>();
  private final JLabel profile = label("Loading profile…", 18),
      attendanceSummary = label("", 18),
      resultSummary = label("", 18);
  private final DefaultTableModel history = model("Date", "Status"),
      marks = model("Subject", "Marks", "Maximum", "Result");
  private final DefaultTableModel loans =
      model("Book Code", "Book Title", "Issued Date", "Due Date", "Returned Date", "Status");
  private List<Map<String, Object>> profiles = List.of();
  private boolean loading = true;
  private long generation;

  public FamilyPortalFrame(SchoolService service) {
    super("EduCore — " + service.user().roleLabel() + " Portal");
    if (!service.user().portal()) throw new SecurityException("Student or Parent login required.");
    this.service = service;
    portal = service.portal();
    profile.putClientProperty("html.disable", Boolean.TRUE);
    setDefaultCloseOperation(EXIT_ON_CLOSE);
    setMinimumSize(new Dimension(1000, 680));
    fitToDesktop(this, 1320, 850);
    JPanel root = new JPanel(new BorderLayout());
    root.setBackground(BG);
    setContentPane(root);
    JPanel sidebar = new JPanel(new BorderLayout(0, 25));
    sidebar.setBackground(NAVY);
    sidebar.setPreferredSize(new Dimension(225, 0));
    sidebar.setBorder(BorderFactory.createEmptyBorder(28, 16, 20, 16));
    JLabel logo =
        new JLabel(
            "<html><center>EduCore<br><br>"
                + service.user().roleLabel()
                + " Portal</center></html>",
            SwingConstants.CENTER);
    logo.setForeground(Color.WHITE);
    logo.setFont(new Font("Segoe UI", Font.BOLD, 24));
    logo.setIcon(AppIcon.logo(82));
    logo.setHorizontalTextPosition(SwingConstants.CENTER);
    logo.setVerticalTextPosition(SwingConstants.BOTTOM);
    sidebar.add(logo, BorderLayout.NORTH);
    JLabel readonly =
        new JLabel(
            "<html><center>My Profile<br><br>Attendance<br><br>Marks & Results<br><br>Read-only"
                + " access</center></html>",
            SwingConstants.CENTER);
    readonly.setForeground(Color.WHITE);
    sidebar.add(readonly);
    sidebar.add(
        button(
            "Logout",
            () -> {
              new LoginFrame().setVisible(true);
              dispose();
            }),
        BorderLayout.SOUTH);
    root.add(sidebar, BorderLayout.WEST);
    JPanel page = panel(new BorderLayout(0, 15));
    page.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
    root.add(page);
    JPanel top = panel(new BorderLayout(0, 14));
    top.add(
        banner(
            service.user().roleLabel() + " Dashboard",
            "Welcome, "
                + service.user().name()
                + ". View linked student profiles, attendance and examination results."),
        BorderLayout.NORTH);
    top.add(
        row(
            new JLabel(service.user().role().equals("PARENT") ? "Select Child" : "Student"),
            students,
            new JLabel("Examination"),
            exams,
            button("Refresh", this::refresh)));
    top.add(I18n.selector(), BorderLayout.EAST);
    page.add(top, BorderLayout.NORTH);
    JPanel body = panel(new BorderLayout(0, 15));
    JPanel info = card("Student Profile");
    info.add(profile);
    body.add(info, BorderLayout.NORTH);
    JTabbedPane tabs = new JTabbedPane();
    JPanel attendance = card("Attendance History");
    attendance.add(new JScrollPane(table(history)));
    attendance.add(attendanceSummary, BorderLayout.SOUTH);
    tabs.addTab("Attendance", attendance);
    JPanel results = card("Subject Marks and Examination Result");
    results.add(new JScrollPane(table(marks)));
    results.add(resultSummary, BorderLayout.SOUTH);
    tabs.addTab("Marks & Results", results);
    JPanel library = card("My Library Loans");
    library.add(new JScrollPane(table(loans)));
    tabs.addTab("Library", library);
    body.add(tabs);
    page.add(body);
    students.addActionListener(
        e -> {
          if (!loading) loadSelected();
        });
    exams.addActionListener(
        e -> {
          if (!loading) loadSelected();
        });
    refresh();
    I18n.literal(profile);
    I18n.bindWindow(this);
  }

  private void refresh() {
    long request = ++generation;
    profile.setText("Refreshing authorized student profiles…");
    history.setRowCount(0);
    loans.setRowCount(0);
    marks.setRowCount(0);
    attendanceSummary.setText("");
    resultSummary.setText("");
    work(
        this,
        () -> new Object[] {portal.students(), portal.exams()},
        data -> {
          if (request != generation) return;
          loading = true;
          Choice previous = (Choice) students.getSelectedItem();
          students.removeAllItems();
          exams.removeAllItems();
          @SuppressWarnings("unchecked")
          List<Map<String, Object>> rows = (List<Map<String, Object>>) data[0];
          profiles = rows;
          for (var row : rows)
            students.addItem(
                new Choice(
                    SchoolService.number(row, "id"),
                    row.get("student_code") + " - " + row.get("name")));
          if (previous != null)
            for (int i = 0; i < students.getItemCount(); i++)
              if (students.getItemAt(i).id() == previous.id()) students.setSelectedIndex(i);
          @SuppressWarnings("unchecked")
          List<Choice> choices = (List<Choice>) data[1];
          choices.forEach(exams::addItem);
          loading = false;
          loadSelected();
        });
  }

  private void loadSelected() {
    long request = ++generation;
    Choice student = (Choice) students.getSelectedItem(), exam = (Choice) exams.getSelectedItem();
    history.setRowCount(0);
    loans.setRowCount(0);
    marks.setRowCount(0);
    attendanceSummary.setText("");
    resultSummary.setText("");
    if (student == null) {
      profile.setText("No linked students. Ask your school administrator to update your account.");
      return;
    }
    var row =
        profiles.stream()
            .filter(r -> SchoolService.number(r, "id") == student.id())
            .findFirst()
            .orElseThrow();
    // Plain labels avoid interpreting user-entered names as HTML markup.
    profile.setText(
        row.get("student_code")
            + "   |   "
            + row.get("name")
            + "   |   Roll "
            + row.get("roll")
            + "   |   "
            + row.get("class_section"));
    work(
        this,
        () ->
            new Object[] {
              portal.attendance(student.id()),
              exam == null ? List.of() : portal.marks(student.id(), exam.id()),
              exam == null ? Map.of() : portal.result(student.id(), exam.id()),
              service.library().studentLoans(student.id())
            },
        data -> {
          if (request != generation) return;
          @SuppressWarnings("unchecked")
          var borrowed = (List<Map<String, Object>>) data[3];
          for (var loan : borrowed)
            loans.addRow(
                new Object[] {
                  loan.get("book_code"),
                  loan.get("title"),
                  loan.get("issued_date"),
                  loan.get("due_date"),
                  loan.get("returned_date"),
                  loan.get("status")
                });
          @SuppressWarnings("unchecked")
          var days = (List<Map<String, Object>>) data[0];
          int present = 0;
          for (var day : days) {
            Object p = day.get("present");
            boolean yes = Boolean.TRUE.equals(p) || p instanceof Number n && n.intValue() == 1;
            if (yes) present++;
            history.addRow(new Object[] {day.get("attendance_date"), yes ? "Present" : "Absent"});
          }
          attendanceSummary.setText(
              "Recorded: "
                  + days.size()
                  + "   |   Present: "
                  + present
                  + "   |   Absent: "
                  + (days.size() - present)
                  + "   |   Rate: "
                  + (days.isEmpty()
                      ? "—"
                      : String.format(Locale.ROOT, "%.2f%%", 100.0 * present / days.size())));
          @SuppressWarnings("unchecked")
          var scores = (List<Map<String, Object>>) data[1];
          for (var score : scores) {
            Object value = score.get("score");
            marks.addRow(
                new Object[] {
                  score.get("subject"),
                  value == null ? "Not entered" : value,
                  score.get("maximum_marks"),
                  value == null
                      ? "Incomplete"
                      : ((Number) value).doubleValue()
                              >= ((Number) score.get("pass_marks")).doubleValue()
                          ? "Pass"
                          : "Fail"
                });
          }
          @SuppressWarnings("unchecked")
          var result = (Map<String, Object>) data[2];
          resultSummary.setText(
              result.isEmpty()
                  ? "No examination selected."
                  : "Total: "
                      + result.get("total")
                      + " / "
                      + result.get("maximum")
                      + "   |   "
                      + result.get("result")
                      + "   |   Grade: "
                      + result.get("grade")
                      + "   |   "
                      + String.format(
                          Locale.ROOT,
                          "%.2f%%",
                          ((Number) result.get("percentage")).doubleValue()));
        });
  }
}
