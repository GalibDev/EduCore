package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import school.service.SchoolService;

public final class MainFrame extends JFrame {
  private final SchoolService service;
  private final JPanel body = new JPanel(new BorderLayout());
  private final JLabel title = label("Dashboard", 30);
  private final java.util.Map<String, JButton> navigation = new java.util.LinkedHashMap<>();

  public MainFrame(SchoolService service) {
    super("School Management System");
    if (!service.user().admin() && !service.user().teacher())
      throw new SecurityException("Use the Student or Parent portal for this account.");
    this.service = service;
    setDefaultCloseOperation(EXIT_ON_CLOSE);
    setSize(1450, 900);
    setMinimumSize(new Dimension(1100, 720));
    setLocationRelativeTo(null);
    fitToDesktop(this, 1450, 900);
    JPanel root = new JPanel(new BorderLayout());
    root.setBackground(BG);
    setContentPane(root);
    JPanel sidebar = new JPanel(new BorderLayout(0, 25));
    sidebar.setBackground(NAVY);
    sidebar.setPreferredSize(new Dimension(245, 0));
    sidebar.setBorder(BorderFactory.createEmptyBorder(28, 16, 20, 16));
    root.add(sidebar, BorderLayout.WEST);
    JLabel logo =
        new JLabel(
            "<html><center>◆<br>School"
                + " Management<br>System<br><br>________________</center></html>",
            SwingConstants.CENTER);
    logo.setForeground(Color.WHITE);
    logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
    logo.setText("EduCore");
    logo.setIcon(AppIcon.logo(82));
    logo.setHorizontalTextPosition(SwingConstants.CENTER);
    logo.setVerticalTextPosition(SwingConstants.BOTTOM);
    sidebar.add(logo, BorderLayout.NORTH);
    JPanel links = panel(new GridLayout(0, 1, 0, 10));
    String[] screens =
        service.user().admin()
            ? new String[] {
              "Dashboard",
              "Students",
              "Teachers",
              "Classes and Subjects",
              "Student / Parent Logins",
              "Attendance",
              "Marks and Results",
              "Library"
            }
            : new String[] {
              "Dashboard", "Assigned Classes", "Attendance", "Marks and Results", "Library"
            };
    for (String screen : screens) {
      JButton b = button(screen, () -> navigate(screen));
      b.setHorizontalAlignment(SwingConstants.LEFT);
      b.setBackground(NAVY);
      links.add(b);
      navigation.put(screen, b);
    }
    JPanel linkWrap = panel(new BorderLayout());
    linkWrap.add(links, BorderLayout.NORTH);
    sidebar.add(linkWrap);
    sidebar.add(
        button(
            "↪  Logout",
            () -> {
              new LoginFrame().setVisible(true);
              dispose();
            }),
        BorderLayout.SOUTH);
    JPanel main = panel(new BorderLayout());
    root.add(main);
    JPanel top = new JPanel(new BorderLayout());
    top.setBackground(Color.WHITE);
    top.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, LINE),
            BorderFactory.createEmptyBorder(20, 25, 20, 25)));
    top.add(title);
    top.add(
        row(
            label(service.user().name() + "  |  " + service.user().roleLabel(), 15),
            I18n.selector()),
        BorderLayout.EAST);
    main.add(top, BorderLayout.NORTH);
    body.setBackground(BG);
    body.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
    main.add(body);
    navigate("Dashboard");
    I18n.bindWindow(this);
  }

  private void navigate(String screen) {
    title.setText(
        switch (screen) {
          case "Students" -> "Student Management";
          case "Teachers" -> "Teacher Management";
          default -> screen;
        });
    navigation.forEach((s, b) -> b.setBackground(s.equals(screen) ? TEAL : NAVY));
    body.removeAll();
    switch (screen) {
      case "Dashboard" -> dashboard();
      case "Students" -> body.add(new RecordsPanel(service, "students"));
      case "Teachers" -> {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Teacher Records", new RecordsPanel(service, "teachers"));
        tabs.addTab("Teacher Assignments", new RecordsPanel(service, "assignments"));
        body.add(tabs);
      }
      case "Student / Parent Logins" -> body.add(new PortalAccountsPanel(service));
      case "Classes and Subjects" -> {
        JTabbedPane tabs = new JTabbedPane();
        for (String t : new String[] {"classes", "sections", "subjects", "assignments"})
          tabs.addTab(
              t.substring(0, 1).toUpperCase() + t.substring(1), new RecordsPanel(service, t));
        body.add(tabs);
      }
      case "Attendance" -> body.add(new AttendancePanel(service));
      case "Marks and Results" -> body.add(new MarksPanel(service));
      case "Library" -> body.add(new LibraryPanel(service));
      case "Assigned Classes" -> {
        JPanel card = card("Your assigned classes and subjects");
        var model = model("Class / Section", "Subject");
        card.add(new JScrollPane(table(model)));
        body.add(card);
        work(
            this,
            service::assignedClasses,
            rows ->
                rows.forEach(
                    r -> model.addRow(new Object[] {r.get("class_section"), r.get("subject")})));
      }
    }
    body.revalidate();
    body.repaint();
  }

  private void dashboard() {
    JPanel page = panel(new BorderLayout(0, 20));
    page.add(
        banner(
            "Welcome, " + service.user().name() + "!",
            "Manage, teach, learn and grow.     Today: " + LocalDate.now()),
        BorderLayout.NORTH);
    JPanel center = panel(new BorderLayout(0, 20));
    JPanel stats = panel(new GridLayout(1, 3, 18, 0));
    String[] names =
        service.user().admin()
            ? new String[] {"Total Students", "Total Teachers", "Total Classes"}
            : new String[] {"Assigned Classes", "Teaching Assignments", "Your Role"};
    JLabel[] counts = new JLabel[3];
    Color[] colors = {new Color(221, 239, 255), new Color(223, 248, 235), new Color(255, 243, 219)};
    for (int i = 0; i < 3; i++) {
      JPanel c = card(names[i]);
      c.setBackground(colors[i]);
      counts[i] = label("…", 35);
      c.add(counts[i]);
      stats.add(c);
    }
    center.add(stats, BorderLayout.NORTH);
    JPanel lower = panel(new BorderLayout(0, 20));
    JPanel quick = card("Quick Actions");
    JPanel actions = row();
    for (String s :
        service.user().admin()
            ? new String[] {
              "Students", "Teachers", "Classes and Subjects", "Attendance", "Marks and Results"
            }
            : new String[] {"Assigned Classes", "Attendance", "Marks and Results"})
      actions.add(button(s, () -> navigate(s)));
    quick.add(actions);
    lower.add(quick, BorderLayout.NORTH);
    JPanel recent =
        card(service.user().admin() ? "Recent Student Records" : "Your Teaching Assignments");
    var model =
        service.user().admin()
            ? model("Student ID", "Name", "Roll", "Class / Section", "Guardian Phone")
            : model("Class / Section", "Subject");
    recent.add(new JScrollPane(table(model)));
    lower.add(recent);
    center.add(lower);
    page.add(center);
    body.add(page);
    work(
        this,
        () ->
            new Object[] {
              service.counts(),
              service.user().admin() ? service.records("students", "") : service.assignedClasses()
            },
        data -> {
          long[] n = (long[]) data[0];
          for (int i = 0; i < 3; i++)
            counts[i].setText(!service.user().admin() && i == 2 ? "Teacher" : String.valueOf(n[i]));
          @SuppressWarnings("unchecked")
          var rows = (java.util.List<java.util.Map<String, Object>>) data[1];
          rows.stream()
              .limit(service.user().admin() ? 5 : 100)
              .forEach(
                  r ->
                      model.addRow(
                          service.user().admin()
                              ? new Object[] {
                                r.get("student_code"),
                                r.get("name"),
                                r.get("roll"),
                                r.get("class_section"),
                                r.get("guardian_phone")
                              }
                              : new Object[] {r.get("class_section"), r.get("subject")}));
        });
  }
}
