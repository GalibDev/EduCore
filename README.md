# School Management System — বাংলা নির্দেশিকা

Java Swing দিয়ে তৈরি একটি স্কুল ম্যানেজমেন্ট ডেস্কটপ অ্যাপ্লিকেশন। ডেটা সংরক্ষণে MySQL, সংযোগে JDBC ও MySQL Connector/J এবং build-এর জন্য Maven ব্যবহার করা হয়েছে। কোড `ui`, `model`, `service`, `dao` ও `database` প্যাকেজে আলাদা করা আছে।

অ্যাপে দুটি role রয়েছে: **Administrator** ও **Teacher**। ছয়টি দেওয়া mockup অনুসারে navy sidebar, teal button, হালকা banner ও টেবিল তৈরি করা হয়েছে। আলাদা proposal file পাওয়া যায়নি; লিখিত চাহিদা ও ছয়টি ছবির ভিত্তিতে কাজ করা হয়েছে।

## এই কম্পিউটারে সবচেয়ে সহজে চালানোর নিয়ম

মূল প্রস্তুত করা project folder-এ Java runtime, demo MySQL, sample data ও configuration রাখা আছে। PowerShell খুলে চালান:

```powershell
powershell -ExecutionPolicy Bypass -File "C:\projects\SchoolManagementSystem\scripts\run-local-demo.ps1"
```

এটি প্রয়োজন হলে port `3307`-এ local MySQL চালু করে অ্যাপ খুলবে। MySQL আগে থেকেই চালু থাকলে project-এর `run.cmd` double-click করেও অ্যাপ চালানো যাবে।

**এই সুবিধা মূল প্রস্তুত করা কম্পিউটারের জন্য।** `.tools`-এর downloaded tools, database data ও ব্যক্তিগত configuration GitHub-এ দেওয়া হয়নি। নতুন GitHub clone বা অন্য কম্পিউটারের জন্য নিচের setup অনুসরণ করুন।

## অন্য কম্পিউটারে Windows প্যাকেজ চালানো

1. Repository-এর `SchoolManagementSystem-Windows.zip` নামিয়ে writable folder-এ extract করুন। ZIP-এ অ্যাপ, প্রয়োজনীয় libraries ও Windows x64 Java runtime আছে। আলাদা Java install করতে হবে না।
2. [MySQL Community Server](https://dev.mysql.com/downloads/mysql/8.4.html) install করে চালু করুন। MySQL `8.0.16+` প্রয়োজন; `8.4` ব্যবহার করতে পারেন।
3. `database/create-database.sql`-এ example database password বদলান। MySQL Workbench-এ database administrator হিসেবে script চালান। এটি `school_management` database ও সীমিত অনুমতির `school_app` user তৈরি করবে।
4. `school_management`-কে default schema নির্বাচন করে প্রথমে `database/schema.sql`, তারপর `database/sample-data.sql` চালান। খালি database-এ একবার import করবেন; একই script বারবার চালাবেন না।
5. `config/database.properties.example` কপি করে একই folder-এ `database.properties` নামে রাখুন। server, port, user ও password নিজের setup অনুযায়ী দিন। ৩ নম্বর ধাপের password এখানেও দিন।
6. Extract করা folder-এর `run.cmd` double-click করুন।

Configuration উদাহরণ:

```properties
 db.url=jdbc:mysql://localhost:3306/school_management?connectTimeout=5000&socketTimeout=15000
 db.user=school_app
 db.password=ChangeThisDatabasePassword!
```

প্রস্তুত local demo-তে port `3307`; সাধারণ MySQL installation-এ প্রায়ই `3306` থাকে।

Workbench-এর বদলে MySQL client-এ administrator হিসেবে login করে নিজের folder path বসিয়ে script চালাতে পারেন:

```sql
SOURCE C:/path/to/extracted/database/create-database.sql;
USE school_management;
SOURCE C:/path/to/extracted/database/schema.sql;
SOURCE C:/path/to/extracted/database/sample-data.sql;
```

## ডেমো অ্যাকাউন্ট

Login screen-এ সঠিক role নির্বাচন করুন:

| Role | Username | Password | অনুমতি |
|---|---|---|---|
| Administrator | `admin` | `Admin@123` | স্কুলের records পরিচালনা; attendance/results দেখা |
| Teacher | `teacher` | `Teacher@123` | Class 8/A, 9/A ও 10/A-এর Mathematics |
| Teacher | `nusrat` | `Teacher@123` | Class 8/A ও 8/B-এর English |

এগুলো কাল্পনিক demo account ও student data। বাস্তব ব্যবহারের আগে demo password বদলান।

Administrator **Teachers → Add** থেকে teacher login account তৈরি করতে পারবেন। **Edit**-এ নতুন password দিলে reset হবে; password খালি রাখলে আগেরটি থাকবে।

Administrator password reset করতে trusted database administrator নতুন hash তৈরি করে সংশ্লিষ্ট `users.password_hash` পরিবর্তন করতে পারবেন। Extract করা package-এর folder থেকে:

```powershell
.\runtime\bin\java.exe -cp school-management.jar school.service.Passwords "NewPasswordHere"
```

আলাদা Java ব্যবহার করলে প্রথম অংশের বদলে `java` লিখুন। SQL-এ plaintext password-এর বদলে উৎপন্ন hash রাখুন।

## অ্যাপ ব্যবহারের নিয়ম

### Dashboard

Administrator মোট student, teacher, class সংখ্যা, সাম্প্রতিক student records ও navigation shortcut দেখতে পারবেন। Teacher নিজের assigned class ও teaching assignments দেখবেন। সংখ্যাগুলো database থেকে আসে।

### Student Management

**Add** দিয়ে student যোগ এবং **Edit** দিয়ে নির্বাচিত record পরিবর্তন করুন। ID, নাম বা roll দিয়ে search করা যায়। Student ID, নাম, roll, class/section, gender, guardian phone ও admission date আবশ্যক। Student ID অনন্য এবং একই section-এ roll অনন্য হতে হবে। অন্য record-এ ব্যবহৃত নয় এমন student delete করা যায়।

### Teacher Management

Teacher-এর ID, নাম, specialty, phone ও email পরিচালনা করুন। নতুন account-এর জন্য username ও কমপক্ষে ৮ অক্ষরের password প্রয়োজন। দ্বিতীয় tab-এ teacher assignment পরিচালনা করা যায়।

### Classes, Sections, Subjects ও Assignments

আলাদা tab থেকে class, section ও subject যোগ বা পরিবর্তন করুন। Section তৈরির আগে class তৈরি করুন। Assignment-এর জন্য class/section, subject ও teacher নির্বাচন করুন। একই section-এর একই subject-এর জন্য একজন teacher নির্ধারণ করা যায়। একজন teacher একাধিক class ও subject-এ assigned থাকতে পারেন।

### Attendance

1. Class ও `YYYY-MM-DD` আকারে date নির্বাচন করে **Load / Reset** চাপুন।
2. Teacher প্রতিটি student-এর **Present/Absent** নির্বাচন করবেন। নতুন register শুরুতে Present থাকে; save করার আগে সব row পরীক্ষা করুন।
3. **Save Attendance** চাপুন। ভবিষ্যতের date-এ attendance নেওয়া যাবে না।
4. আগের attendance পরিবর্তন করতে **Update saved attendance** নির্বাচন করে save করুন। এটি ছাড়া duplicate save আটকে দেওয়া হয়।
5. **Load / Reset** সংরক্ষিত তথ্য খুলবে। **All-time Summary** recorded days, present/absent ও attendance rate দেখাবে।

Administrator শুধু দেখবেন; পরিবর্তন করবেন না। Teacher শুধু assigned class-এর attendance নিতে পারবেন। Attendance student/date অনুযায়ী; আলাদা subject অনুযায়ী নয়।

### Marks and Results

1. Class, examination ও subject নির্বাচন করে **Load** চাপুন।
2. Assigned teacher সব student-এর marks দিয়ে **Save Marks** চাপবেন। Marks শূন্যের কম বা maximum-এর বেশি হতে পারবে না।
3. একই selection-এ আবার save করলে আগের marks update হবে।
4. **View Results** ওই section-এর সব assigned subject মিলিয়ে result দেখাবে; শুধু নির্বাচিত subject নয়।

Demo-তে Midterm ও Final exam আছে; উভয়ের maximum `100`, pass mark `40`। Database administrator প্রয়োজনে `exams` table-এ exam যোগ করতে পারবেন। Administrator marks/results দেখতে পারবেন; marks লিখতে পারবেন না। Marks student/subject/examination অনুযায়ী সংরক্ষিত হয়।

## Result হিসাবের নিয়ম

সব assigned subject-এর marks থাকলে result সম্পূর্ণ হয়। প্রতিটি subject-এ pass mark পেতে হবে। কোনো subject-এ ফেল করলে overall grade বেশি হলেও result **Fail** হবে। Missing marks থাকলে **Incomplete**। Class average শুধু সম্পূর্ণ results-এর percentage দিয়ে হিসাব হয়।

| মোট নম্বরের শতকরা হার | Grade |
|---|---|
| ৯০ বা বেশি | A+ |
| ৮০ থেকে ৯০-এর কম | A |
| ৭০ থেকে ৮০-এর কম | B+ |
| ৬০ থেকে ৭০-এর কম | B |
| ৫০ থেকে ৬০-এর কম | C |
| ৪০ থেকে ৫০-এর কম | D |
| ৪০-এর কম | F |

## GitHub থেকে source নিয়ে build করা

JDK `17+` ও Maven `3.9+` install করুন; JDK 21 ব্যবহার করতে পারেন। `JAVA_HOME` সেট করুন এবং Java/Maven-এর `bin` directory PATH-এ দিন। তারপর:

```powershell
git clone https://github.com/GalibDev/EduCore.git
cd EduCore
mvn clean verify
```

ওপরের নির্দেশনা অনুযায়ী MySQL ও `config/database.properties` প্রস্তুত করে চালান:

```powershell
java -jar target/school-management-1.0.0.jar
```

এই JAR-এ FlatLaf, Connector/J ও প্রয়োজনীয় library dependencies থাকে। MySQL server ও external configuration লাগবে। Configuration অন্য জায়গায় রাখলে:

```powershell
java -Dschool.config=C:/school/database.properties -jar target/school-management-1.0.0.jar
```

নতুন Windows ZIP বানানোর আগে চলমান অ্যাপ বন্ধ করুন; Windows চলমান JAR lock করে রাখতে পারে। এরপর:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/package.ps1
```

Script test চালাবে, `dist`-এ অ্যাপ ও setup files রাখবে এবং `SchoolManagementSystem-Windows.zip` তৈরি করবে। `JAVA_HOME`-এ JDK থাকলে runtime-ও তৈরি হবে। দেওয়া runtime Windows x64-এর জন্য। অন্য platform-এর জন্য সেখানে build করুন। Third-party software-এর বিবরণ `THIRD-PARTY-NOTICES.md`-এ আছে।

## কোডের বিন্যাস

```text
src/main/java/school/
  App.java       অ্যাপের entry point
  ui/            Swing screen, dialog ও theme
  model/         User ও selection model
  service/       validation, permissions, password ও result logic
  dao/           parameterized query ও transaction
  database/      external configuration ও JDBC connection
src/test/java/school/  workflow tests ও developer smoke launcher
database/             schema ও sample-data SQL
config/               configuration example
scripts/              packaging ও local demo launcher
```

## পরীক্ষা ও যাচাই

`mvn verify` H2-এর MySQL compatibility mode-এ ১০টি integration test চালায়। Login, hashing, SQL injection input, record save/edit/reopen/delete/search, required fields, duplicate ID/roll, teacher account/reset, assignment, attendance save/update/duplicate/summary, future date, marks range, transaction rollback, result এবং role permissions পরীক্ষা করা হয়। একই ১০টি test MySQL 8.4.13-এও পাস করেছে। বিস্তারিত `VERIFICATION.md`-এ আছে।

আলাদা **শুধু পরীক্ষার disposable MySQL database**-এও test চালানো যায়। প্রতিটি test-এর আগে এর school tables মুছে আবার তৈরি হয়। বাস্তব data থাকা database-এর URL এখানে ব্যবহার করবেন না।

```powershell
mvn verify "-Dtest.db.url=jdbc:mysql://localhost:3306/school_test" "-Dtest.db.user=school_test_user" "-Dtest.db.password=YOUR_TEST_PASSWORD"
```

আগে empty test database ও DDL permission-সহ test user তৈরি করুন। Command-line URL-এ shell metacharacter এড়িয়ে চলুন।

## নিরাপত্তা ও সংরক্ষণ

- Password random 16-byte salt, 210,000 iteration ও PBKDF2-HMAC-SHA256 hash দিয়ে সংরক্ষিত হয়; তুলনায় constant-time comparison ব্যবহৃত হয়।
- ব্যবহারকারীর SQL values prepared statement parameter হিসেবে যায়। Table name নির্ধারিত application choices থেকে আসে।
- Permission service layer-এ যাচাই হয়; শুধু button লুকিয়ে নিয়ন্ত্রণ করা হয় না।
- একাধিক attendance/marks row transaction-এ save হয়; সমস্যা হলে পুরো save rollback হয়।
- Database কাজ ও hashing SwingWorker background thread-এ চলে। Busy overlay conflicting action আটকায়; window repaint/move করা যায়।
- Application database user-এর শুধু SELECT/INSERT/UPDATE/DELETE অধিকার থাকে। Remote database-এর জন্য trusted network বা verified TLS ব্যবহার করুন।
- নিজের `config/database.properties` বা আসল student data GitHub-এ দেবেন না। Configuration `.gitignore`-এ বাদ দেওয়া আছে।

## বর্তমান সীমাবদ্ধতা

এটি basic application। বর্তমান class membership ব্যবহার করে; পুরোনো enrollment history বা academic-year rollover নেই। Membership/subject assignment বদলালে result roster ও প্রয়োজনীয় subject বদলাবে। Exam চলাকালে assignment স্থির রাখুন।

Attendance, marks বা অন্য record-এ ব্যবহৃত record delete করা যাবে না। অপ্রয়োজনীয় অব্যবহৃত assignment আগে সরান। Mockup-এর photograph-এর বদলে code-drawn school illustration ব্যবহার করা হয়েছে। শুধু চাহিদা অনুযায়ী দুই role রাখা হয়েছে; attendance dropdown এবং teacher assignment আলাদা tab-এ আছে।

## সাধারণ সমস্যা ও সমাধান

| সমস্যা | করণীয় |
|---|---|
| Configuration missing | Example কপি করে `config/database.properties` বানান। |
| Cannot connect | MySQL চালু আছে কি না, port, user/password ও database দেখুন; SQL import নিশ্চিত করুন। |
| Conflicting record | ID, section roll, username, email ও assignment অনন্য রাখুন। ব্যবহৃত record delete করা যায় না। |
| Teacher class list খালি | Administrator দিয়ে teacher-কে class/section/subject assign করে screen আবার খুলুন। |
| Result Incomplete | সব assigned subject-এর marks সংশ্লিষ্ট teacher account দিয়ে লিখুন। |
| Java not recognized | ZIP-এর bundled runtime ব্যবহার করুন, অথবা standalone JAR-এর জন্য Java 17+ install করুন। |
| Local demo tools are absent | GitHub clone-এ `.tools` নেই; Windows package ও MySQL setup অনুসরণ করুন। |
