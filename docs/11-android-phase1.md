# فاز ۱ — اپ اندروید: مرور و جستجو

این سند وضعیت کد فاز ۱ را ثبت می‌کند: چه چیزی ساخته شد، داده چگونه وارد می‌شود و چطور اجرا/ساخت می‌شود.

## ۱. چه چیزی در این فاز هست

| قابلیت | وضعیت |
|---|---|
| کتابخانهٔ واژه‌ها (۳۶ مدخل دوهزاری) | ✅ |
| جستجوی فارسی با نرمال‌سازی (ی/ک/آ/اعراب/ZWNJ) | ✅ |
| فیلتر زبان (گیلکی/طبری)، گویش، برچسب، حرف اول | ✅ |
| مدخل کامل: معنی، مثال، جمع، صرف فعل، معادل گویشی، نیاز به بازبینی، منبع | ✅ |
| پیشنهاد معادل طبری با برچسب «تأییدنشده» | ✅ (نمایش) |
| افزودن گویش سفارشی زیر هر زبان | ✅ |
| راهنمای «قالب سریع» قابل بستن + بازگردانی از تنظیمات | ✅ |
| تم روشن/تیره، RTL اجباری، فونت وزیرمتن + Gentium | ✅ |
| ویرایش کامل واژه + تاریخچهٔ نسخه و بازگردانی | ✅ فاز ۲ |
| تأیید/رد پیشنهاد معادل (نوشتن `status`) | ✅ فاز ۲ |
| نمایش معادل انگلیسی (فیلد اختیاری) | ✅ فاز ۲ |
| ضبط صدا، تبدیل گفتار، ساختاردهی با Gemini، ثبت واژهٔ تازه | ⏳ ادامهٔ فاز ۲ |

> صفحهٔ «ثبت واژهٔ تازه» هنوز فقط مسیرها را نشان می‌دهد و با پیام «در فاز ۲ فعال می‌شود» برمی‌گردد؛ هیچ داده‌ای جعلی ذخیره نمی‌شود.

## ۲. ساختار پروژه

```
app/src/main/
├── assets/seed/dohezari-seed.json      ← همان data/dohezari-seed.json
├── java/ir/gilan/giltap/
│   ├── GilTapApp.kt                    Application + import اولیه
│   ├── MainActivity.kt
│   ├── data/
│   │   ├── DictionaryRepository.kt
│   │   ├── local/  Entities.kt · DictionaryDao.kt · AppDatabase.kt
│   │   ├── prefs/  UserPrefs.kt         (DataStore: راهنمای سریع)
│   │   └── seed/   SeedModels.kt · SeedImporter.kt
│   ├── ui/
│   │   ├── GilTapAppRoot.kt            NavHost + نوار پایین
│   │   ├── components/Components.kt    نشان، چیپ، جستجو، ردیف واژه…
│   │   ├── home/    HomeScreen.kt · HomeViewModel.kt
│   │   ├── entry/   EntryScreen.kt · EntryViewModel.kt
│   │   ├── capture/ CaptureScreen.kt
│   │   ├── settings/SettingsScreen.kt · SettingsViewModel.kt
│   │   └── theme/   Color.kt · Type.kt · Shape.kt · Theme.kt
│   └── util/PersianText.kt             نرمال‌سازی مشترک ذخیره/جستجو
└── res/  font/ (وزیرمتن ×۳، Gentium) · drawable · mipmap-anydpi-v26 · xml · values(-night)
```

## ۳. مدل داده (Room v2)

- `languages` → `dialects` (کلید خارجی، حذف آبشاری)
- `entries` با `languageId`/`dialectId`، `normalized` ایندکس‌شده برای جستجو، `tags` و `needsReview` به‌صورت `|`-جدا، `english` (لیست `|`-جدا)
- `senses`، `examples`، `dialect_forms` (با `status` و `source`)، `verb_forms` (آرایه‌های صیغه به‌صورت JSON)
- `entry_revisions` برای تاریخچه؛ هر ردیف یک snapshot کامل JSON + نوع اقدام + خلاصهٔ فارسی
- `EntryWithDetails` همهٔ روابط را در یک کوئری `@Transaction` می‌آورد.
- مهاجرت `1→2`: افزودن `entries.english` و `senses.glossEn` + ساخت `entry_revisions` و ایندکس آن.

قواعد مهم:

1. `entries.normalized` همیشه با `PersianText.normalize` ساخته می‌شود؛ جستجو هم همان تابع را روی کوئری می‌زند.
2. ایمپورت seed فقط وقتی انجام می‌شود که `COUNT(entries) = 0` باشد؛ روی نصب‌های بعدی دست نمی‌زند.
3. همهٔ ردیف‌های seed با `status = draft` و `romanStatus = approximate` وارد می‌شوند؛ هیچ‌چیز «تأییدشده» علامت نمی‌خورد.
4. معادل‌های طبری موجود در seed با `status = reported` می‌آیند و در UI زیر «پیشنهاد از منابع · تأییدنشده» نمایش داده می‌شوند.
5. هر ایمپورت seed یک نسخهٔ «ایجاد واژه» در `entry_revisions` می‌سازد تا از روز اول تاریخچه داشته باشد.

## ۴. اجرا

```powershell
# با Android Studio: پوشهٔ GilDic را باز کنید و Run بزنید (JDK 17 + Android SDK 35).
# یا از خط فرمان، پس از تنظیم local.properties:
.\gradlew.bat :app:assembleDebug
```

- `local.properties` → `sdk.dir=...` (روی ماشین شما به SDK نصب‌شده اشاره کند).
- minSdk 26، target/compileSdk 35، Kotlin 2.0.21، AGP 8.7.3، Compose BOM 2024.10.01، Room 2.6.1 + KSP.
- `dynamicColor` استفاده نمی‌شود؛ پالت گرم ثابت است. دارک‌مود از تم سیستم پیروی می‌کند.

### وضعیت ساخت (تأییدشده)

| بررسی | نتیجه |
|---|---|
| `:app:assembleDebug` | ✅ موفق — `app/build/outputs/apk/debug/app-debug.apk` (~۱۷٫۸ مگابایت) |
| `:app:testDebugUnitTest` | ✅ ۹ آزمون، ۰ شکست (`PersianTextTest`) |
| `:app:lintDebug` | ✅ ۰ خطا، ۴۰ هشدار (نسخه‌های جدیدتر کتابخانه‌ها و چند نکتهٔ سبک) |
| خروجی Room | ✅ `app/schemas/ir.gilan.giltap.data.local.AppDatabase/2.json` |
| محتوای APK | ✅ `assets/seed/dohezari-seed.json` + هر چهار فونت |
| خروجی نصب‌شدنی | ✅ `dist/giltap-0.2.0-debug.apk` |

> این ساخت روی ماشینی انجام شد که JDK و Android SDK نصب‌شده نداشت؛ ابزارها به‌صورت موقت در
> `%LOCALAPPDATA%\Temp\opencode\giltap-build` نصب شدند. برای کار روزمره، نصب Android Studio
> (که JDK 17 و SDK 35 را همراه دارد) ساده‌تر است؛ سپس `sdk.dir` در `local.properties` را به همان مسیر
> تغییر دهید. فایل `local.properties` در `.gitignore` است.

آزمون‌های `PersianText` این قواعد را قفل می‌کنند: تبدیل ی/ك عربی، حذف اعراب و کشیده، یکسان‌سازی آ/أ/إ،
ZWNJ→فاصله، ارقام فارسی/عربی→لاتین، جمع‌شدن فاصله‌ها و جستجوی چندتوکنی.

## ۵. تصمیم‌های پیاده‌سازی

- **RTL اجباری**: `LocalLayoutDirection = Rtl` در `GilTapTheme` تنظیم می‌شود تا حتی روی گوشی انگلیسی هم فرهنگ راست‌به‌چپ بماند. متن لاتین با `RomanStyle` (Gentium) و تراز چپ نمایش داده می‌شود.
- **اعداد فارسی** با `fa()` در UI؛ داده‌ها همیشه لاتین ذخیره می‌شوند.
- **بدون shadow**: همهٔ کارت‌ها ۱dp border + گوشهٔ ۱۶–۱۷dp، مطابق `docs/10-design-system.md`.
- **واژه‌های ناتمام**: بنر بالای فهرست از `needsReview` ساخته می‌شود و به اولین مدخل ناتمام می‌رود.
- **پیشنهادها در فاز ۱ فقط خواندنی‌اند**؛ دکمه‌های تأیید/رد در فاز ۲ به `dialect_forms.status` وصل می‌شوند.

## ۶. فاز ۲ — پیشرفت

| قابلیت | وضعیت |
|---|---|
| عنوان صفحهٔ واژه (جای «مدخل») | ✅ |
| سرشناسهٔ تک‌خطی با فونت خودتنظیم | ✅ |
| فرم ویرایش کامل + پیام «نسخهٔ تازه» | ✅ |
| تاریخچهٔ نسخه‌ها + بازگردانی | ✅ |
| تأیید/رد پیشنهاد معادل با ثبت نسخه | ✅ |
| فیلد انگلیسی در مدل، فرم ویرایش، نمایش و جستجو | ✅ |
| ضبط صدا + ذخیره در `files/audio/<entryId>/` | ⏳ |
| SpeechRecognizer فارسی → پیش‌نویس | ⏳ |
| Gemini اختیاری با کلید کاربر | ⏳ |
| فرم ثبت واژهٔ تازه (Capture) | ⏳ |

### نکات پیاده‌سازی فاز ۲

- `AutoFitSingleLineText` در `ui/components/AutoFitText.kt` متن را با `maxLines = 1` و `softWrap = false` می‌سنجد و اگر جا نشد اندازه را تا حداقل ۱۸sp کم می‌کند؛ بنابراین «آتِن» و «ایشان» هرگز وسط واژه نمی‌شکنند.
- `EditViewModel` + `EditScreen` فیلدهای اصلی (سرشناسه، آوانگاری، مقوله، معنی فارسی/انگلیسی، تعریف، جمع، برچسب، نکته) را ویرایش می‌کنند و پیشنهادهای معادل را همان‌جا تأیید/رد می‌کنند.
- `DictionaryRepository.saveEntry` فقط وقتی نسخه می‌سازد که چیزی تغییر کرده باشد؛ خلاصهٔ تغییرات («ویرایش: معنی، برچسب‌ها») در تاریخچه دیده می‌شود.
- بازگردانی snapshot را روی فیلدهای اصلی و وضعیت معادل‌ها اعمال می‌کند و خودش نسخهٔ تازه می‌سازد؛ تاریخ پاک نمی‌شود.
- تاریخ شمسی با `android.icu` و تقویم فارسی ساخته می‌شود و اگر در دسترس نبود به میلادی برمی‌گردد (`util/Dates.kt`).
- جستجوی خانه حالا `english` و `glossEn` را هم می‌گردد.

## ۷. گام بعد (ادامهٔ فاز ۲)

1. ضبط صدا (MediaRecorder) + ذخیرهٔ فایل در `files/audio/<entryId>/`.
2. تبدیل گفتار روی دستگاه (SpeechRecognizer فارسی) → پیش‌نویس.
3. اتصال اختیاری Gemini با کلید کاربر (DataStore رمزنگاری‌شده) + بازبینی پیش‌نویس.
4. فرم ثبت واژهٔ تازه و اتصال به همان مسیر نسخه‌دار.
5. آزمون دستی روی دستگاه + به‌روزرسانی `docs/05-screens.md` و prototype.
