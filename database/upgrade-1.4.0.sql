-- Run as database administrator after USE school_management; back up first.
-- For installations older than 1.2.0, run upgrade-1.2.0.sql before this file.
-- Additive, repeatable migration; existing school records are preserved.
CREATE TABLE IF NOT EXISTS library_books (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 book_code VARCHAR(150) NOT NULL UNIQUE,
 title VARCHAR(150) NOT NULL,
 author VARCHAR(150) NOT NULL,
 isbn VARCHAR(150),
 total_copies INT NOT NULL CHECK(total_copies>=0)
);
CREATE TABLE IF NOT EXISTS library_loans (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 book_id BIGINT NOT NULL,
 student_id BIGINT NOT NULL,
 issued_date DATE NOT NULL,
 due_date DATE NOT NULL,
 returned_date DATE,
 issued_by BIGINT NOT NULL,
 returned_by BIGINT,
 CHECK(due_date>=issued_date),
 CHECK(returned_date IS NULL OR returned_date>=issued_date),
 FOREIGN KEY(book_id) REFERENCES library_books(id),
 FOREIGN KEY(student_id) REFERENCES students(id),
 FOREIGN KEY(issued_by) REFERENCES users(id),
 FOREIGN KEY(returned_by) REFERENCES users(id)
);
