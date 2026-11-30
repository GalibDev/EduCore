-- MySQL 8.0.16+ / 8.4. Run against an empty school_management database.
CREATE TABLE classes (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 name VARCHAR(150) NOT NULL UNIQUE
);
CREATE TABLE sections (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 class_id BIGINT NOT NULL,
 name VARCHAR(150) NOT NULL,
 CONSTRAINT uq_section UNIQUE(class_id,name),
 FOREIGN KEY(class_id) REFERENCES classes(id)
);
CREATE TABLE subjects (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 name VARCHAR(150) NOT NULL UNIQUE
);
CREATE TABLE teachers (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 teacher_code VARCHAR(150) NOT NULL UNIQUE,
 name VARCHAR(150) NOT NULL,
 specialty VARCHAR(150) NOT NULL,
 phone VARCHAR(150) NOT NULL,
 email VARCHAR(150) NOT NULL UNIQUE
);
CREATE TABLE users (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 username VARCHAR(150) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 display_name VARCHAR(150) NOT NULL,
 role VARCHAR(10) NOT NULL,
 teacher_id BIGINT UNIQUE,
 CHECK(role IN ('ADMIN','TEACHER')),
 CHECK((role='ADMIN' AND teacher_id IS NULL) OR (role='TEACHER' AND teacher_id IS NOT NULL)),
 FOREIGN KEY(teacher_id) REFERENCES teachers(id)
);
CREATE TABLE students (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 student_code VARCHAR(150) NOT NULL UNIQUE,
 name VARCHAR(150) NOT NULL,
 roll VARCHAR(150) NOT NULL,
 section_id BIGINT NOT NULL,
 gender VARCHAR(150) NOT NULL,
 guardian_phone VARCHAR(150) NOT NULL,
 admission_date DATE NOT NULL,
 CHECK(gender IN ('Male','Female','Other')),
 CONSTRAINT uq_roll UNIQUE(section_id,roll),
 FOREIGN KEY(section_id) REFERENCES sections(id)
);
CREATE TABLE assignments (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 section_id BIGINT NOT NULL,
 subject_id BIGINT NOT NULL,
 teacher_id BIGINT NOT NULL,
 CONSTRAINT uq_assignment UNIQUE(section_id,subject_id),
 FOREIGN KEY(section_id) REFERENCES sections(id),
 FOREIGN KEY(subject_id) REFERENCES subjects(id),
 FOREIGN KEY(teacher_id) REFERENCES teachers(id)
);
CREATE TABLE exams (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 name VARCHAR(150) NOT NULL UNIQUE,
 maximum_marks DECIMAL(7,2) NOT NULL,
 pass_marks DECIMAL(7,2) NOT NULL,
 CHECK(maximum_marks>0 AND pass_marks>=0 AND pass_marks<=maximum_marks)
);
CREATE TABLE attendance (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 student_id BIGINT NOT NULL,
 attendance_date DATE NOT NULL,
 present BOOLEAN NOT NULL,
 recorded_by BIGINT NOT NULL,
 CONSTRAINT uq_attendance UNIQUE(student_id,attendance_date),
 FOREIGN KEY(student_id) REFERENCES students(id),
 FOREIGN KEY(recorded_by) REFERENCES users(id)
);
CREATE TABLE marks (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 student_id BIGINT NOT NULL,
 subject_id BIGINT NOT NULL,
 exam_id BIGINT NOT NULL,
 score DECIMAL(7,2) NOT NULL CHECK(score>=0),
 recorded_by BIGINT NOT NULL,
 CONSTRAINT uq_mark UNIQUE(student_id,subject_id,exam_id),
 FOREIGN KEY(student_id) REFERENCES students(id),
 FOREIGN KEY(subject_id) REFERENCES subjects(id),
 FOREIGN KEY(exam_id) REFERENCES exams(id),
 FOREIGN KEY(recorded_by) REFERENCES users(id)
);
