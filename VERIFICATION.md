# Verification record

Verified on Windows x64, November 30, 2026, using Microsoft OpenJDK 21.0.9, Maven 3.9.9, Connector/J 9.2.0 and MySQL Community Server 8.4.13.

- `mvn clean verify`: 10 tests passed, 0 failures, 0 errors, using H2 in MySQL compatibility mode.
- The identical `WorkflowTest` suite against a dedicated MySQL database on port 3307: 10 tests passed, 0 failures, 0 errors. The tested schema and seed data are the supplied SQL scripts.
- The packaged jlink runtime authenticated the demonstration teacher through MySQL, reopened the seeded five-student Class 8/A roster, and calculated the expected seeded results. `school.RuntimeSmoke` printed `Bundled runtime: authentication, MySQL roster and results OK`.
- Visually inspected the login, administrator dashboard, teacher dashboard, attendance and marks/results screens in the running Swing application. Corrected login footer clipping and capped windows to the usable desktop area. Final packaged login launched with the bundled runtime.
- All source files were formatted using Google Java Format.

The tests create fresh JDBC connections for service calls and check persisted values after saves. Authorization is tested through service methods without relying on hidden navigation or disabled buttons. Duplicate inserts and failed multi-step changes are checked for atomic rollback. Test-only visual preview and smoke launchers are not in the application JAR.

See README.md for the full workflow coverage, supported grade rules, setup steps and current-enrollment limitations. These are basic application tests and visual checks, not a load test or a production security audit.

## Windows EXE ও কেন্দ্রীয় database — সংস্করণ 1.1.0

- First-run database wizard ও Login screen থেকে Database Settings পরিবর্তনের ব্যবস্থা যোগ হয়েছে।
- Installed app current Windows user's APPDATA/EduCore/database.properties ব্যবহার করে; working directory-র configuration ভুল করে নেয় না। Explicit school.config override সমর্থিত।
- ১৬টি test H2 ও MySQL 8.4.13—উভয়টিতে পাস করেছে: আগের workflow tests-এর সঙ্গে configuration round-trip, special-character password, atomic replacement, invalid input, path precedence এবং schema verification যোগ হয়েছে।
- Native app-image-এর bundled runtime দিয়ে TLS connection, দুই client profile-এ settings save/reopen, shared student save/reopen, attendance, results ও teacher role restrictions যাচাই করা হয়েছে। Installer smoke test শুধু আলাদা school_install_test database ব্যবহার করেছে।
- Native EduCore.exe থেকে প্রথমবারের Database Setup screen দৃশ্যত পরীক্ষা করা হয়েছে।
- EXE ও installer JDK 21 jpackage এবং WiX 3.14.1 দিয়ে তৈরি। Java/Maven client PC-তে লাগে না। Central MySQL server একবার administrator-কে প্রস্তুত করতে হবে।
- পৃথক physical PC বা VM-এ পরীক্ষা করা হয়নি; একই Windows host-এ আলাদা client configuration ও bundled runtime দিয়ে isolation পরীক্ষা হয়েছে।
- Final Windows installer স্থানীয়ভাবে silent install করা হয়েছে; MSI log-এ success status 0 পাওয়া গেছে। `%LOCALAPPDATA%/EduCore/EduCore.exe`, bundled runtime, Desktop shortcut ও Start Menu/EduCore shortcut পাওয়া গেছে।
- Installed directory-র runtime ও JAR দিয়েও InstalledRuntimeSmoke সফল হয়েছে। Installed native EXE-র first-run wizard আলাদাভাবে দৃশ্যত যাচাই করা হয়েছে।

## Student ও Parent portal — সংস্করণ 1.2.0 (৯ ডিসেম্বর ২০২৬)

- ২৬টি automated test H2, MySQL 8.4.13 এবং XAMPP-এর MariaDB 10.11.19—তিনটিতেই পাস করেছে (০ failure/error)। MariaDB পরীক্ষা project-local আলাদা data directory ও port 3308-এ হয়েছে; বিদ্যমান XAMPP school data ব্যবহার বা পরিবর্তন করা হয়নি।
- নতুন ১০টি portal test-এ সঠিক role/password, student isolation, parent-এর একাধিক সন্তান, unrelated student ID প্রত্যাখ্যান, staff read/write permission নিষেধ, account create/edit/reset, duplicate username/student, link replacement, disable/delete করে active session revoke, rollback এবং একই result calculation যাচাই করা হয়েছে।
- Existing school data সংরক্ষণ করে upgrade-1.2.0.sql পরপর দুবার চালানো পরীক্ষা করা হয়েছে। Student, staff, attendance ও marks অক্ষুণ্ণ থাকে; নতুন accounts Administrator তৈরি করেন।
- Student portal-এর attendance ও marks/results, Parent-এর child selector এবং administrator account-management list ও Parent form দৃশ্যত পরীক্ষা করা হয়েছে। Developer preview শুধু seeded disposable database ব্যবহার করেছে; এই launchers production JAR-এ নেই।
- বর্তমান sample-data.sql-এ Student account student / Student@123 এবং Parent account parent / Parent@123 আছে। Existing database-এর upgrade script demo login তৈরি করে না।
- EduCore-Setup-1.2.0.exe স্থানীয় Windows host-এ install হয়েছে (exit code 0)। Installed JAR-এর hash build-এর সঙ্গে মিলে এবং আগের per-user connection settings অক্ষুণ্ণ আছে। Installed runtime দিয়ে PortalRuntimeSmoke-এ Student/Parent authentication, child links, attendance, results ও unauthorized access rejection সফল। Installed EXE-র চার-role Login screen-ও দৃশ্যত যাচাই হয়েছে।

## বাংলা ভাষা — সংস্করণ 1.3.0

- Language / ভাষা selector থেকে বাংলা বা English নির্বাচন করা যায়। Per-user language preference সংরক্ষিত হয়। Login, database setup, staff ও family portal, forms, dialogs, table headers, status values ও summary labels অনুবাদ হয়।
- ৭টি localization test-এ translation catalogue, English/Bangla live switch, dynamic summaries, Bengali digits, table model অপরিবর্তিত থাকা, literal student names, canonical combo values, unsaved form text/password অক্ষুণ্ণ থাকা ও window/title translation যাচাই হয়েছে। বাংলা নাম/ফোন save/reopen করার অতিরিক্ত integration test-সহ মোট test সংখ্যা ৩৪।
- বাংলা Login, English-এ ফিরে যাওয়া, administrator Dashboard ও Student Management দৃশ্যত পরীক্ষা করা হয়েছে। Nirmala UI font ব্যবহার করা হয়েছে। Stored names, IDs, class/subject names ও credentials অনুবাদ করা হয় না।
- 1.2.0 database-এর জন্য নতুন migration প্রয়োজন নেই; তার আগের installations-এ upgrade-1.2.0.sql ব্যবহার করতে হবে।
- XAMPP MariaDB-এর manually-created latin1 database-এ বাংলা save test একটি encoding সমস্যা ধরেছে। utf8mb4 test database-এ সব পরীক্ষা পুনরায় চালানো হয়েছে। Existing latin1 school database-এর জন্য backup-সহ administrator-run enable-bengali-text.sql যোগ করা হয়েছে। Standard create-database.sql আগেই utf8mb4 ব্যবহার করে।

## Library ও supplied app icon — সংস্করণ 1.4.0

- Administrator Library panel-এ catalogue CRUD/search, total/available stock, student issue, due date, loans/returns ও overdue filter যোগ হয়েছে। Teachers read-only catalogue এবং Student/Parent নিজস্ব/linked child's loan history দেখেন। Fine/payment/reservation এই basic scope-এ নেই।
- H2, MySQL 8.4.13 ও XAMPP MariaDB 10.11.19-এ ৪৩টি test পাস (০ failure/error)। ৯টি নতুন test-এ Bengali book save/reopen, validation, availability, duplicate issue, overdue, return, FK/history retention, role/child isolation, account disable, repeatable migration এবং single-copy concurrent issue পরীক্ষা হয়েছে।
- Per-book transaction locks stock edit, issue ও return serialize করে। একই student-এর unreturned duplicate এবং একই loan-এর duplicate return বন্ধ। পুরোনো attendance, marks বা accounts না মুছে upgrade-1.4.0.sql পুনরায় চালানো পরীক্ষা হয়েছে।
- User-supplied icon artwork অপরিবর্তিত copy থেকে 16/24/32/48/64/128/256-pixel ICO ও 256-pixel PNG তৈরি হয়েছে। Test প্রতিটি ICO frame decode করেছে এবং JAR resource যাচাই করেছে। Source artwork assets/educore-source.png ও converter scripts/PrepareIcon.java রাখা আছে।
- বাংলা Library catalogue, stock ও book issue dialog এবং নতুন window/sidebar icon দৃশ্যত পরীক্ষা হয়েছে। Visual QA কেবল disposable preview database ব্যবহার করেছে।
- Final 1.4.0 Windows installer সফলভাবে install হয়েছে (exit 0), installed JAR hash build-এর সঙ্গে মিলেছে এবং existing per-user connection settings অপরিবর্তিত আছে। Installed bundled runtime-এ LibraryRuntimeSmoke save/reopen, issue/return, stock, student isolation ও icon resource পরীক্ষা পাস করেছে। Desktop shortcut উপস্থিত।
