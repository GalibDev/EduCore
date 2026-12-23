package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.nio.file.*;
import java.sql.SQLException;
import javax.swing.*;
import school.database.*;

/** First-run connection wizard and the login screen's editable connection settings. */
public final class DatabaseSetupDialog extends JDialog {
  private final JTextField host = new JTextField(24),
      port = new JTextField(24),
      database = new JTextField(24),
      username = new JTextField(24);
  private final JPasswordField password = new JPasswordField(24);
  private final JComboBox<String> security =
      new JComboBox<>(
          new String[] {
            "Encrypted (required)", "Verify server identity", "Local demo (no encryption)"
          });
  private final JLabel status =
      new JLabel("Enter the MySQL connection supplied by your school administrator.");
  private final Path configPath;
  private final Runnable onSaved;
  private boolean saved;

  public DatabaseSetupDialog(Window owner, Runnable onSaved) {
    super(owner, "EduCore — Database Setup", ModalityType.APPLICATION_MODAL);
    this.onSaved = onSaved;
    configPath = Configuration.path();
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    JPanel root = card("Connect to Your School Database");
    setContentPane(root);
    JPanel center = panel(new BorderLayout(0, 15));
    JLabel instructions =
        new JLabel(
            "<html>Use the same school server on every PC to share students, attendance and"
                + " results.<br>MySQL must already be running with the supplied schema"
                + " imported.<br>This setup checks the connection; it does not create or erase"
                + " school data.</html>");
    center.add(instructions, BorderLayout.NORTH);
    JPanel form = panel(new GridBagLayout());
    JComponent[] controls = {host, port, database, username, password, security};
    String[] labels = {
      "Server IP / Hostname",
      "Port",
      "Database Name",
      "Database Username",
      "Database Password",
      "Connection Security"
    };
    for (int i = 0; i < controls.length; i++) {
      GridBagConstraints gc = new GridBagConstraints();
      gc.gridx = 0;
      gc.gridy = i;
      gc.anchor = GridBagConstraints.WEST;
      gc.insets = new Insets(7, 0, 7, 18);
      form.add(new JLabel(labels[i] + " *"), gc);
      gc.gridx = 1;
      gc.fill = GridBagConstraints.HORIZONTAL;
      gc.weightx = 1;
      form.add(controls[i], gc);
    }
    center.add(form);
    JPanel details = panel(new GridLayout(0, 1, 0, 8));
    details.add(status);
    JLabel location =
        new JLabel(
            "<html>Settings are saved for this Windows user.<br>File: " + configPath + "</html>");
    location.setFont(location.getFont().deriveFont(11f));
    details.add(location);
    center.add(details, BorderLayout.SOUTH);
    root.add(center);
    root.add(
        row(
            button("Test Connection", () -> connect(false)),
            button("Save & Continue", () -> connect(true)),
            button("Cancel", this::dispose)),
        BorderLayout.SOUTH);
    DatabaseSettings settings = DatabaseSettings.defaults();
    if (Files.isRegularFile(configPath))
      try {
        settings = DatabaseSettings.from(Configuration.read(configPath));
      } catch (Exception e) {
        status.setText("Existing settings could not be read. Enter the correct server details.");
      }
    host.setText(settings.host());
    port.setText(String.valueOf(settings.port()));
    database.setText(settings.database());
    username.setText(settings.username());
    password.setText(settings.password());
    security.setSelectedIndex(
        "VERIFY_IDENTITY".equals(settings.sslMode())
            ? 1
            : "DISABLED".equals(settings.sslMode()) ? 2 : 0);
    details.add(I18n.selector());
    I18n.bindWindow(this);
    pack();
    setMinimumSize(new Dimension(720, getHeight()));
    setLocationRelativeTo(owner);
  }

  public boolean saved() {
    return saved;
  }

  private void connect(boolean persist) {
    final DatabaseSettings settings;
    char[] secret = password.getPassword();
    try {
      settings =
          new DatabaseSettings(
              host.getText().trim(),
              Integer.parseInt(I18n.asciiDigits(port.getText().trim())),
              database.getText().trim(),
              username.getText().trim(),
              new String(secret),
              switch (security.getSelectedIndex()) {
                case 1 -> "VERIFY_IDENTITY";
                case 2 -> "DISABLED";
                default -> "REQUIRED";
              });
      settings.validate();
    } catch (Exception e) {
      error(
          this,
          e instanceof NumberFormatException
              ? new IllegalArgumentException("Port must be a number between 1 and 65535.")
              : e);
      return;
    } finally {
      java.util.Arrays.fill(secret, '\0');
    }
    status.setForeground(INK);
    status.setText("Connecting to the school server…");
    work(
        this,
        () -> {
          try {
            Database.from(settings).verifySchoolSchema();
          } catch (SQLException e) {
            SwingUtilities.invokeLater(
                () -> status.setText("Connection failed. Check the details and try again."));
            String state = e.getSQLState() == null ? "" : e.getSQLState();
            if (state.startsWith("42"))
              throw new IllegalArgumentException(
                  "School schema is missing or outdated. For an existing database, run"
                      + " database/upgrade-1.2.0.sql as database administrator. For an empty"
                      + " database, import schema.sql and sample-data.sql. Do not reimport sample"
                      + " data into an existing school.",
                  e);
            if (state.startsWith("28"))
              throw new IllegalArgumentException(
                  "MySQL rejected the database username or password. Check the database account"
                      + " (this is not your app login).",
                  e);
            throw new IllegalArgumentException(
                "Connection failed. Check the server address, port, MySQL access, and selected"
                    + " security mode. No settings were changed.",
                e);
          }
          if (persist) Configuration.save(configPath, settings);
          return null;
        },
        unused -> {
          status.setForeground(TEAL);
          status.setText("Connection successful — school database is ready.");
          if (persist) {
            saved = true;
            password.setText("");
            dispose();
            if (onSaved != null) onSaved.run();
          }
        });
  }
}
