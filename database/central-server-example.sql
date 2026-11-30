-- Run once on the central MySQL server as its administrator.
-- Import schema.sql and sample-data.sql in school_management first.
-- Replace the subnet and this demonstration password before execution.
-- This example permits clients on 192.168.1.*; choose the school's actual subnet.
CREATE USER IF NOT EXISTS 'school_app'@'192.168.1.%' IDENTIFIED BY 'ReplaceWithYourSchoolDatabasePassword!';
GRANT SELECT,INSERT,UPDATE,DELETE ON school_management.* TO 'school_app'@'192.168.1.%';
-- Existing accounts keep their existing password when CREATE USER IF NOT EXISTS is used.
-- Rotate an existing account with ALTER USER through a trusted administrator session.
