# ۰۶ — فناوری و ساختار پروژه

## نسخه‌های پایه

| جزء | نسخه پیشنهادی | یادداشت |
|---|---|---|
| Android Gradle Plugin | 8.7+ | |
| Kotlin | 2.1+ | با K2 Compose Compiler |
| minSdk | 26 (Android 8) | پوشش ~۹۵٪ گوشی‌ها |
| targetSdk | 36 | الزام Play برای انتشار جدید |
| Compose BOM | 2026.x | Material 3 |
| JDK | 21 | |

## کتابخانه‌ها

| نیاز | کتابخانه |
|---|---|
| UI | Jetpack Compose + Material 3 |
| ناوبری | Navigation Compose (type-safe routes) |
| دیتابیس | Room 2.7+ |
| SQLite تضمینی (FTS5) | `androidx.sqlite:sqlite-bundled` |
| DI | Hilt |
| ترجیحات | DataStore (Proto) |
| ضبط صدا | `MediaRecorder` / `AudioRecord` (Opus) |
| پخش صدا | Media3 ExoPlayer |
| موج صدا | Compose Canvas + `AudioRecord` RMS |
| گفتار به متن | `SpeechRecognizer` + `RecognizerIntent` |
| گفتار آفلاین (فاز ۳) | sherpa-onnx یا whisper.cpp |
| متن به گفتار (خواندن معنی) | Android TTS (fa-IR) |
| HTTP | Retrofit + OkHttp + kotlinx.serialization |
| AI | Gemini REST API (`generateContent` با `responseSchema`) |
| امنیت کلید | `androidx.security:security-crypto` |
| کارهای پس‌زمینه | WorkManager |
| صفحه‌بندی | Paging 3 |
| تصویر | Coil |
| تاریخ شمسی | `kotlinx-datetime` + کتابخانهٔ تقویم جلالی |
| فونت | Vazirmatn (OFL) برای فارسی + Gentium Plus (OFL) برای آوانگاری |
| طراحی | توکن‌ها و مؤلفه‌ها طبق `10-design-system.md`؛ `dynamicColor` خاموش |
| تست | JUnit5، Turbine، Room MigrationTestHelper، Compose UI Test، Maestro |

> **مهم:** برای اینکه FTS5 و توکنایزر روی همهٔ گوشی‌ها یکسان باشد، SQLite مخصوص خود اپ را بارگذاری می‌کنیم. SQLite سیستم اندروید بین نسخه‌ها متفاوت است.

## ساختار پوشه‌ها

```
app/src/main/java/ir/gilan/giltap/
├── core/
│   ├── database/      Room، DAOها، مهاجرت‌ها
│   ├── datastore/     تنظیمات
│   ├── network/       Gemini، مدل‌های درخواست/پاسخ
│   ├── audio/         ضبط، پخش، موج
│   ├── text/          نرمال‌سازی، آوانگاری، مرتب‌سازی
│   └── ui/            تم، اجزای مشترک، فونت
├── feature/
│   ├── home/          فهرست و جستجو
│   ├── entry/         نمایش مدخل
│   ├── capture/       شیت ثبت، ضبط، رونویسی
│   ├── review/        بازبینی پیش‌نویس AI
│   ├── form/          فرم دستی
│   └── settings/      تنظیمات، گویش‌ها، خروجی
├── domain/
│   ├── model/         Entry, Sense, DialectForm…
│   ├── repository/    رابط‌ها
│   └── usecase/       ساخت مدخل، اعتبارسنجی، خروجی
└── GilTapApp.kt
```

الگو: **MVVM + UDF** — هر صفحه `UiState` تغییرناپذیر و `Intent`/`Action` دارد. منطق کسب‌وکار در use case، نه در ViewModel.

## ذخیرهٔ کلید و امنیت

- کلید Gemini در `EncryptedSharedPreferences` (MasterKey در Keystore).
- لاگ‌ها در نسخهٔ انتشار خاموش؛ هیچ متن کاربر در Crashlytics نمی‌رود.
- بدون تحلیلگر رفتار شخص ثالث در MVP.

## تست

| لایه | هدف |
|---|---|
| واحد | نرمال‌سازی، مرتب‌سازی، اعتبارسنجی JSON، ساخت پرامپت |
| دیتابیس | مهاجرت، جستجوی FTS، کوئری‌های فارسی |
| UI | جریان ثبت با صدا با میکروفن شبیه‌سازی‌شده، صفحهٔ بازبینی |
| سرتاسری (Maestro) | «ضبط → پیش‌نویس → ذخیره → جستجو» |
| دستگاه واقعی | حداقل ۳ گوشی: ضعیف/متوسط/پرچمدار |

## تصویر و صدا

- آیکون تطبیقی (Adaptive Icon) + آیکون تک‌رنگ برای تم‌ها.
- Splash با `androidx.core.splashscreen`.
- حجم هدف APK: زیر ۳۵MB (بدون مدل آفلاین)؛ با مدل آفلاین: ۱۲۰–۲۰۰MB.

## یکپارچه‌سازی AI — نکتهٔ فنی

Gemini با `responseMimeType: application/json` و `responseSchema` خروجی ساخت‌یافته می‌دهد؛ همان schema فایل `04-flows-and-ai.md` مستقیم به API داده می‌شود (تبدیل به فرمت OpenAPI-subset). این کار نیاز به ترمیم JSON را کم می‌کند.

```kotlin
// شبه‌کد
val body = GenerateContentRequest(
  contents = listOf(Content(parts = listOf(Part(text = prompt)))),
  generationConfig = GenerationConfig(
    temperature = 0.2f,
    responseMimeType = "application/json",
    responseSchema = EntrySchema
  )
)
```

## عملکرد

- جستجو: ایندکس FTS + پیشوند؛ صفحه‌بندی ۳۰تایی.
- فهرست: `LazyColumn` با `key` پایدار.
- تصاویر: WebP و بارگذاری تنبل.
- فشرده‌سازی صدا در WorkManager با محدودیت «شارژ/شبکه».
- Startup: بدون مقداردهی سنگین؛ دیتابیس با `createFromAsset` در صورت وجود دادهٔ اولیه.

## دادهٔ اولیه

- امکان همراه‌کردن یک فرهنگ پایه (مثلاً ۵۰۰ واژهٔ تأییدشده) به‌عنوان دیتابیس آماده.
- اگر حجم کم است، `assets/seed.json` و درج هنگام اولین اجرا.
