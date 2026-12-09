-- Existing installations: USE school_management, then SOURCE this file as database administrator.
-- Additive and safe to run again. Does not alter existing students, staff, attendance or marks.
CREATE TABLE IF NOT EXISTS portal_accounts (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 username VARCHAR(150) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 display_name VARCHAR(150) NOT NULL,
 role VARCHAR(10) NOT NULL CHECK(role IN ('STUDENT','PARENT')),
 student_id BIGINT UNIQUE,
 active BOOLEAN NOT NULL DEFAULT TRUE,
 CHECK((role='STUDENT' AND student_id IS NOT NULL) OR (role='PARENT' AND student_id IS NULL)),
 FOREIGN KEY(student_id) REFERENCES students(id)
);
CREATE TABLE IF NOT EXISTS parent_students (
 account_id BIGINT NOT NULL,
 student_id BIGINT NOT NULL,
 PRIMARY KEY(account_id,student_id),
 FOREIGN KEY(account_id) REFERENCES portal_accounts(id) ON DELETE CASCADE,
 FOREIGN KEY(student_id) REFERENCES students(id)
);
