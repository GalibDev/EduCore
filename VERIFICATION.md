# Verification record

Verified on Windows x64, November 30, 2026, using Microsoft OpenJDK 21.0.9, Maven 3.9.9, Connector/J 9.2.0 and MySQL Community Server 8.4.13.

- `mvn clean verify`: 10 tests passed, 0 failures, 0 errors, using H2 in MySQL compatibility mode.
- The identical `WorkflowTest` suite against a dedicated MySQL database on port 3307: 10 tests passed, 0 failures, 0 errors. The tested schema and seed data are the supplied SQL scripts.
- The packaged jlink runtime authenticated the demonstration teacher through MySQL, reopened the seeded five-student Class 8/A roster, and calculated the expected seeded results. `school.RuntimeSmoke` printed `Bundled runtime: authentication, MySQL roster and results OK`.
- Visually inspected the login, administrator dashboard, teacher dashboard, attendance and marks/results screens in the running Swing application. Corrected login footer clipping and capped windows to the usable desktop area. Final packaged login launched with the bundled runtime.
- All source files were formatted using Google Java Format.

The tests create fresh JDBC connections for service calls and check persisted values after saves. Authorization is tested through service methods without relying on hidden navigation or disabled buttons. Duplicate inserts and failed multi-step changes are checked for atomic rollback. Test-only visual preview and smoke launchers are not in the application JAR.

See README.md for the full workflow coverage, supported grade rules, setup steps and current-enrollment limitations. These are basic application tests and visual checks, not a load test or a production security audit.
