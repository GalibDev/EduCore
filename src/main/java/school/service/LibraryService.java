package school.service;

import static school.dao.SchoolDao.*;
import static school.service.SchoolService.number;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import school.dao.SchoolDao;
import school.model.*;

/** Inventory availability is derived from outstanding loans; per-book locks prevent over-issue. */
public final class LibraryService {
  private final SchoolDao dao;
  private final User user;

  public LibraryService(SchoolDao dao, User user) {
    this.dao = dao;
    this.user = user;
  }

  private void admin() {
    if (user == null || !user.admin())
      throw new SecurityException("Only administrators can manage library books and loans.");
  }

  private void reader(Connection c) throws Exception {
    if (user == null) throw new SecurityException("Sign in first.");
    if (user.portal()) new PortalService(dao, user).active(c);
    else if (!user.admin() && !user.teacher())
      throw new SecurityException("Library access is not permitted.");
  }

  public List<Map<String, Object>> books(String search) throws Exception {
    String term = "%" + search.trim() + "%";
    return dao.transaction(
        c -> {
          reader(c);
          return query(
              c,
              "SELECT b.id,b.book_code,b.title,b.author,b.isbn,b.total_copies,(SELECT COUNT(*) FROM"
                  + " library_loans l WHERE l.book_id=b.id AND l.returned_date IS NULL) AS"
                  + " on_loan,b.total_copies-(SELECT COUNT(*) FROM library_loans l WHERE"
                  + " l.book_id=b.id AND l.returned_date IS NULL) AS available FROM library_books b"
                  + " WHERE b.book_code LIKE ? OR b.title LIKE ? OR b.author LIKE ? OR b.isbn LIKE"
                  + " ? ORDER BY b.title,b.book_code",
              term,
              term,
              term,
              term);
        });
  }

  private static String required(String value, String label) {
    if (value == null || value.isBlank() || value.trim().length() > 150)
      throw new IllegalArgumentException(label + " is required (maximum 150 characters).");
    return value.trim();
  }

  public void saveBook(Long id, String code, String title, String author, String isbn, int copies)
      throws Exception {
    admin();
    String bookCode = required(code, "Book code"),
        name = required(title, "Book title"),
        writer = required(author, "Author");
    String standard = isbn == null ? "" : isbn.trim();
    if (standard.length() > 150)
      throw new IllegalArgumentException("ISBN must not exceed 150 characters.");
    if (copies < 0 || copies > 100000)
      throw new IllegalArgumentException("Total copies must be between 0 and 100000.");
    dao.transaction(
        c -> {
          if (id == null)
            update(
                c,
                "INSERT INTO library_books(book_code,title,author,isbn,total_copies)"
                    + " VALUES(?,?,?,?,?)",
                bookCode,
                name,
                writer,
                standard,
                copies);
          else {
            if (query(c, "SELECT id FROM library_books WHERE id=? FOR UPDATE", id).isEmpty())
              throw new IllegalArgumentException(
                  "This book no longer exists. Refresh the library.");
            long outstanding =
                number(
                    query(
                            c,
                            "SELECT COUNT(*) AS n FROM library_loans WHERE book_id=? AND"
                                + " returned_date IS NULL",
                            id)
                        .get(0),
                    "n");
            if (copies < outstanding)
              throw new IllegalArgumentException(
                  "Total copies cannot be less than the copies currently on loan.");
            update(
                c,
                "UPDATE library_books SET book_code=?,title=?,author=?,isbn=?,total_copies=? WHERE"
                    + " id=?",
                bookCode,
                name,
                writer,
                standard,
                copies,
                id);
          }
          return null;
        });
  }

  public void deleteBook(long id) throws Exception {
    admin();
    dao.transaction(
        c -> {
          if (query(c, "SELECT id FROM library_books WHERE id=? FOR UPDATE", id).isEmpty())
            throw new IllegalArgumentException("Select a valid book.");
          if (!query(c, "SELECT id FROM library_loans WHERE book_id=?", id).isEmpty())
            throw new IllegalArgumentException(
                "Books with loan history cannot be deleted. Keep the record for reference.");
          update(c, "DELETE FROM library_books WHERE id=?", id);
          return null;
        });
  }

  public List<Choice> students() throws Exception {
    admin();
    return dao
        .query("SELECT id,CONCAT(student_code,' - ',name) AS label FROM students ORDER BY name")
        .stream()
        .map(r -> new Choice(number(r, "id"), r.get("label").toString()))
        .toList();
  }

  public void issue(long book, long student, LocalDate due) throws Exception {
    admin();
    LocalDate today = LocalDate.now();
    if (due == null || due.isBefore(today))
      throw new IllegalArgumentException("Return due date cannot be before today.");
    dao.transaction(
        c -> {
          var rows = query(c, "SELECT total_copies FROM library_books WHERE id=? FOR UPDATE", book);
          if (rows.isEmpty()) throw new IllegalArgumentException("Select a valid book.");
          if (query(c, "SELECT id FROM students WHERE id=?", student).isEmpty())
            throw new IllegalArgumentException("Select a valid student.");
          if (!query(
                  c,
                  "SELECT id FROM library_loans WHERE book_id=? AND student_id=? AND returned_date"
                      + " IS NULL",
                  book,
                  student)
              .isEmpty())
            throw new IllegalArgumentException(
                "This student already has an unreturned copy of this book.");
          long borrowed =
              number(
                  query(
                          c,
                          "SELECT COUNT(*) AS n FROM library_loans WHERE book_id=? AND"
                              + " returned_date IS NULL",
                          book)
                      .get(0),
                  "n");
          if (borrowed >= number(rows.get(0), "total_copies"))
            throw new IllegalArgumentException("No copies are available for this book.");
          update(
              c,
              "INSERT INTO library_loans(book_id,student_id,issued_date,due_date,issued_by)"
                  + " VALUES(?,?,?,?,?)",
              book,
              student,
              today,
              due,
              user.id());
          return null;
        });
  }

  public void returnBook(long loan) throws Exception {
    admin();
    dao.transaction(
        c -> {
          var first = query(c, "SELECT book_id FROM library_loans WHERE id=?", loan);
          if (first.isEmpty()) throw new IllegalArgumentException("Select a valid loan.");
          query(
              c,
              "SELECT id FROM library_books WHERE id=? FOR UPDATE",
              number(first.get(0), "book_id"));
          var current =
              query(c, "SELECT returned_date FROM library_loans WHERE id=? FOR UPDATE", loan);
          if (current.get(0).get("returned_date") != null)
            throw new IllegalArgumentException("This book has already been returned.");
          update(
              c,
              "UPDATE library_loans SET returned_date=?,returned_by=? WHERE id=? AND returned_date"
                  + " IS NULL",
              LocalDate.now(),
              user.id(),
              loan);
          return null;
        });
  }

  public List<Map<String, Object>> loans(String search, boolean overdueOnly) throws Exception {
    admin();
    String term = "%" + search.trim() + "%";
    return dao.transaction(
        c -> {
          var rows =
              query(
                  c,
                  "SELECT l.id,l.book_id,l.student_id,b.book_code,b.title,st.student_code,st.name"
                      + " AS student_name,l.issued_date,l.due_date,l.returned_date FROM"
                      + " library_loans l JOIN library_books b ON b.id=l.book_id JOIN students st"
                      + " ON st.id=l.student_id WHERE (b.book_code LIKE ? OR b.title LIKE ? OR"
                      + " st.student_code LIKE ? OR st.name LIKE ?)"
                      + (overdueOnly ? " AND l.returned_date IS NULL AND l.due_date<?" : "")
                      + " ORDER BY l.id DESC",
                  overdueOnly
                      ? new Object[] {term, term, term, term, LocalDate.now()}
                      : new Object[] {term, term, term, term});
          decorate(rows);
          return rows;
        });
  }

  public List<Map<String, Object>> studentLoans(long student) throws Exception {
    return dao.transaction(
        c -> {
          new PortalService(dao, user).studentAccess(c, student);
          var rows =
              query(
                  c,
                  "SELECT l.id,b.book_code,b.title,l.issued_date,l.due_date,l.returned_date FROM"
                      + " library_loans l JOIN library_books b ON b.id=l.book_id WHERE"
                      + " l.student_id=? ORDER BY l.id DESC",
                  student);
          decorate(rows);
          return rows;
        });
  }

  private static void decorate(List<Map<String, Object>> rows) {
    for (var row : rows) {
      boolean returned = row.get("returned_date") != null;
      LocalDate due = ((java.sql.Date) row.get("due_date")).toLocalDate();
      row.put(
          "status", returned ? "Returned" : due.isBefore(LocalDate.now()) ? "Overdue" : "On loan");
    }
  }
}
