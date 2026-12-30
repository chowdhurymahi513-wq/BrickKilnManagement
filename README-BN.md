# Brick Kiln Management — Android starter

## গুরুত্বপূর্ণ
এটি একটি **প্রাথমিক starter project**, সম্পূর্ণ production-ready সংস্করণ নয়। APK build pipeline দেওয়া আছে, কিন্তু প্রথমে build করে error-free হওয়া এবং বাস্তব workbook-এ পরীক্ষা করা জরুরি। Edit/Save-এর পূর্ণ cell-level editing, workbook-এর original formatting preservation, multi-row challan editing, এবং PDF-এর share/save picker পরবর্তী development ধাপে সম্পন্ন করতে হবে।

## অনলাইনে বিনামূল্যে APK বানানো: GitHub Actions
1. https://github.com এ account খুলুন।
2. New repository → নাম `BrickKilnManagement` দিন।
3. ব্যক্তিগত তথ্য/প্রতিষ্ঠানের প্রকৃত ডেটা থাকলে repository **Private** রাখুন।
4. এই ZIP extract করে সব ফাইল repository-তে upload করুন (root-এ `settings.gradle.kts`, `build.gradle.kts`, `app/`, `.github/` থাকবে)।
5. Commit changes করুন।
6. GitHub repository → Actions → `Build Brick Kiln APK` → Run workflow।
7. Build শেষ হলে workflow run খুলুন → নিচে Artifacts → `BrickKiln-debug-apk` download।
8. ZIP extract করে `app-debug.apk` Android ফোনে পাঠান এবং install করুন। ফোনে “Install unknown apps” অনুমতি চাইতে পারে।

GitHub Free-এ private repo-র জন্য নির্দিষ্ট মাসিক Actions quota থাকে; public repository-তে standard runner usage বিনামূল্যে। ব্যক্তিগত/রাজস্ব/মোবাইল ডেটা public repo-তে দেবেন না।

## Project open / edit
Android Studio (ফ্রি): https://developer.android.com/studio
File → Open → project folder → Gradle sync → Run.

## Workbook format
প্রত্যেক data sheet-এ row 1 title, row 3 main header, row 4 subheader এবং data row 5 থেকে শুরু বলে starter code ধরে নিয়েছে। Column index 0-based:
B=1, C=2, D=3, E=4, F=5, G:H=6:7, I:J=8:9, K:L=10:11, M:N=12:13, O:P=14:15, Q=16.

## Current implementation status
- Excel file picker and workbook load (XLSX)
- Sheet dropdown populated from workbook sheets
- Institution dropdown populated from column B group starts
- Group rows gathered until next non-empty column B
- Section/address/mobile and installment/arrears/collection values displayed
- PDF summary generation
- Excel workbook copy saved in app-specific storage

## Known work before real-world use
- Complete editable fields and write-back to exact source cells
- Add per-row installment totals in the presentation
- Add fiscal-year arrears grouped display and challan/amount pairs
- Add Save As / Android share sheet
- Verify Apache POI runtime compatibility and large workbooks on target Android devices
- Test on a copy of the workbook before using official records

Never use the starter on the only copy of important data. Keep backups.
Build retry
