package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.util.prefs.Preferences;
import javax.swing.*;
import school.dao.SchoolDao;
import school.database.Database;
import school.service.SchoolService;

public final class LoginFrame extends JFrame {
  public LoginFrame() {
    super("School Management System");
    setDefaultCloseOperation(EXIT_ON_CLOSE);
    setSize(1240, 800);
    setMinimumSize(new Dimension(960, 650));
    setLocationRelativeTo(null);
    fitToDesktop(this, 1240, 800);
    JPanel root = new JPanel(new BorderLayout());
    root.setBackground(BG);
    setContentPane(root);
    JPanel art = new JPanel(new BorderLayout(20, 40));
    art.setBackground(NAVY);
    art.setPreferredSize(new Dimension(400, 0));
    art.setBorder(BorderFactory.createEmptyBorder(65, 35, 55, 35));
    JLabel heading =
        new JLabel(
            "<html><center>GREEN VALLEY<br>HIGH SCHOOL</center></html>", SwingConstants.CENTER);
    heading.setFont(new Font("Segoe UI", Font.BOLD, 30));
    heading.setForeground(Color.WHITE);
    art.add(heading, BorderLayout.NORTH);
    art.add(new JLabel(AppIcon.logo(300)));
    JLabel motto = new JLabel("Manage  ·  Teach  ·  Learn  ·  Grow", SwingConstants.CENTER);
    motto.setForeground(Color.WHITE);
    motto.setFont(new Font("Segoe UI", Font.PLAIN, 18));
    art.add(motto, BorderLayout.SOUTH);
    root.add(art, BorderLayout.WEST);
    JPanel right = panel(new GridBagLayout());
    right.setBorder(BorderFactory.createEmptyBorder(25, 35, 25, 35));
    root.add(right);
    JPanel content = panel(new BorderLayout(0, 25));
    JPanel header = panel(new GridLayout(2, 1, 0, 8));
    header.add(label("School Management System", 31));
    header.add(new JLabel("A Complete Solution for School Administration."));
    content.add(header, BorderLayout.NORTH);
    JPanel form = card("Sign In to Your Account");
    JPanel fields =
        new JPanel(new GridBagLayout()) {
          private int nextRow;

          @Override
          protected void addImpl(Component component, Object constraints, int index) {
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = 0;
            gc.gridy = nextRow++;
            gc.weightx = 1;
            gc.fill = GridBagConstraints.HORIZONTAL;
            gc.insets = new Insets(5, 0, 5, 0);
            super.addImpl(component, gc, -1);
          }
        };
    fields.setOpaque(false);
    fields.add(I18n.selector());
    fields.add(new JLabel("Choose your role and enter your credentials."));
    JToggleButton admin = new JToggleButton("Administrator", true),
        teacher = new JToggleButton("Teacher"),
        student = new JToggleButton("Student"),
        parent = new JToggleButton("Parent");
    ButtonGroup roles = new ButtonGroup();
    roles.add(admin);
    roles.add(teacher);
    roles.add(student);
    roles.add(parent);
    JPanel roleRow = panel(new GridLayout(2, 2, 10, 8));
    roleRow.add(admin);
    roleRow.add(teacher);
    roleRow.add(student);
    roleRow.add(parent);
    admin.setPreferredSize(new Dimension(200, 42));
    fields.add(roleRow);
    JTextField username =
        new JTextField(Preferences.userNodeForPackage(LoginFrame.class).get("username", ""));
    JPasswordField password = new JPasswordField();
    username.setPreferredSize(new Dimension(360, 40));
    password.setPreferredSize(new Dimension(360, 40));
    fields.add(label("Username", 15));
    fields.add(username);
    fields.add(label("Password", 15));
    fields.add(password);
    JCheckBox remember = new JCheckBox("Remember username");
    remember.setSelected(!username.getText().isEmpty());
    JCheckBox show = new JCheckBox("Show password");
    char echo = password.getEchoChar();
    show.addActionListener(e -> password.setEchoChar(show.isSelected() ? (char) 0 : echo));
    fields.add(row(remember, show));
    JButton sign =
        button(
            "Sign In",
            () -> {
              String name = username.getText().trim(),
                  role =
                      admin.isSelected()
                          ? "ADMIN"
                          : teacher.isSelected()
                              ? "TEACHER"
                              : student.isSelected() ? "STUDENT" : "PARENT";
              char[] secret = password.getPassword();
              if (name.isEmpty() || secret.length == 0) {
                java.util.Arrays.fill(secret, '\0');
                error(this, new IllegalArgumentException("Enter your username and password."));
                return;
              }
              work(
                  this,
                  () -> {
                    try {
                      SchoolDao dao = new SchoolDao(Database.configured());
                      return new SchoolService(dao, SchoolService.login(dao, name, secret, role));
                    } finally {
                      java.util.Arrays.fill(secret, '\0');
                    }
                  },
                  service -> {
                    Preferences.userNodeForPackage(LoginFrame.class)
                        .put("username", remember.isSelected() ? name : "");
                    password.setText("");
                    if (service.user().portal()) new FamilyPortalFrame(service).setVisible(true);
                    else new MainFrame(service).setVisible(true);
                    dispose();
                  });
            });
    fields.add(sign);
    fields.add(
        button("Database Settings", () -> new DatabaseSetupDialog(this, null).setVisible(true)));
    JButton help = new JButton("Need help signing in?");
    help.addActionListener(
        e ->
            Dialogs.showMessageDialog(
                this,
                "Ask your administrator to create or reset your account and student/child links.\n"
                    + "For the demonstration accounts, see README.md.\n"
                    + "Use Database Settings to connect to your school's MySQL server."));
    fields.add(help);
    form.add(fields);
    content.add(form);
    JLabel foot =
        new JLabel("Administrator • Teacher • Student • Parent — access is limited by role");
    foot.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    content.add(foot, BorderLayout.SOUTH);
    right.add(content);
    getRootPane().setDefaultButton(sign);
    I18n.bindWindow(this);
  }
}
