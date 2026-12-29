## সংস্করণ 1.4.3 — স্বয়ংক্রিয় Class 1–10

Administrator-এর Classes and Subjects খুললে Class 1–10-এর অনুপস্থিতগুলো যোগ হয়। ওই class-এ কোনো Section না থাকলে A তৈরি হয়। আগে থাকা class, section, student বা attendance মুছে/rename করা হয় না। 7 ও Class 7 একই grade হিসেবে শনাক্ত করে নতুন duplicate এড়ানো হয়; আগে দুটোই থাকলে কোনোটিই মুছে না। Refresh করলেও duplicate হবে না। Student form বন্ধ করে আবার খুললে নতুন তালিকা পাওয়া যাবে। 1.4.x থেকে নতুন SQL migration লাগবে না। Standard class delete করলে পরের Refresh-এ আবার তৈরি হবে; অতিরিক্ত class Add দিয়ে যোগ করা যায়।

## সংস্করণ 1.4.2 — সহজ Class ও Family Login

- নতুন Class তৈরির সময় Initial Section দেওয়া যায়; default A। একই সঙ্গে Class ও Section save হয়।
- Student Add/Edit form-এ ঐচ্ছিক Student Username/Password ও Parent Name/Username/Password দেওয়া যায়। Account ও student record একই transaction-এ save হয়; ভুল হলে কোনো অংশই save হয় না। নতুন password অন্তত ৮ অক্ষরের দিন।
- Students তালিকায় একজনকে select করে Login / Parent Accounts খুলুন। সংশ্লিষ্ট account, সন্তান, class/section দেখা যাবে। Add Parent Login-এ ওই সন্তান আগে থেকেই selected থাকে। Edit / Reset / Links দিয়ে username/password ও child links পরিবর্তন করা যায়। পুরোনো password দেখা যায় না; নতুন password দেওয়া যায়।
- একই parent-এর আরও সন্তান link করতে নতুন duplicate account নয়, Edit / Reset / Links ব্যবহার করুন। Student form-এর optional login fields শুধু নতুন account তৈরির জন্য; পুরোনো account reset করতে Login / Parent Accounts ব্যবহার করুন।
- 1.4.0/1.4.1 database-এর জন্য নতুন SQL migration নেই। আগের version-এর বাকি migrations থাকলে যথারীতি চালাতে হবে।

## সংস্করণ 1.4.1

Login screen-এর স্কুলের নাম এখন Green Valley School / গ্রিন ভ্যালি স্কুল। 1.4.0 থেকে এই update-এর জন্য নতুন database migration লাগবে না।

# School Management System — বাংলা নির্দেশিকা

Java Swing দিয়ে তৈরি একটি স্কুল ম্যানেজমেন্ট ডেস্কটপ অ্যাপ্লিকেশন। ডেটা সংরক্ষণে MySQL, সংযোগে JDBC ও MySQL Connector/J এবং build-এর জন্য Maven ব্যবহার করা হয়েছে। কোড `ui`, `model`, `service`, `dao` ও `database` প্যাকেজে আলাদা করা আছে।

অ্যাপে চারটি role রয়েছে: **Administrator**, **Teacher**, **Student** ও **Parent**। ছয়টি দেওয়া mockup অনুসারে navy sidebar, teal button, হালকা banner ও টেবিল তৈরি করা হয়েছে। আলাদা proposal file পাওয়া যায়নি; লিখিত চাহিদা ও ছয়টি ছবির ভিত্তিতে কাজ করা হয়েছে।

## Library ও নতুন app icon — সংস্করণ 1.4.0

এই version-এ নতুন Library panel এবং ব্যবহারকারীর দেওয়া EduCore artwork-ভিত্তিক app/EXE/shortcut icon আছে। Library-ও বাংলা/English দুই ভাষায় ব্যবহার করা যায়। Windows পুরোনো icon cache করলে shortcut থেকে অ্যাপ বন্ধ করে আবার খুলুন; দরকার হলে পুরোনো pinned shortcut unpin করে নতুন Start Menu shortcut pin করুন। Database-এ এর কোনো প্রভাব নেই।

**আগের ব্যবহারকারী:** database backup নিয়ে অ্যাপ বন্ধ করুন, `EduCore-Setup-1.4.3.exe` install করুন। MySQL/XAMPP-এ database administrator হিসেবে `school_management` নির্বাচন করে নতুন install folder-এর `app/database/upgrade-1.4.0.sql` একবার চালান। উদাহরণের path নিজের আসল install folder অনুযায়ী বদলাবেন:

```sql
USE school_management;
SOURCE C:/Users/YourName/AppData/Local/EduCore/app/database/upgrade-1.4.0.sql;
```

এই additive script দুটি library table যোগ করে; existing school records ও পুরোনো loans মুছে না। আবার চালানো যায়। **1.2.0-এর আগের database** হলে প্রথমে `upgrade-1.2.0.sql`, তারপর `upgrade-1.4.0.sql` চালান। পুরোনো database-এ `schema.sql`/`sample-data.sql` পুনরায় import করবেন না। নতুন খালি database-এ standard scripts import করলে ৩টি demo book থাকবে; existing database upgrade-এ নিজে Add Book থেকে বই যোগ করবেন।

Library ব্যবহার:

1. Administrator login করে sidebar-এর **Library / লাইব্রেরি** খুলুন। **Add Book** দিয়ে অনন্য book code, বইয়ের নাম, লেখক, optional ISBN ও মোট কপি দিন। নাম/লেখক/ISBN/code দিয়ে search করা যাবে।
2. Catalogue-এর বই নির্বাচন করে **Issue Book** চাপুন। Student ও ফেরতের শেষ তারিখ নির্বাচন করে save করুন। Issue date আজকের date; due date আজ বা পরের দিন হতে হবে। নতুন ধার দেওয়ার default due date আজ থেকে ১৪ দিন পরে।
3. একই student-কে একই বইয়ের unreturned copy আবার দেওয়া যাবে না। Available stock শেষ হলে issue বন্ধ হবে। মোট কপি বর্তমানে ধার দেওয়া কপির নিচে নামানো যাবে না।
4. **Loans & Returns** tab-এ student/book দিয়ে search করুন। **Overdue only** টিক দিলে শেষ তারিখ পার হওয়া unreturned books আসবে। Due date-এর দিন পর্যন্ত overdue ধরা হয় না।
5. Loan নির্বাচন করে **Return Selected Book** চাপুন। Return সম্পন্ন হলে available copy বাড়বে; একই loan দুবার return করা যাবে না। Loan history থাকা বই delete করা যায় না।
6. Teacher শুধু catalogue ও stock দেখবেন। Student/Parent portal-এর **Library** tab-এ শুধু নিজের/নির্বাচিত linked সন্তানের ধার ও ফেরতের তথ্য দেখাবে। Issue/return বা inventory পরিবর্তন শুধু Administrator করবেন। Fine calculation, payment, teacher borrowing বা reservation এই basic version-এ নেই।

মূল দেওয়া artwork `assets/educore-source.png`-এ আছে। `scripts/PrepareIcon.java` থেকে 16, 24, 32, 48, 64, 128 ও 256 pixel-এর ICO এবং application PNG তৈরি হয়। Artwork অপরিবর্তিত থাকে; ছোট icon-এ তার লেখা কম স্পষ্ট হতে পারে। Build PC-তে assets আবার তৈরি করতে:

```powershell
java scripts/PrepareIcon.java assets/educore-source.png assets/educore.ico src/main/resources/school/ui/educore.png
```

## বাংলা ও English — সংস্করণ 1.3.0

Login screen এবং dashboard-এর **Language / ভাষা** তালিকা থেকে **বাংলা** নির্বাচন করুন। Login, database setup, navigation, record forms, attendance, marks/results ও Student/Parent portal বাংলায় ব্যবহার করা যাবে। আবার **English** বেছে নিলেই ইংরেজিতে ফিরবে। Windows user-এর ভাষার পছন্দ সংরক্ষিত থাকবে; পরেরবার অ্যাপ খুললে সেটি ব্যবহার হবে।

বাংলা keyboard দিয়ে নাম ও অন্যান্য text লিখতে পারবেন। Marks, attendance date, admission date ও database port-এ বাংলা অঙ্ক দিলে অ্যাপ সেগুলো পড়তে পারবে। নাম, ID, password, class/subject-এর সংরক্ষিত নাম বা database-এর তথ্য ভাষা বদলানোর কারণে অনুবাদ বা পরিবর্তন করা হয় না। Date-এর format এখনও YYYY-MM-DD; দশমিক নম্বরে dot ব্যবহার করুন।

**1.2.0 থেকে 1.3.0 update:** অ্যাপ বন্ধ করে নতুন installer চালান। নতুন কোনো SQL migration লাগবে না। **1.1.0 বা পুরোনো database** হলে নিচের নির্দেশনা অনুসারে বিদ্যমান `upgrade-1.2.0.sql` একবার চালাতে হবে। Database বা আগের তথ্য মুছবেন না।

পুরোনো database হাতে তৈরি করলে encoding `latin1` হতে পারে। সেক্ষেত্রে বাংলা নাম save করতে সমস্যা হলে backup নিয়ে database administrator হিসেবে `USE school_management;` এবং নিজের install folder-এর `app/database/enable-bengali-text.sql` চালান। এটি text columns-কে utf8mb4 করে; rows মুছে না। নতুন database `create-database.sql` দিয়ে তৈরি করলে utf8mb4 থাকে। শুধু UI বাংলায় দেখানোর জন্য এই script লাগে না।

## নতুন Student ও Parent login — সংস্করণ 1.2.0

Login screen-এ এখন **Administrator / Teacher / Student / Parent** role নির্বাচন করা যায়। Student নিজের profile, date-wise attendance, attendance rate, subject marks ও exam result দেখতে পারবেন। Parent **Select Child** থেকে শুধু নিজের সঙ্গে যুক্ত সন্তান নির্বাচন করে একই তথ্য দেখতে পারবেন। কোনো account অন্য ছাত্রের পুরো class roster বা ব্যক্তিগত record দেখতে বা attendance/marks পরিবর্তন করতে পারবে না।

### আগে থেকে চালু database আপডেট করা

প্রথমে database backup নিন। নতুন `EduCore-Setup-1.4.3.exe` install করুন। পুরোনো database-এ **শুধু** `database/upgrade-1.2.0.sql` একবার database administrator হিসেবে চালাতে হবে। এই script কেবল দুটি নতুন table যোগ করে; আগের student, staff, attendance বা marks বদলায় না। একই script আবার চালালেও existing tables মুছে যায় না।

নতুন EXE install করার পরে EduCore shortcut → **Open file location → app → database** থেকে `upgrade-1.2.0.sql`-এর আসল path নিন। XAMPP Shell বা MySQL client-এ database administrator হিসেবে login করে নিচের command চালান। দ্বিতীয় command-এর example path নিজের install path দিয়ে বদলাতে হবে:

```sql
USE school_management;
SOURCE C:/Users/YourName/AppData/Local/EduCore/app/database/upgrade-1.2.0.sql;
```

পুরোনো database-এ `schema.sql` বা `sample-data.sql` আবার import করবেন না। Upgrade script কোনো demo Student/Parent account তৈরি করে না। নিচের Administrator screen দিয়ে প্রয়োজনীয় accounts তৈরি করুন। নতুন খালি database-এ `schema.sql` ও `sample-data.sql` import করলে চার role-এর demonstration accounts তৈরি হয়; মোট ১৪টি table থাকবে। Staff `users` table-এ ৩টি demo account এবং আলাদা `portal_accounts` table-এ ২টি demo account থাকে।

### Administrator কীভাবে account তৈরি করবেন

1. Administrator হিসেবে login করে **Student / Parent Logins** খুলুন। আগে Student Management-এ student record তৈরি থাকতে হবে।
2. **Add Student Login**-এ username, display name, কমপক্ষে ৮ অক্ষরের password ও নির্দিষ্ট student নির্বাচন করে save করুন। একজন student-এর একটি Student login রাখা যায়।
3. **Add Parent Login**-এ parent-এর username, নাম, password ও সন্তান নির্বাচন করুন। একাধিক সন্তান দিতে Ctrl চেপে তালিকা থেকে নির্বাচন করুন।
4. Account নির্বাচন করে **Edit / Reset / Links** থেকে password reset, parent-এর child links পরিবর্তন বা account disable করতে পারবেন। Edit-এ password ফাঁকা রাখলে আগের password থাকবে। Existing account-এর role edit করা যায় না; প্রয়োজনে নতুন সঠিক account তৈরি করুন।
5. Disabled account নতুন করে login করতে পারবে না। আগে login করা থাকলেও পরের data request-এ access বন্ধ হবে। Child link সরালে parent-এর সেই শিশুর পরের request প্রত্যাখ্যান হবে।
6. **Delete Account** শুধু login ও child links মুছে; school student records, marks ও attendance মুছে না। তবে linked account থাকা student record সরাসরি delete করা যায় না।

Student ও Parent account administrator তৈরি করবেন; self-registration বা নিজে থেকে অন্য শিশুকে link করার ব্যবস্থা নেই। Username staff ও portal accounts-এর মধ্যে পুনর্ব্যবহার করা যায় না। সব account-এ salted password hash ব্যবহার হয়।

## Setup.exe দিয়ে অন্য PC-তে install করা

1. `EduCore-Setup-1.4.3.exe` নামিয়ে double-click করুন। Installer-এর নির্দেশনা অনুসরণ করে install করুন। এটি Windows x64-এর জন্য; Java বা Maven আলাদা install করতে হবে না।
2. Desktop বা Start Menu থেকে **EduCore** খুলুন।
3. প্রথমবার **Database Setup** খুলবে। স্কুলের MySQL server IP/hostname, port, database name, database username ও database password দিন। এগুলো application-এর admin/teacher login থেকে আলাদা।
4. **Test Connection** চাপুন। সফল হলে **Save & Continue** চাপুন এবং নিজের নির্বাচিত role-এর account দিয়ে login করুন।
5. অন্য প্রতিটি PC-তেও একই server ও database-এর তথ্য দিন। সবার তথ্য একই কেন্দ্রীয় database-এ থাকবে। সাধারণ client PC-তে MySQL install করতে হবে না।

Connection settings বদলাতে Login screen-এর **Database Settings** ব্যবহার করুন। Installed app-এর settings `%APPDATA%\EduCore\database.properties`-এ প্রতি Windows user-এর জন্য আলাদাভাবে থাকে; upgrade/uninstall-এ settings বা server-এর school data মুছে যায় না। এই file-এ database password থাকে, তাই এটি share করবেন না। Command-line `-Dschool.config` দিলে সেই explicit path প্রাধান্য পায়। Source/পুরোনো portable launch-এর ক্ষেত্রে বিদ্যমান `config/database.properties` আগে ব্যবহার হয়; installed EXE সেটি নিজে থেকে নেয় না।

Default connection security **Encrypted (required)**। Server-এর certificate যাচাই করার সঠিক trust configuration থাকলে **Verify server identity** ব্যবহার করা যায়। **Local demo (no encryption)** শুধু local demo-এর জন্য। সাধারণ remote connection-এ encryption বন্ধ করবেন না।

Installer school server তৈরি করে না। Database administrator-কে নিচের one-time setup করতে হবে। SQL scripts install folder-এর `app/database`-এ এবং বাংলা নির্দেশিকা `app/README.md`-এ থাকে; default install location `%LOCALAPPDATA%\EduCore`।

### কেন্দ্রীয় MySQL server একবার প্রস্তুত করা

- স্কুলের server PC-তে MySQL install করে `database/create-database.sql`, `schema.sql` ও `sample-data.sql` একবার import করুন। আগে থেকে live database থাকলে sample data আবার import করবেন না।
- Server-এর স্থায়ী LAN IP বা DNS hostname নির্ধারণ করুন। অন্য PC-এর wizard-এ `localhost` দিলে সেই PC-কেই বোঝাবে; কেন্দ্রীয় server-এর IP দিন।
- `database/central-server-example.sql`-এ subnet ও password নিজের স্কুল অনুযায়ী বদলে administrator হিসেবে চালান। উদাহরণের `192.168.1.%` কেবল example; নিজের client subnet দিন। শুধু `localhost` user তৈরি করলে অন্য PC থেকে login হবে না।
- MySQL server-কে নির্ধারিত network interface-এ connection নিতে configure করুন। প্রয়োজন হলে firewall-এ শুধু স্কুলের client subnet থেকে MySQL port অনুমোদন করুন। Database সরাসরি public internet-এ উন্মুক্ত করবেন না; অন্য network হলে managed VPN/private network ব্যবহার করুন।
- Administrator স্কুলের database connection details client PC-গুলোর দায়িত্বপ্রাপ্ত ব্যক্তিকে দেবেন। App user-দের নিজস্ব admin/teacher login থাকবে।

এই repository-এর মূল প্রস্তুত demo server শুধু loopback-এ চলে; এটি স্বয়ংক্রিয়ভাবে অন্য PC-তে network access দেয় না।

### Windows EXE installer আবার তৈরি করা

শুধু build PC-তে JDK 21, Maven ও [WiX Toolset 3.14.1](https://github.com/wixtoolset/wix3/releases/tag/wix3141rtm) প্রয়োজন। `JAVA_HOME` সেট করে Maven এবং WiX-এর `candle.exe`/`light.exe` PATH-এ দিন। তারপর:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/package-installer.ps1
```

WiX PATH-এ না থাকলে `-WixHome C:\tools\wix314` দিন। Script tests চালিয়ে bundled runtime-সহ EXE, Desktop/Start Menu shortcut ও SHA-256 checksum তৈরি করে। Installer current Windows user-এর জন্য install হয়। এটি JDK-এর [jpackage](https://docs.oracle.com/en/java/javase/21/jpackage/packaging-tool-user-guide.pdf) ব্যবহার করে।

App ও installer বর্তমানে digital code-signing certificate দিয়ে signed নয়; Windows publisher-কে verified হিসেবে দেখাবে না।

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
| Student | `student` | `Student@123` | শুধু Arafat Rahman-এর profile, attendance ও results |
| Parent | `parent` | `Parent@123` | শুধু Arafat ও Jannatul-এর linked profile, attendance ও results |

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
java -jar target/school-management-1.4.3.jar
```

এই JAR-এ FlatLaf, Connector/J ও প্রয়োজনীয় library dependencies থাকে। MySQL server ও external configuration লাগবে। Configuration অন্য জায়গায় রাখলে:

```powershell
java -Dschool.config=C:/school/database.properties -jar target/school-management-1.4.3.jar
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

`mvn verify` H2-এর MySQL compatibility mode-এ ৪৩টি integration test চালায়। Login, hashing, SQL injection input, record save/edit/reopen/delete/search, required fields, duplicate ID/roll, teacher account/reset, assignment, attendance save/update/duplicate/summary, future date, marks range, transaction rollback, result এবং role permissions পরীক্ষা করা হয়। একই ৪৩টি test MySQL 8.4.13 ও XAMPP MariaDB 10.11.19-এও পাস করেছে। বিস্তারিত `VERIFICATION.md`-এ আছে।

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

Attendance, marks বা অন্য record-এ ব্যবহৃত record delete করা যাবে না। অপ্রয়োজনীয় অব্যবহৃত assignment আগে সরান। Mockup-এর photograph-এর বদলে code-drawn school illustration ব্যবহার করা হয়েছে। Student ও Parent-এর জন্য read-only portal যোগ হয়েছে; attendance dropdown এবং teacher assignment আলাদা tab-এ আছে।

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

## ছোট ব্যবহার নির্দেশিকা

- [Windows-এ install](docs/01-install.md)
- [XAMPP দিয়ে local database](docs/02-xampp.md)
- [Database connection](docs/03-connection.md)
- [Administrator-এর প্রথম কাজ](docs/04-admin.md)
- [Attendance save ও যাচাই](docs/05-attendance.md)
- [Marks ও ফলাফল](docs/06-results.md)
- [Student ও Parent account](docs/07-student-parent.md)
- [পুরোনো database upgrade](docs/08-upgrade.md)
- [সমস্যা হলে](docs/09-troubleshooting.md)
