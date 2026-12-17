# فتح مشروع PrintMate في Android Studio

1. فك ضغط `PrintMate-Android-Project.zip` في مجلد محلي.
2. افتح Android Studio واختر **Open** ثم حدد مجلد `PrintMate` الذي يحتوي على `settings.gradle.kts`.
3. اضبط Gradle JDK على JDK 17 من إعدادات Gradle في Android Studio.
4. اسمح لـ Android Studio بتنزيل مكونات Gradle وAndroid SDK المطلوبة، ثم نفّذ Gradle Sync.
5. بعد نجاح المزامنة، اختر تشغيل التطبيق على هاتف Android 10 أو أحدث أو على محاكي.
6. لاختبار الطباعة، ثبّت/فعّل خدمة الطباعة المناسبة لطراز الطابعة، واجعل الهاتف والطابعة على شبكة Wi-Fi نفسها، ثم جرّب ملف PDF صغيرًا.

## إعدادات المشروع المقصودة
- Android Gradle Plugin: 8.2.2
- Gradle: 8.2.1
- JDK: 17
- compileSdk / targetSdk: 34
- minSdk: 29

## تنبيه
هذه خطوات تجهيز وتشغيل، وليست إثباتًا أن البناء أو الطباعة نجحا. يجب التأكد من نجاح Gradle Sync وBuild APK داخل Android Studio قبل اعتماد التطبيق.
