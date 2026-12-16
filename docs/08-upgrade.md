# পুরোনো database upgrade

1. School database-এর backup নিন এবং অ্যাপ বন্ধ করুন।
2. নতুন EduCore 1.2.0 installer চালান।
3. Database administrator হিসেবে school_management নির্বাচন করুন।
4. নতুন install folder-এর app/database/upgrade-1.2.0.sql চালান।
5. Administrator login করে Student / Parent Logins থেকে accounts তৈরি করুন।

পুরোনো database-এ schema.sql বা sample-data.sql আবার import করবেন না। Upgrade script কেবল portal tables যোগ করে এবং existing student, teacher, attendance ও marks রাখে। এটি demo Student/Parent account তৈরি করে না।
