# أنيس | Anis

تطبيق إسلامي عربي حديث مبني باستخدام Kotlin وJetpack Compose.

## التقنيات
- Kotlin
- Jetpack Compose + Material 3
- Gradle Kotlin DSL
- Android 8.0 (API 26) وما فوق
- واجهة عربية RTL مع دعم الوضعين الفاتح والداكن

## البناء
يتولى GitHub Actions تثبيت Gradle وAndroid SDK ثم بناء نسخة Debug APK.

يمكن تشغيل البناء محلياً من جذر المشروع بعد تثبيت JDK 17 وAndroid SDK:

```bash
gradle assembleDebug
```

## حالة المشروع
هذه نقطة انطلاق منظمة ونظيفة. المزايا الدينية (القرآن، الأذكار، الصلاة وغيرها) تضاف تدريجياً مع فصل طبقات العرض والبيانات والمنطق.
