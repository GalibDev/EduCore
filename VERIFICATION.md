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
