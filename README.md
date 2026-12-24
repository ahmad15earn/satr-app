# সাতর · Satr

**বাংলা, English আর العربية লেখার একটি পরিষ্কার, দ্রুত Android অ্যাপ।**  
Kotlin + Jetpack Compose দিয়ে তৈরি, সম্পূর্ণ অফলাইনে কাজ করে।

![Satr logo](app/src/main/res/drawable/satr_logo.png)

## যা যা আছে

- **তিন ভাষার লেখা** — বাংলা, English ও العربية একই ডকুমেন্টে, ইউনিকোড ও RTL সাপোর্টসহ।
- **পেজ মডেল** — A4, A5 ও Letter কাগজ; লেখা বাড়লে নিজে থেকেই পরের পেজে যায়; নিচে পেজ নম্বর।
- **রিচ ফরম্যাটিং** — Bold, Italic, Underline, Strikethrough, হাইলাইট, লেখার আকার, Superscript (x²), Subscript (x₂)।
- **সাজানো** — বাম, মাঝে বা ডানে; পুরো ডকুমেন্টে একই নিয়ম।
- **নিজের ফন্ট** — TTF/OTF ফাইল যোগ করে লেখা ও PDF—দুটোতেই ব্যবহার।
- **PDF ও প্রিন্ট** — PDF চাপলে আগে প্রিন্ট প্রিভিউ দেখা যায়; সেখান থেকে স্ক্রিনে দেখার মতোই লেআউটে PDF সেভ বা প্রিন্ট করা যায়।
- **অটো-সেভ** — লেখার সময় নিজে থেকেই ফোনে সেভ হয়; অ্যাপ বন্ধ করলেও লেখা থাকে।
- **মোশন ও অ্যাক্সেসিবিলিটি** — প্রেস ফিডব্যাক, পেজ ও স্ক্রিন ট্রানজিশন, স্প্রিং অ্যানিমেশন; সিস্টেমের "Remove animations" সেটিং সম্মান করে।

## Build

প্রয়োজন: JDK 17 এবং Android SDK (API 34)। প্রজেক্ট রুট থেকে:

```bash
./gradlew :app:assembleDebug
```

তৈরি হওয়া APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Android Studio-তে রুট ফোল্ডার খুলে **Run** চাপলেও অ্যাপ চলবে।

## GitHub Actions দিয়ে APK

1. কোড GitHub-এর `main` ব্রাঞ্চে push করুন।
2. **Actions → Build Satr APK** ওয়ার্কফ্লো শেষ হওয়া পর্যন্ত অপেক্ষা করুন।
3. `satr-debug-apk` artifact ডাউনলোড করে `app-debug.apk` ইনস্টল করুন।

## Project structure

```text
app/src/main/java/com/satr/app/
├── MainActivity.kt          # edge-to-edge activity, store/font bootstrap
├── data/
│   ├── DocStore.kt          # atomic JSON persistence for documents
│   └── Fonts.kt             # built-in + user-uploaded fonts
├── editor/
│   ├── DocEditor.kt         # editing state, formatting, auto-pagination
│   └── RichFormat.kt        # Compose span conversion
├── model/Models.kt          # document, paper, alignment, attributes
├── pdf/
│   ├── PdfExporter.kt       # pagination + WYSIWYG PDF rendering
│   └── SatrPrintAdapter.kt  # system print adapter
└── ui/
    ├── SatrApp.kt           # home → editor → print preview navigation
    ├── Home.kt              # library, search, empty state
    ├── Editor.kt            # page canvas, zoom, format bar
    ├── PrintPreview.kt      # paginated preview, PDF save, print
    ├── Dialogs.kt           # guide + font bottom sheet
    ├── components/          # motion + shared controls
    └── theme/Theme.kt       # flat editorial palette
```

## নোট

- ডকুমেন্ট ও ফন্ট অ্যাপের নিজস্ব স্টোরেজে থাকে; কোনো ইন্টারনেট অনুমতি লাগে না।
- পুরোনো `www/` ভিত্তিক web build বাদ দিয়ে অ্যাপটি এখন একটিমাত্র native Kotlin project।
