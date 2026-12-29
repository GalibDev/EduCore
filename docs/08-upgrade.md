# পুরোনো database upgrade

1. School database-এর backup নিন এবং অ্যাপ বন্ধ করুন।
2. নতুন EduCore 1.4.1 installer আগের একই install folder-এ চালান।
3. Database administrator হিসেবে school_management নির্বাচন করুন।
4. 1.2.0-এর আগের database হলে নতুন install folder-এর app/database/upgrade-1.2.0.sql আগে চালান। Library tables না থাকলে তারপর upgrade-1.4.0.sql চালান।
5. Administrator login করে Student / Parent Logins থেকে accounts তৈরি করুন।

পুরোনো database-এ schema.sql বা sample-data.sql আবার import করবেন না। Upgrade script কেবল portal tables যোগ করে এবং existing student, teacher, attendance ও marks রাখে। এটি demo Student/Parent account তৈরি করে না।

## 1.4.0 থেকে 1.4.1

এই update-এ login screen-এর নাম Green Valley School / গ্রিন ভ্যালি স্কুল করা হয়েছে। 1.4.0 database ইতিমধ্যে upgrade করা থাকলে নতুন SQL লাগবে না। MySQL-এ থাকা data ও Windows user-এর database settings ব্যবহার করা হবে।

Install করার পরেও HIGH SCHOOL দেখালে পুরোনো app process বন্ধ করে Start menu থেকে আবার খুলুন। Shortcut-এর Properties → Open File Location দিয়ে কোন folder-এর app চলছে দেখুন এবং নতুন installer সেই folder-এ install হয়েছে কিনা মিলিয়ে নিন।

## SOURCE command

MariaDB/MySQL prompt-এ শুধু file path লিখবেন না; আগে SOURCE লাগবে। নিচের YourName নিজের Windows username এবং প্রয়োজনে install folder অনুযায়ী বদলান:

```sql
USE school_management;
SOURCE C:/Users/YourName/AppData/Local/EduCore/app/database/upgrade-1.4.0.sql;
```

Failed to open file হলে আগে path ঠিক করুন। SQL syntax বা অন্য error এলে তার output যাচাই না করে পরের ধাপে যাবেন না।
