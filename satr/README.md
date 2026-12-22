# সাতর (Satr)

বাংলা, English এবং العربية লেখার Android অ্যাপ। Kotlin + Jetpack Compose দিয়ে তৈরি।

## Features
- তিন ভাষায় লেখা (Unicode সাপোর্ট, বাংলা লেখা ভাঙে না)
- Bold, Italic, Underline, Strikethrough, হাইলাইট, লেখার আকার, Superscript (x²), Subscript (x₂)
- বাম / মাঝে / ডানে সাজানো
- নিজের TTF/OTF ফন্ট upload করে ব্যবহার
- A4 / A5 / Letter পেজ, পেজের মাঝে gap, পেজ নম্বর, স্বয়ংক্রিয়ভাবে পরের পেজে যাওয়া
- PDF সেভ: যেভাবে স্ক্রিনে দেখা যায়, সেভাবেই
- প্রথমবার ব্যবহারে walkthrough এবং বাটন গাইড

## Open and run
1. Android Studio (Koala বা নতুন) দিয়ে এই ফোল্ডার খুলুন।
2. Sync Project চাপুন। Android Studio প্রয়োজনীয় Gradle wrapper তৈরি করবে।
3. Run চাপুন অথবা Build > Build APK(s)।

## APK from GitHub
`.github/workflows/android.yml` দিয়ে প্রতিটি push-এ APK তৈরি হয়। GitHub-এ Actions ট্যাব থেকে `satr-debug-apk` artifact ডাউনলোড করুন।

## Notes
- ফন্ট: অ্যাপের Aa মেনু থেকে আপনার নিজের ফন্ট যোগ করুন। উদাহরণ: Siyam Rupali, BenSen ইত্যাদির .ttf/.otf ফাইল।
- Alignment পুরো লেখার জন্য একটি সেটিং (সব পেজে একই)।
