package school.ui;

import java.awt.*;
import java.sql.SQLException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;

public final class Theme {
  private static final java.util.Map<Window, Integer> BUSY = new java.util.WeakHashMap<>();
  public static final Color NAVY = new Color(10, 38, 68),
      TEAL = new Color(0, 145, 137),
      BG = new Color(247, 250, 254),
      INK = new Color(12, 34, 66),
      LINE = new Color(211, 224, 239);

  public static JLabel label(String s, int size) {
    JLabel l = new JLabel(s);
    l.setFont(new Font("Segoe UI", Font.BOLD, size));
    l.setForeground(INK);
    return l;
  }

  public static JPanel panel(LayoutManager layout) {
    JPanel p = new JPanel(layout);
    p.setOpaque(false);
    return p;
  }

  public static JPanel card(String title) {
    JPanel p = new JPanel(new BorderLayout(12, 15));
    p.setBackground(Color.WHITE);
    p.setBorder(new CompoundBorder(new LineBorder(LINE, 1, true), new EmptyBorder(18, 18, 18, 18)));
    if (title != null) p.add(label(title, 21), BorderLayout.NORTH);
    return p;
  }

  public static JButton button(String title, Runnable action) {
    JButton b = new JButton(title);
    b.setBackground(TEAL);
    b.setForeground(Color.WHITE);
    b.setFont(new Font("Segoe UI", Font.BOLD, 15));
    b.setFocusPainted(false);
    b.setMargin(new Insets(10, 18, 10, 18));
    b.addActionListener(e -> action.run());
    return b;
  }

  public static JPanel row(Component... components) {
    JPanel p = panel(new FlowLayout(FlowLayout.LEFT, 12, 4));
    for (Component c : components) p.add(c);
    return p;
  }

  public static JTable table(DefaultTableModel model) {
    JTable t = new JTable(model);
    t.setRowHeight(36);
    t.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    t.setSelectionBackground(new Color(205, 242, 236));
    t.setSelectionForeground(INK);
    t.setGridColor(LINE);
    t.setShowGrid(true);
    t.setFillsViewportHeight(true);
    t.setAutoCreateRowSorter(true);
    t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    t.getTableHeader().setBackground(new Color(25, 64, 102));
    t.getTableHeader().setForeground(Color.WHITE);
    t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
    t.getTableHeader().setPreferredSize(new Dimension(0, 40));
    for (int i = 0; i < model.getColumnCount(); i++) {
      String name = model.getColumnName(i);
      t.getColumnModel()
          .getColumn(i)
          .setPreferredWidth(
              name.contains("Name") ? 210 : name.equals("Roll") || name.equals("Grade") ? 65 : 130);
    }
    t.setDefaultRenderer(
        Object.class,
        new DefaultTableCellRenderer() {
          @Override
          public Component getTableCellRendererComponent(
              JTable table, Object v, boolean selected, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(table, v, selected, focus, r, c);
            if (I18n.statusColumn(
                table.getModel().getColumnName(table.convertColumnIndexToModel(c))))
              setText(I18n.status(v));
            if (I18n.bengali()) setFont(new Font("Nirmala UI", Font.PLAIN, 14));
            if (!selected) setBackground(r % 2 == 0 ? Color.WHITE : new Color(241, 245, 249));
            setToolTipText(v == null ? null : v.toString());
            setBorder(new EmptyBorder(0, 10, 0, 6));
            return this;
          }
        });
    return t;
  }

  public static DefaultTableModel model(String... columns) {
    return new DefaultTableModel(columns, 0) {
      @Override
      public boolean isCellEditable(int r, int c) {
        return false;
      }
    };
  }

  public static JPanel banner(String title, String description) {
    JPanel p = new JPanel(new BorderLayout(18, 8));
    p.setBackground(new Color(234, 243, 254));
    p.setBorder(new CompoundBorder(new LineBorder(LINE, 1, true), new EmptyBorder(18, 22, 18, 22)));
    p.add(new SchoolArt(), BorderLayout.WEST);
    JPanel text = panel(new GridLayout(2, 1, 0, 6));
    text.add(label(title, 26));
    JLabel d = new JLabel(description);
    d.setFont(new Font("Segoe UI", Font.PLAIN, 16));
    d.setForeground(new Color(50, 81, 118));
    text.add(d);
    p.add(text);
    return p;
  }

  public static void error(Component parent, Throwable e) {
    while (e.getCause() != null
        && (e instanceof java.util.concurrent.ExecutionException
            || e instanceof RuntimeException
                && !(e instanceof IllegalArgumentException)
                && !(e instanceof SecurityException))) e = e.getCause();
    String message = e.getMessage();
    if (e instanceof SQLException s) {
      String state = s.getSQLState() == null ? "" : s.getSQLState();
      message =
          state.startsWith("23")
              ? "This change conflicts with existing records. Use a unique identifier, roll,"
                  + " username or assignment. Referenced records cannot be deleted."
              : state.startsWith("42")
                  ? "Database schema is missing or outdated. Existing installations need"
                      + " database/upgrade-1.4.0.sql; versions before 1.2.0 also need"
                      + " upgrade-1.2.0.sql first. Import schema.sql and sample-data.sql only"
                      + " into an empty database."
                  : state.startsWith("08")
                      ? "Cannot connect to MySQL. Check the server, database configuration and"
                          + " credentials."
                      : "The database could not complete this operation. Check its configuration"
                          + " and schema. SQL state: "
                          + state;
    }
    if (e instanceof java.time.format.DateTimeParseException)
      message = "Enter a valid date in YYYY-MM-DD format.";
    if (e instanceof NumberFormatException)
      message = "Enter valid numeric marks and select all required items.";
    Dialogs.showMessageDialog(
        parent,
        message == null ? "The operation could not be completed." : message,
        "Unable to complete action",
        JOptionPane.ERROR_MESSAGE);
  }

  public static <T> void work(Component owner, Callable<T> task, Consumer<T> done) {
    Window w = owner instanceof Window ? (Window) owner : SwingUtilities.getWindowAncestor(owner);
    Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    if (w instanceof RootPaneContainer root) {
      if (!BUSY.containsKey(w)) {
        JPanel glass = new JPanel(new GridBagLayout());
        glass.setOpaque(false);
        glass.setFocusable(true);
        glass.addMouseListener(new java.awt.event.MouseAdapter() {});
        glass.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {});
        JLabel loading = new JLabel("  Working…  ");
        loading.setOpaque(true);
        loading.setBackground(NAVY);
        loading.setForeground(Color.WHITE);
        loading.setBorder(new EmptyBorder(12, 20, 12, 20));
        glass.add(loading);
        root.setGlassPane(glass);
      }
      BUSY.merge(w, 1, Integer::sum);
      Component glass = root.getGlassPane();
      glass.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
      glass.setVisible(true);
      glass.requestFocusInWindow();
    }
    new SwingWorker<T, Void>() {
      protected T doInBackground() throws Exception {
        return task.call();
      }

      protected void done() {
        if (w instanceof RootPaneContainer root) {
          int pending = BUSY.getOrDefault(w, 1) - 1;
          if (pending == 0) {
            BUSY.remove(w);
            root.getGlassPane().setVisible(false);
            if (focus != null) focus.requestFocusInWindow();
          } else BUSY.put(w, pending);
        }
        try {
          done.accept(get());
        } catch (Exception e) {
          error(owner, e);
        }
      }
    }.execute();
  }

  public static void fitToDesktop(JFrame frame, int width, int height) {
    Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
    frame.setSize(Math.min(width, bounds.width), Math.min(height, bounds.height));
    frame.setLocationRelativeTo(null);
  }

  /** Code-native school illustration echoes the school artwork in the supplied mockups. */
  public static class SchoolArt extends JComponent {
    public SchoolArt() {
      setPreferredSize(new Dimension(112, 70));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
      Graphics2D g = (Graphics2D) graphics.create();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      double scale = Math.min(getWidth() / 112.0, getHeight() / 70.0);
      g.scale(scale, scale);
      g.setColor(new Color(182, 219, 245));
      g.fillRoundRect(0, 0, 112, 70, 15, 15);
      g.setColor(new Color(98, 172, 108));
      g.fillOval(0, 52, 112, 26);
      g.setColor(new Color(242, 199, 108));
      g.fillRect(18, 28, 78, 34);
      g.setColor(new Color(236, 174, 71));
      g.fillRect(43, 18, 28, 44);
      g.setColor(NAVY);
      g.fillPolygon(new int[] {12, 57, 102}, new int[] {29, 5, 29}, 3);
      g.setColor(Color.WHITE);
      g.fillOval(50, 19, 14, 14);
      g.setColor(TEAL);
      g.drawLine(57, 22, 57, 27);
      g.drawLine(57, 27, 61, 27);
      g.setColor(new Color(70, 136, 177));
      for (int x = 25; x < 94; x += 14) for (int y = 36; y < 55; y += 12) g.fillRect(x, y, 7, 8);
      g.setColor(NAVY);
      g.fillRect(52, 46, 12, 16);
      g.dispose();
    }
  }
}
