# Satr (سطر): native Android (Kotlin + Jetpack Compose)

## APK নেওয়ার উপায়
1. এই সব ফাইল একটি GitHub repository-তে (branch `main`) upload করুন।
2. Actions ট্যাবে **Build Satr APK** চলবে।
3. শেষ হলে `satr-debug-apk` artifact ডাউনলোড করুন।

## Structure
- `Model.kt`: লেখা, ফরম্যাট, পেজ ভাগ করা (pagination)
- `Store.kt`: লেখা সেভ/লোড, ফন্ট আমদানি
- `Export.kt`: PDF তৈরি (ভেক্টর, লেখা selectable)
- `MainActivity.kt`: Compose UI
