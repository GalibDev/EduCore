# XAMPP দিয়ে local database

1. XAMPP Control Panel-এ MySQL Start করুন এবং port দেখুন।
2. XAMPP Shell-এ `mysql -u root` চালান; root password থাকলে `mysql -u root -p` ব্যবহার করুন।
3. নতুন database-এর জন্য install folder-এর `app/database/create-database.sql` চালান।
4. `USE school_management;` এবং `SHOW TABLES;` চালান।
5. কেবল খালি database-এ `schema.sql`, তারপর `sample-data.sql` import করুন।

MariaDB prompt-এ file চালানোর ধরন: `SOURCE C:/your/install/path/app/database/schema.sql;`। নিজের আসল path দিন। ERROR হলে পরের script চালানোর আগে সমস্যাটি ঠিক করুন।
