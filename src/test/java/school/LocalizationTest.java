package school;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.*;
import org.junit.jupiter.api.*;
import school.ui.*;

class LocalizationTest {
  private String previous;

  @Test
  void bengaliDigitsAreAcceptedWithoutRewritingNames() {
    assertEquals(89.5, Double.parseDouble(I18n.asciiDigits("৮৯.৫")));
    assertEquals(
        java.time.LocalDate.of(2026, 12, 21),
        java.time.LocalDate.parse(I18n.asciiDigits("২০২৬-১২-২১")));
    assertEquals(3306, Integer.parseInt(I18n.asciiDigits("৩৩০৬")));
    assertEquals("আরাফাত রহমান", I18n.asciiDigits("আরাফাত রহমান"));
  }

  @BeforeEach
  void remember() {
    previous = I18n.language();
  }

  @AfterEach
  void restore() throws Exception {
    SwingUtilities.invokeAndWait(() -> I18n.setLanguage(previous, false));
  }

  @Test
  void catalogueLoadsAndEveryTranslationContainsBengali() {
    assertTrue(I18n.translations().size() > 200);
    I18n.translations()
        .forEach(
            (key, value) -> {
              assertTrue(value.codePoints().anyMatch(c -> c >= 0x0980 && c <= 0x09ff), key);
              assertEquals(key.contains("{0}"), value.contains("{0}"), key);
            });
  }

  @Test
  void messagesAndDynamicSummariesTranslateWithoutChangingNumbersOrNames() {
    I18n.setLanguage("bn", false);
    assertEquals("স্বাগতম, Arafat Rahman!", I18n.text("Welcome, Arafat Rahman!"));
    assertEquals("মোট 8টি রেকর্ড দেখানো হচ্ছে", I18n.text("Showing 8 records"));
    assertEquals("নাম আবশ্যক।", I18n.text("name is required."));
    String summary =
        I18n.text(
            "<html>Present: 3<br>Absent: 2<br>Total Students: 5<br>Attendance Rate: 60.00%</html>");
    assertTrue(summary.contains("উপস্থিত: 3"));
    assertTrue(summary.contains("60.00%"));
    assertFalse(summary.contains("Present"));
    assertEquals("S1001", I18n.text("S1001"));
    I18n.setLanguage("en", false);
    assertEquals("Welcome, Arafat Rahman!", I18n.text("Welcome, Arafat Rahman!"));
  }

  @Test
  void liveSwitchRestoresLabelsAndKeepsInputAndCanonicalSelections() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          I18n.setLanguage("en", false);
          JPanel root = new JPanel();
          JLabel label = new JLabel("Dashboard"), literal = new JLabel("Teacher");
          I18n.literal(literal);
          JTextField input = new JTextField("Teacher");
          JPasswordField password = new JPasswordField("Secret123");
          JComboBox<String> gender = new JComboBox<>(new String[] {"Male", "Female"});
          root.add(label);
          root.add(literal);
          root.add(input);
          root.add(password);
          root.add(gender);
          I18n.apply(root);
          I18n.setLanguage("bn", false);
          I18n.apply(root);
          assertEquals("ড্যাশবোর্ড", label.getText());
          assertEquals("Teacher", literal.getText());
          assertEquals("Teacher", input.getText());
          assertArrayEquals("Secret123".toCharArray(), password.getPassword());
          assertEquals("Male", gender.getSelectedItem());
          var renderer = (ListCellRenderer<Object>) gender.getRenderer();
          JLabel painted =
              (JLabel)
                  renderer.getListCellRendererComponent(new JList<>(), "Male", 0, false, false);
          assertEquals("পুরুষ", painted.getText());
          label.setText("Attendance");
          assertEquals("উপস্থিতি", label.getText());
          JLabel added = new JLabel("Save");
          root.add(added);
          assertEquals("সংরক্ষণ", added.getText());
          I18n.setLanguage("en", false);
          I18n.apply(root);
          assertEquals("Attendance", label.getText());
          assertEquals("Save", added.getText());
          assertEquals("Male", gender.getSelectedItem());
        });
  }

  @Test
  void tableHeadersAndStatusesTranslateWithoutMutatingModelOrStudentNames() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          I18n.setLanguage("bn", false);
          DefaultTableModel model = Theme.model("Student Name", "Attendance");
          model.addRow(new Object[] {"Present", "Absent"});
          JTable table = Theme.table(model);
          I18n.apply(table);
          assertEquals("শিক্ষার্থীর নাম", table.getColumnModel().getColumn(0).getHeaderValue());
          assertEquals("Student Name", model.getColumnName(0));
          assertEquals("Absent", model.getValueAt(0, 1));
          JLabel name = (JLabel) table.prepareRenderer(table.getCellRenderer(0, 0), 0, 0);
          assertEquals("Present", name.getText());
          JLabel status = (JLabel) table.prepareRenderer(table.getCellRenderer(0, 1), 0, 1);
          assertEquals("অনুপস্থিত", status.getText());
          I18n.setLanguage("en", false);
          I18n.apply(table);
          assertEquals("Attendance", table.getColumnModel().getColumn(1).getHeaderValue());
          assertEquals("Absent", model.getValueAt(0, 1));
        });
  }

  @Test
  void tabsAndPlaceholdersRestoreAndInvalidLanguagesAreRejected() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          I18n.setLanguage("en", false);
          JTabbedPane tabs = new JTabbedPane();
          JTextField search = new JTextField();
          search.putClientProperty("JTextField.placeholderText", "Search by name or identifier…");
          tabs.addTab("Attendance", search);
          I18n.apply(tabs);
          I18n.setLanguage("bn", false);
          I18n.apply(tabs);
          assertEquals("উপস্থিতি", tabs.getTitleAt(0));
          assertEquals(
              "নাম বা আইডি দিয়ে খুঁজুন…", search.getClientProperty("JTextField.placeholderText"));
          I18n.setLanguage("en", false);
          I18n.apply(tabs);
          assertEquals("Attendance", tabs.getTitleAt(0));
          assertEquals(
              "Search by name or identifier…",
              search.getClientProperty("JTextField.placeholderText"));
          assertThrows(IllegalArgumentException.class, () -> I18n.setLanguage("xx", false));
        });
  }

  @Test
  void bindingAWindowSupportsSwitchWithoutRebuildingOrDroppingUnsavedText() throws Exception {
    if (GraphicsEnvironment.isHeadless()) return;
    SwingUtilities.invokeAndWait(
        () -> {
          I18n.setLanguage("en", false);
          JFrame window = new JFrame("School Management System");
          JPanel root = new JPanel();
          JLabel label = new JLabel("Username");
          JTextField draft = new JTextField("Draft student name");
          root.add(label);
          root.add(draft);
          window.setContentPane(root);
          I18n.bindWindow(window);
          try {
            I18n.setLanguage("bn", false);
            assertEquals("স্কুল ম্যানেজমেন্ট সিস্টেম", window.getTitle());
            assertEquals("ইউজারনেম", label.getText());
            assertEquals("Draft student name", draft.getText());
            I18n.setLanguage("en", false);
            assertEquals("School Management System", window.getTitle());
            assertEquals("Username", label.getText());
          } finally {
            window.dispose();
          }
        });
  }
}
