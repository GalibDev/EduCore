package school.ui;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.Preferences;
import javax.swing.*;
import javax.swing.table.*;

/** Presentation-only localization. Input values, IDs, model values and SQL remain unchanged. */
public final class I18n {
  private static final Map<String, String> BN = new LinkedHashMap<>();
  private static final Set<Window> WINDOWS = Collections.newSetFromMap(new WeakHashMap<>());
  private static final Set<JComboBox<String>> SELECTORS =
      Collections.newSetFromMap(new WeakHashMap<>());
  private static String language =
      System.getProperty(
          "school.language", Preferences.userNodeForPackage(I18n.class).get("language", "en"));
  private static final String SOURCE = "i18n.source",
      BOUND = "i18n.bound",
      UPDATING = "i18n.updating";

  static {
    try (var input = I18n.class.getResourceAsStream("/school/ui/bn.tsv")) {
      if (input == null) throw new IllegalStateException("Bengali translations missing");
      try (var reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
        String line;
        while ((line = reader.readLine()) != null) {
          if (line.isBlank() || line.startsWith("#")) continue;
          String[] pair = line.split("\t", 2);
          if (pair.length != 2
              || BN.put(pair[0].replace("\\n", "\n"), pair[1].replace("\\n", "\n")) != null)
            throw new IllegalStateException("Invalid or duplicate translation: " + line);
        }
      }
    } catch (IOException e) {
      throw new ExceptionInInitializerError(e);
    }
  }

  private I18n() {}

  public static boolean bengali() {
    return "bn".equals(language);
  }

  /** Bengali keyboard digits are accepted for numeric/date inputs without touching names or IDs. */
  public static String asciiDigits(String value) {
    StringBuilder normalized = new StringBuilder(value.length());
    for (char c : value.toCharArray())
      normalized.append(c >= '০' && c <= '৯' ? (char) ('0' + c - '০') : c);
    return normalized.toString();
  }

  public static String language() {
    return language;
  }

  public static Map<String, String> translations() {
    return Collections.unmodifiableMap(BN);
  }

  public static String text(String source) {
    if (source == null || !bengali()) return source;
    String exact = BN.get(source);
    if (exact != null) return exact;
    if (source.startsWith("Books: "))
      return source.replace("Books: ", "বই: ").replace(" | Available copies: ", " | উপলব্ধ কপি: ");
    if (source.startsWith("<html>Present:")
        || source.startsWith("<html>Total Students:")
        || source.startsWith("Recorded: ")
        || source.startsWith("Total: ")) {
      String result = source;
      for (String key :
          List.of(
              "Attendance Rate:",
              "Total Students:",
              "Class Average:",
              "Recorded:",
              "Present:",
              "Absent:",
              "Passed:",
              "Failed:",
              "Incomplete:",
              "Total:",
              "Grade:",
              "Rate:")) result = result.replace(key, text(key));
      result =
          result
              .replace("   |   Pass   |", "   |   পাস   |")
              .replace("   |   Fail   |", "   |   ফেল   |")
              .replace("   |   Incomplete   |", "   |   অসম্পূর্ণ   |");
      return result;
    }
    if (source.endsWith(" is required."))
      return text(source.substring(0, source.length() - 13)) + " আবশ্যক।";
    if (source.endsWith(" *")) return text(source.substring(0, source.length() - 2)) + " *";
    if (source.endsWith(" (optional)"))
      return text(source.substring(0, source.length() - 11)) + " (ঐচ্ছিক)";
    for (var entry : BN.entrySet()) {
      if (!entry.getKey().contains("{0}")) continue;
      String[] parts = entry.getKey().split("\\{0\\}", -1);
      if (parts.length == 2
          && source.startsWith(parts[0])
          && source.endsWith(parts[1])
          && source.length() >= parts[0].length() + parts[1].length())
        return entry
            .getValue()
            .replace(
                "{0}", source.substring(parts[0].length(), source.length() - parts[1].length()));
    }
    return source;
  }

  public static String format(String source, Object... values) {
    String result = text(source);
    for (int i = 0; i < values.length; i++)
      result = result.replace("{" + i + "}", String.valueOf(values[i]));
    return result;
  }

  public static void setLanguage(String selected) {
    setLanguage(selected, true);
  }

  public static void setLanguage(String selected, boolean persist) {
    if (!Set.of("en", "bn").contains(selected))
      throw new IllegalArgumentException("Unsupported language");
    language = selected;
    if (persist) Preferences.userNodeForPackage(I18n.class).put("language", selected);
    String[] keys = {
      "OptionPane.okButtonText",
      "OptionPane.cancelButtonText",
      "OptionPane.yesButtonText",
      "OptionPane.noButtonText"
    };
    String[] values = {"OK", "Cancel", "Yes", "No"};
    for (int i = 0; i < keys.length; i++) UIManager.put(keys[i], text(values[i]));
    for (var selector : List.copyOf(SELECTORS)) selector.setSelectedIndex(bengali() ? 1 : 0);
    for (Window window : List.copyOf(WINDOWS)) {
      apply(window);
      window.invalidate();
      window.validate();
      window.repaint();
    }
  }

  public static JPanel selector() {
    JComboBox<String> choices = new JComboBox<>(new String[] {"English", "বাংলা"});
    choices.setSelectedIndex(bengali() ? 1 : 0);
    choices.setFont(new Font("Nirmala UI", Font.PLAIN, 14));
    SELECTORS.add(choices);
    choices.addActionListener(
        e -> {
          String selected = choices.getSelectedIndex() == 1 ? "bn" : "en";
          if (!selected.equals(language)) setLanguage(selected);
        });
    JLabel caption = new JLabel("Language / ভাষা");
    caption.setFont(new Font("Nirmala UI", Font.PLAIN, 14));
    JPanel row = Theme.row(caption, choices);
    return row;
  }

  public static void bindWindow(Window window) {
    AppIcon.install(window);
    WINDOWS.add(window);
    apply(window);
  }

  public static void literal(JComponent component) {
    component.putClientProperty("i18n.literal", true);
  }

  private static void updateText(JComponent component, Consumer<String> setter) {
    component.putClientProperty(UPDATING, true);
    try {
      setter.accept(text((String) component.getClientProperty(SOURCE)));
    } finally {
      component.putClientProperty(UPDATING, false);
    }
  }

  private static void bindText(JComponent component, String source, Consumer<String> setter) {
    if (Boolean.TRUE.equals(component.getClientProperty("i18n.literal"))) return;
    if (!Boolean.TRUE.equals(component.getClientProperty(BOUND))) {
      component.putClientProperty(BOUND, true);
      component.putClientProperty(SOURCE, source);
      component.addPropertyChangeListener(
          "text",
          e -> {
            if (!Boolean.TRUE.equals(component.getClientProperty(UPDATING))) {
              component.putClientProperty(SOURCE, e.getNewValue());
              updateText(component, setter);
            }
          });
    }
    updateText(component, setter);
  }

  public static String status(Object value) {
    return value == null ? null : text(value.toString());
  }

  public static boolean statusColumn(String name) {
    return Set.of("Attendance", "Status", "Result", "Gender", "Role").contains(name);
  }

  public static void apply(Component component) {
    if (component instanceof CellRendererPane) return;
    Font font = component.getFont();
    if (font != null) {
      if (component instanceof JComponent jc) {
        if (jc.getClientProperty("i18n.font") == null) jc.putClientProperty("i18n.font", font);
        Font original = (Font) jc.getClientProperty("i18n.font");
        component.setFont(
            bengali() ? new Font("Nirmala UI", original.getStyle(), original.getSize()) : original);
      }
    }
    if (component instanceof JLabel label) bindText(label, label.getText(), label::setText);
    else if (component instanceof AbstractButton button)
      bindText(button, button.getText(), button::setText);
    if (component instanceof Window window) {
      if (window instanceof RootPaneContainer root) {
        JRootPane pane = root.getRootPane();
        String title =
            window instanceof JFrame f
                ? f.getTitle()
                : window instanceof JDialog d ? d.getTitle() : null;
        if (pane.getClientProperty("i18n.title") == null)
          pane.putClientProperty("i18n.title", title);
        String translated = text((String) pane.getClientProperty("i18n.title"));
        if (window instanceof JFrame f) f.setTitle(translated);
        if (window instanceof JDialog d) d.setTitle(translated);
      }
    }
    if (component instanceof JTabbedPane tabs) {
      @SuppressWarnings("unchecked")
      List<String> originals = (List<String>) tabs.getClientProperty("i18n.tabs");
      if (originals == null) {
        originals = new ArrayList<>();
        for (int i = 0; i < tabs.getTabCount(); i++) originals.add(tabs.getTitleAt(i));
        tabs.putClientProperty("i18n.tabs", originals);
      }
      for (int i = 0; i < Math.min(originals.size(), tabs.getTabCount()); i++)
        tabs.setTitleAt(i, text(originals.get(i)));
    }
    if (component instanceof JTable table) {
      for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
        TableColumn column = table.getColumnModel().getColumn(i);
        column.setHeaderValue(text(table.getModel().getColumnName(column.getModelIndex())));
      }
      table.getTableHeader().repaint();
    }
    if (component instanceof JComboBox<?> combo
        && !SELECTORS.contains(combo)
        && combo.getClientProperty("i18n.renderer") == null) {
      combo.putClientProperty("i18n.renderer", true);
      ListCellRenderer<? super Object> renderer =
          (ListCellRenderer<? super Object>) combo.getRenderer();
      ((JComboBox<Object>) combo)
          .setRenderer(
              (list, value, index, selected, focus) -> {
                Component rendered =
                    renderer.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof String s && rendered instanceof JLabel label)
                  label.setText(text(s));
                if (bengali())
                  rendered.setFont(
                      new Font(
                          "Nirmala UI",
                          rendered.getFont().getStyle(),
                          rendered.getFont().getSize()));
                return rendered;
              });
    }
    if (component instanceof JTextField field) {
      Object placeholder = field.getClientProperty("JTextField.placeholderText");
      if (placeholder instanceof String) {
        if (field.getClientProperty("i18n.placeholder") == null)
          field.putClientProperty("i18n.placeholder", placeholder);
        field.putClientProperty(
            "JTextField.placeholderText",
            text((String) field.getClientProperty("i18n.placeholder")));
      }
    }
    if (component instanceof Container container) {
      if (component instanceof JComponent jc && jc.getClientProperty("i18n.container") == null) {
        jc.putClientProperty("i18n.container", true);
        container.addContainerListener(
            new ContainerAdapter() {
              @Override
              public void componentAdded(ContainerEvent e) {
                apply(e.getChild());
              }
            });
      }
      for (Component child : container.getComponents()) apply(child);
    }
  }
}
