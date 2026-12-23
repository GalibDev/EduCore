package school.ui;

import static school.ui.Theme.*;

import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import school.model.Choice;
import school.service.*;

public final class LibraryPanel extends JPanel {
  private final LibraryService library;
  private final boolean admin;
  private final JTextField search = new JTextField(22), loanSearch = new JTextField(22);
  private final JCheckBox overdue = new JCheckBox("Overdue only");
  private final DefaultTableModel
      booksModel =
          model(
              "Book Code", "Book Title", "Author", "ISBN", "Total Copies", "On Loan", "Available"),
      loansModel =
          model(
              "Book Code",
              "Book Title",
              "Student ID",
              "Student Name",
              "Issued Date",
              "Due Date",
              "Returned Date",
              "Status");
  private final JTable books = table(booksModel), loans = table(loansModel);
  private List<Map<String, Object>> bookRows = List.of(), loanRows = List.of();
  private final JLabel summary = new JLabel();

  public LibraryPanel(SchoolService service) {
    super(new BorderLayout(0, 15));
    setOpaque(false);
    library = service.library();
    admin = service.user().admin();
    JPanel top = panel(new BorderLayout(0, 12));
    top.add(
        banner("Library", "Browse books, check available copies and manage student borrowing."),
        BorderLayout.NORTH);
    JPanel actions =
        row(search, button("Search", this::loadBooks), button("Refresh", this::refresh));
    search.putClientProperty(
        "JTextField.placeholderText", "Search by book code, title, author or ISBN…");
    search.addActionListener(e -> loadBooks());
    JPanel toolbar = panel(new GridLayout(0, 1, 0, 6));
    toolbar.add(actions);
    if (admin) {
      toolbar.add(
          row(
              button("Add Book", () -> edit(null)),
              button("Edit Book", () -> selectedBook(false)),
              button("Delete Book", () -> selectedBook(true)),
              button("Issue Book", this::issue)));
    }
    top.add(toolbar);
    add(top, BorderLayout.NORTH);
    if (admin) {
      JTabbedPane tabs = new JTabbedPane();
      tabs.addTab("Book Catalogue", new JScrollPane(books));
      JPanel loanPanel = panel(new BorderLayout(0, 12));
      loanPanel.add(
          row(
              loanSearch,
              overdue,
              button("Search", this::loadLoans),
              button("Return Selected Book", this::returnBook)),
          BorderLayout.NORTH);
      loanPanel.add(new JScrollPane(loans));
      loanSearch.putClientProperty("JTextField.placeholderText", "Search by student or book…");
      loanSearch.addActionListener(e -> loadLoans());
      overdue.addActionListener(e -> loadLoans());
      tabs.addTab("Loans & Returns", loanPanel);
      add(tabs);
    } else add(new JScrollPane(books));
    add(summary, BorderLayout.SOUTH);
    refresh();
  }

  private void refresh() {
    loadBooks();
    if (admin) loadLoans();
  }

  private void loadBooks() {
    String term = search.getText();
    work(
        this,
        () -> library.books(term),
        rows -> {
          bookRows = rows;
          booksModel.setRowCount(0);
          long available = 0;
          for (var row : rows) {
            booksModel.addRow(
                new Object[] {
                  row.get("book_code"),
                  row.get("title"),
                  row.get("author"),
                  row.get("isbn"),
                  row.get("total_copies"),
                  row.get("on_loan"),
                  row.get("available")
                });
            available += SchoolService.number(row, "available");
          }
          summary.setText("Books: " + rows.size() + " | Available copies: " + available);
        });
  }

  private void loadLoans() {
    String term = loanSearch.getText();
    boolean onlyOverdue = overdue.isSelected();
    work(
        this,
        () -> library.loans(term, onlyOverdue),
        rows -> {
          loanRows = rows;
          loansModel.setRowCount(0);
          for (var row : rows)
            loansModel.addRow(
                new Object[] {
                  row.get("book_code"),
                  row.get("title"),
                  row.get("student_code"),
                  row.get("student_name"),
                  row.get("issued_date"),
                  row.get("due_date"),
                  row.get("returned_date"),
                  row.get("status")
                });
        });
  }

  private Map<String, Object> selectedBook() {
    int index = books.getSelectedRow();
    if (index < 0) throw new IllegalArgumentException("Select a book from the catalogue first.");
    return bookRows.get(books.convertRowIndexToModel(index));
  }

  private void selectedBook(boolean remove) {
    try {
      var book = selectedBook();
      if (!remove) {
        edit(book);
        return;
      }
      if (Dialogs.showConfirmDialog(
              this,
              "Delete this book? Books with loan history cannot be deleted.",
              "Delete Book",
              JOptionPane.YES_NO_OPTION)
          == JOptionPane.YES_OPTION)
        work(
            this,
            () -> {
              library.deleteBook(SchoolService.number(book, "id"));
              return null;
            },
            ignored -> {
              Dialogs.showMessageDialog(this, "Book deleted.");
              refresh();
            });
    } catch (Exception e) {
      error(this, e);
    }
  }

  private void edit(Map<String, Object> book) {
    JDialog dialog =
        new JDialog(
            SwingUtilities.getWindowAncestor(this),
            book == null ? "Add Book" : "Edit Book",
            Dialog.ModalityType.APPLICATION_MODAL);
    JPanel root = card("Book Details");
    dialog.setContentPane(root);
    String[] keys = {"book_code", "title", "author", "isbn", "total_copies"},
        labels = {"Book Code *", "Book Title *", "Author *", "ISBN (optional)", "Total Copies *"};
    JTextField[] controls = new JTextField[keys.length];
    JPanel form = panel(new GridBagLayout());
    for (int i = 0; i < keys.length; i++) {
      controls[i] =
          new JTextField(
              book == null
                  ? (i == 4 ? "1" : "")
                  : String.valueOf(book.get(keys[i]) == null ? "" : book.get(keys[i])),
              26);
      GridBagConstraints gc = new GridBagConstraints();
      gc.gridx = 0;
      gc.gridy = i;
      gc.insets = new Insets(8, 0, 8, 18);
      gc.anchor = GridBagConstraints.WEST;
      form.add(new JLabel(labels[i]), gc);
      gc.gridx = 1;
      gc.weightx = 1;
      gc.fill = GridBagConstraints.HORIZONTAL;
      form.add(controls[i], gc);
    }
    root.add(form);
    root.add(
        row(
            button(
                "Save",
                () -> {
                  try {
                    Long id = book == null ? null : SchoolService.number(book, "id");
                    String code = controls[0].getText(),
                        title = controls[1].getText(),
                        author = controls[2].getText(),
                        isbn = controls[3].getText();
                    int copies = Integer.parseInt(I18n.asciiDigits(controls[4].getText().trim()));
                    work(
                        dialog,
                        () -> {
                          library.saveBook(id, code, title, author, isbn, copies);
                          return null;
                        },
                        ignored -> {
                          dialog.dispose();
                          Dialogs.showMessageDialog(this, "Book saved successfully.");
                          refresh();
                        });
                  } catch (NumberFormatException e) {
                    error(dialog, new IllegalArgumentException("Enter a valid number of copies."));
                  }
                }),
            button("Cancel", dialog::dispose)),
        BorderLayout.SOUTH);
    I18n.bindWindow(dialog);
    dialog.pack();
    dialog.setMinimumSize(new Dimension(520, dialog.getHeight()));
    dialog.setLocationRelativeTo(this);
    dialog.setVisible(true);
  }

  private void issue() {
    try {
      var book = selectedBook();
      if (SchoolService.number(book, "available") == 0)
        throw new IllegalArgumentException("No copies are available for this book.");
      work(
          this,
          library::students,
          students -> {
            if (students.isEmpty()) {
              error(
                  this, new IllegalArgumentException("Add student records before issuing a book."));
              return;
            }
            JDialog dialog =
                new JDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "Issue Book",
                    Dialog.ModalityType.APPLICATION_MODAL);
            JPanel root = card("Issue Book");
            dialog.setContentPane(root);
            JLabel title = new JLabel(book.get("book_code") + " - " + book.get("title"));
            I18n.literal(title);
            JComboBox<Choice> student = new JComboBox<>(students.toArray(Choice[]::new));
            JTextField due = new JTextField(LocalDate.now().plusDays(14).toString(), 15);
            JPanel fields = panel(new GridLayout(0, 1, 0, 12));
            fields.add(title);
            fields.add(new JLabel("Select Student"));
            fields.add(student);
            fields.add(new JLabel("Due Date (YYYY-MM-DD)"));
            fields.add(due);
            root.add(fields);
            root.add(
                row(
                    button(
                        "Issue Book",
                        () -> {
                          try {
                            long bookId = SchoolService.number(book, "id"),
                                studentId = ((Choice) student.getSelectedItem()).id();
                            LocalDate date =
                                LocalDate.parse(I18n.asciiDigits(due.getText().trim()));
                            work(
                                dialog,
                                () -> {
                                  library.issue(bookId, studentId, date);
                                  return null;
                                },
                                ignored -> {
                                  dialog.dispose();
                                  Dialogs.showMessageDialog(this, "Book issued successfully.");
                                  refresh();
                                });
                          } catch (Exception e) {
                            error(dialog, e);
                          }
                        }),
                    button("Cancel", dialog::dispose)),
                BorderLayout.SOUTH);
            I18n.bindWindow(dialog);
            dialog.pack();
            dialog.setMinimumSize(new Dimension(570, dialog.getHeight()));
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
          });
    } catch (Exception e) {
      error(this, e);
    }
  }

  private void returnBook() {
    int index = loans.getSelectedRow();
    if (index < 0) {
      error(this, new IllegalArgumentException("Select a loan first."));
      return;
    }
    long id = SchoolService.number(loanRows.get(loans.convertRowIndexToModel(index)), "id");
    if (Dialogs.showConfirmDialog(
            this,
            "Confirm that this book has been returned?",
            "Return Book",
            JOptionPane.YES_NO_OPTION)
        == JOptionPane.YES_OPTION)
      work(
          this,
          () -> {
            library.returnBook(id);
            return null;
          },
          ignored -> {
            Dialogs.showMessageDialog(this, "Book returned successfully.");
            refresh();
          });
  }
}
