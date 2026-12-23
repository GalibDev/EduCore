-- Demonstration only. Passwords are salted PBKDF2-HMAC-SHA256 hashes.
INSERT INTO classes(id,name) VALUES(1,'Class 8'),(2,'Class 9'),(3,'Class 10');
INSERT INTO sections(id,class_id,name) VALUES(1,1,'A'),(2,1,'B'),(3,2,'A'),(4,3,'A');
INSERT INTO subjects(id,name) VALUES(1,'Mathematics'),(2,'English'),(3,'Science');
INSERT INTO teachers(id,teacher_code,name,specialty,phone,email) VALUES
 (1,'T001','Md. Hasan Ali','Mathematics','01712-345678','hasan@school.edu'),
 (2,'T002','Nusrat Jahan','English','01715-667788','nusrat@school.edu');
INSERT INTO users(id,username,password_hash,display_name,role,teacher_id) VALUES
 (1,'admin','210000:yL+Q7sTMjcg0yZp1RfonWg==:+Y+3bEApo3QDQlUiSDKx3IlW1PcsfRJbWKRyjEpz78g=','Administrator','ADMIN',NULL),
 (2,'teacher','210000:w2oQDJIXPtOwEl5+pDgEeg==:NzU9kOUOD85BJ0zW6R5fNxWJF7uH0u4mq+hfpwq8sro=','Md. Hasan Ali','TEACHER',1),
 (3,'nusrat','210000:w2oQDJIXPtOwEl5+pDgEeg==:NzU9kOUOD85BJ0zW6R5fNxWJF7uH0u4mq+hfpwq8sro=','Nusrat Jahan','TEACHER',2);
INSERT INTO assignments(id,section_id,subject_id,teacher_id) VALUES(1,1,1,1),(2,1,2,2),(3,3,1,1),(4,4,1,1),(5,2,2,2);
INSERT INTO exams(id,name,maximum_marks,pass_marks) VALUES(1,'Midterm Examination',100,40),(2,'Final Examination',100,40);
INSERT INTO students(id,student_code,name,roll,section_id,gender,guardian_phone,admission_date) VALUES
 (1,'S1001','Arafat Rahman','01',1,'Male','01712-345678','2026-01-10'),
 (2,'S1002','Nusrat Jahan','02',1,'Female','01715-667788','2026-01-10'),
 (3,'S1003','Tanvir Hasan','03',1,'Male','01819-223344','2026-01-11'),
 (4,'S1004','Mim Akter','04',1,'Female','01733-445566','2026-01-12'),
 (5,'S1005','Fahim Chowdhury','05',1,'Male','01678-990011','2026-01-12'),
 (6,'S1006','Jannatul Ferdous','01',3,'Female','01790-112233','2026-01-12'),
 (7,'S1007','Rafi Islam','01',2,'Male','01822-334455','2026-01-13'),
 (8,'S1008','Sadia Rahman','01',4,'Female','01744-556677','2026-01-13');
INSERT INTO attendance(student_id,attendance_date,present,recorded_by) VALUES
 (1,'2026-11-29',TRUE,2),(2,'2026-11-29',TRUE,2),(3,'2026-11-29',FALSE,2),(4,'2026-11-29',TRUE,2),(5,'2026-11-29',TRUE,2);
INSERT INTO marks(student_id,subject_id,exam_id,score,recorded_by) VALUES
 (1,1,1,89,2),(2,1,1,76,2),(3,1,1,92,2),(4,1,1,35,2),(5,1,1,83,2),
 (1,2,1,85,3),(2,2,1,80,3),(3,2,1,88,3),(4,2,1,68,3),(5,2,1,79,3);
INSERT INTO portal_accounts(id,username,password_hash,display_name,role,student_id,active) VALUES
 (1,'student','210000:LLguSwiAoXmux8C4KrsxmQ==:T3MmzCc2jTRG4yk/6zsGCynrXTTSB3ZRw6qQvXhwCTQ=','Arafat Rahman','STUDENT',1,TRUE),
 (2,'parent','210000:ERVstx1DyVMlYkHKo8KFXQ==:F57vsY6WnX4T29O/PBmc346CkACrqW4CSjMB0sDtVTI=','Demo Parent','PARENT',NULL,TRUE);
INSERT INTO parent_students(account_id,student_id) VALUES(2,1),(2,6);
INSERT INTO library_books(book_code,title,author,isbn,total_copies) VALUES
 ('B001','Mathematics for Class 8','School Academic Team','',5),
 ('B002','English Grammar','School Academic Team','',3),
 ('B003','বাংলা সাহিত্য পরিচিতি','বিদ্যালয় পাঠাগার','',2);
