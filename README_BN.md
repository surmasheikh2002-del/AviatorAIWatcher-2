# Aviator AI Watcher — প্রাথমিক Android Studio প্রজেক্ট

## কী করে
- Android MediaProjection-এর অনুমতি নিয়ে স্ক্রিনের ফ্রেম নেয়।
- Google ML Kit OCR দিয়ে দৃশ্যমান লেখার মধ্যে `1.25x`-এর মতো multiplier খোঁজে।
- সর্বশেষ ১০০টি শনাক্ত মানের গড়, median এবং Low/Medium/High গণনা করে।

## কী করে না
- পরবর্তী Crash Point জানে না।
- কোনো জয়ের/ক্যাশ-আউটের নির্ভরযোগ্য সিগন্যাল দেয় না।
- OCR সবসময় সঠিক নয়; ভুল সংখ্যা বা একই রাউন্ড একাধিকবার ধরতে পারে।
- এটি প্রাথমিক starter project, পরীক্ষিত/প্রকাশযোগ্য APK নয়।

## বিল্ড করার ধাপ
1. কম্পিউটারে Android Studio (Jellyfish বা নতুন) ইনস্টল করুন।
2. Android Studio থেকে **Open** নির্বাচন করে এই ফোল্ডার খুলুন।
3. Gradle sync শেষ হতে দিন; ইন্টারনেট লাগবে dependency নামাতে।
4. একটি Android ফোন USB debugging দিয়ে যুক্ত করুন।
5. Run চাপুন, অথবা Build > Build APK(s) ব্যবহার করুন।
6. ফোনে অ্যাপ খুলে “লাইভ স্ক্রিন পর্যবেক্ষণ শুরু” চাপুন এবং Android-এর screen-capture অনুমতি দিন।
7. Aviator-এ ফিরে যান। অ্যাপটি OCR দিয়ে স্ক্রিনের দৃশ্যমান multiplier পড়ার চেষ্টা করবে।

## গুরুত্বপূর্ণ নোট
- Android 14/15-এ MediaProjection নীতিমালা ও ডিভাইসভেদে আচরণ ভিন্ন হতে পারে; এই starter project-এ foreground service যোগ করা হয়নি। দীর্ঘসময় বা নির্ভরযোগ্য background capture-এর জন্য production implementation দরকার।
- OCR accuracy বাড়াতে পরের সংস্করণে multiplier-এর নির্দিষ্ট screen-region crop, duplicate-round detection এবং manual correction যোগ করা উচিত।
- অনলাইন জুয়া বাংলাদেশে আইনগত ঝুঁকিপূর্ণ হতে পারে। টাকা জমা বা বাজি ধরার সিদ্ধান্তে এই অ্যাপ ব্যবহার করবেন না।
