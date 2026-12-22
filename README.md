# Satr (سطر)

Bangla, English and Arabic typing app with A4-style pages, formatting, font upload and PDF export.

## APK বানানো (GitHub Actions দিয়ে)
1. এই ফোল্ডারের সব ফাইল একটি GitHub repository-তে upload করুন (branch: main)।
2. Repository-তে **Actions** ট্যাবে যান, **Build APK** চালু হবে।
3. শেষ হলে **satr-debug-apk** artifact ডাউনলোড করুন। ভিতরে app-debug.apk থাকবে।
4. ফোনে APK install করতে "Install unknown apps" অনুমতি দিতে হবে।

## Notes
- পেজ সাইজ: A4 / A5 / Letter। লেখা নিজে থেকে পেজ পরিবর্তন করে।
- PDF প্রতিটি পেজ ছবির মতো করে তৈরি হয়, তাই প্রিন্ট ও দেখায় একই রকম থাকে।
- আপলোড করা ফন্ট শুধু চলমান সেশনে থাকে; লেখা ও পেজ অটো-সেভ হয়।
