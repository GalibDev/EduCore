-- Run as a MySQL administrator. Change this demonstration database password.
CREATE DATABASE IF NOT EXISTS school_management CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'school_app'@'localhost' IDENTIFIED BY 'ChangeThisDatabasePassword!';
GRANT SELECT,INSERT,UPDATE,DELETE ON school_management.* TO 'school_app'@'localhost';
