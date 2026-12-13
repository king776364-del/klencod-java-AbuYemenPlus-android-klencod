# واتساب أبو يمن بلس — مشروع أندرويد (Java) لـ Klencod IDE

## قبل البناء (مطلوب)
افتح `app/src/main/java/com/abuyemen/plus/Config.java` وعدّل:
- `BASE_URL`: رابط السيرفر بصيغة HTTPS (انظر ملف السيرفر المرفق).
- `GOOGLE_WEB_CLIENT_ID`: معرّف عميل **Web** من Google Cloud Console.

## إعداد Google OAuth
1. Google Cloud Console ← APIs & Services ← OAuth consent screen: أنشئ الشاشة وانشرها (Production) قبل الإطلاق العام.
2. Credentials ← Create OAuth client ID:
   - نوع **Web application** ← انسخ Client ID وضعه في `Config.java` وفي `.env` للسيرفر (`GOOGLE_WEB_CLIENT_ID`).
   - نوع **Android**: Package name = `com.abuyemen.plus`، وSHA-1 للمفتاح الذي يوقّع به Klencod الـ APK.
     (إذا أضفت مفتاح إصدار للمتجر فأضف SHA-1 الخاص به أيضاً.)
3. إذا ظهر خطأ **رمز 10** عند الدخول فالسبب غالباً عدم تطابق الحزمة أو SHA-1.

## ملاحظات
- اسم الحزمة `com.abuyemen.plus` قابل للتغيير (في `app/build.gradle` وملفات Java والـ Manifest) — غيّره قبل النشر إن أردت.
- الإعدادات تفترض AGP 8.2.2 وJDK 17؛ إن كان Klencod يستخدم إصداراً آخر عدّل سطر الإضافة في `build.gradle`.
- ملف Gradle Wrapper غير مضمّن (يستخدم Klencod أدواته).
- التحديث يتم بالاستعلام الدوري أثناء فتح التطبيق؛ إشعارات الخلفية تحتاج Firebase (غير مضمّنة).
- الرسائل ليست مشفّرة من طرف إلى طرف.
- الاسم يحتوي «واتساب» وهو علامة تجارية مسجّلة؛ المتاجر قد ترفض التطبيق بهذا الاسم. يُغيَّر من `res/values/strings.xml`.
