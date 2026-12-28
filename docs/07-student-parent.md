# Student ও Parent account

Administrator-এর Student / Parent Logins screen থেকে accounts তৈরি করুন। Student login-এ একজন student এবং Parent login-এ অন্তত একটি সন্তান নির্বাচন করুন। Parent-এর একাধিক সন্তান দিতে Ctrl-click করুন।

Student নিজের attendance ও results দেখেন। Parent শুধু linked সন্তানের তথ্য দেখেন। দুই role-ই read-only।

Edit / Reset / Links থেকে password reset, child links বদলানো এবং account disable করা যায়। Edit-এ password ফাঁকা রাখলে আগেরটি থাকে। Demo accounts শুধু নতুন sample database-এ: student / Student@123 এবং parent / Parent@123।

## নতুন account তৈরির পূর্ণ ধাপ

1. Students screen-এ সংশ্লিষ্ট student record আছে কিনা দেখুন; না থাকলে আগে তৈরি করুন। শুধু student record যোগ করলে login account তৈরি হয় না।
2. Administrator-এর Student / Parent Logins খুলে Add Student Login অথবা Add Parent Login চাপুন।
3. আলাদা Username, Display Name ও অন্তত ৮ অক্ষরের Password দিন।
4. Student account-এর জন্য Student নির্বাচন করুন। Parent account-এর জন্য Children তালিকায় সন্তান নির্বাচন করুন; একাধিক হলে Ctrl-click করুন। সন্তানের আলাদা Student login থাকা প্রয়োজন নেই।
5. Account enabled টিক রেখে Save Account চাপুন। Success message-এর পরে তালিকায় account যাচাই করুন।
6. Logout করে সঠিক role ও তৈরি করা username/password দিয়ে login করুন।

## Login না হলে

Student/Parent database update-এর error এলে backup নিয়ে upgrade-1.2.0.sql চালান। এটি account তৈরি করে না। Incorrect username/password error এলে Administrator-এর তালিকায় account খুঁজে role, username ও enabled অবস্থা যাচাই করুন। Edit / Reset / Links থেকে নতুন password দিয়ে Save Account করুন। প্রয়োজন ছাড়া sample-data.sql পুনরায় import করবেন না।
