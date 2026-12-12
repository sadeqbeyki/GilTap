# ۰۳ — ساختار داده و جستجو

## ۱. نمای کلی

```
Room (SQLite)
├── entries               واژه‌ها
├── senses                معنی‌ها
├── examples              مثال‌ها
├── dialect_forms         شکل‌های گویشی همان مفهوم
├── proverbs              اصطلاح و ضرب‌المثل
├── relations             مترادف/متضاد/مرتبط
├── media                 رسانه (مسیر فایل)
├── sources               راوی/منبع
├── entry_sources         پیوند چند-به-چند
├── tags / entry_tags     برچسب‌ها
├── languages             زبان‌ها (گیلکی، طبری)
├── dialects              گویش‌ها و مناطق
├── revisions             تاریخچهٔ نسخه‌ها
├── ai_jobs               کارهای هوش مصنوعی
├── attachments           فایل‌های ضمیمه
├── entries_fts (FTS5)    ایندکس جستجو
└── settings (DataStore)  تنظیمات کاربر
```

فایل صوتی و تصویر **در دیتابیس ذخیره نمی‌شوند** (BLOB ممنوع)؛ فقط مسیر نسبی.

---

## ۲. جدول‌های اصلی (خلاصهٔ SQL)

```sql
CREATE TABLE entries (
  id             TEXT PRIMARY KEY,          -- ULID
  headword       TEXT NOT NULL,
  headword_norm  TEXT NOT NULL,
  sort_key       TEXT NOT NULL,
  roman          TEXT NOT NULL,
  ipa            TEXT,
  dialect_id     TEXT NOT NULL REFERENCES dialects(id),
  region         TEXT,
  pos            TEXT NOT NULL,
  status         TEXT NOT NULL DEFAULT 'draft',
  culture_note   TEXT,
  etymology_text TEXT,
  etymology_cert TEXT,
  created_at     INTEGER NOT NULL,
  updated_at     INTEGER NOT NULL,
  revision       INTEGER NOT NULL DEFAULT 1,
  archived       INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE senses (
  id         TEXT PRIMARY KEY,
  entry_id   TEXT NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
  ord        INTEGER NOT NULL,
  gloss_fa   TEXT NOT NULL,
  definition TEXT,
  register   TEXT,
  domain     TEXT,
  confidence TEXT
);

CREATE TABLE examples (
  id        TEXT PRIMARY KEY,
  sense_id  TEXT NOT NULL REFERENCES senses(id) ON DELETE CASCADE,
  text_dialect TEXT NOT NULL,
  text_fa      TEXT,
  audio_path   TEXT,
  source_id    TEXT
);
```

بقیهٔ جدول‌ها به همین شکل؛ نام‌گذاری `snake_case`، کلیدها TEXT (ULID)، تاریخ‌ها epoch میلی‌ثانیه.

### زبان‌ها، گویش‌ها و منطقه‌ها

```sql
CREATE TABLE languages (
  id         TEXT PRIMARY KEY,       -- gilaki, tabari
  name       TEXT NOT NULL,          -- گیلکی
  code       TEXT,                   -- glk / mzn
  is_base    INTEGER NOT NULL DEFAULT 0,
  sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE dialects (
  id          TEXT PRIMARY KEY,       -- dohezari, rashti, galeshi, sari …
  name        TEXT NOT NULL,          -- دوهزاری
  language_id TEXT NOT NULL REFERENCES languages(id),
  parent_id   TEXT,                   -- برای زیرگویش
  is_default  INTEGER NOT NULL DEFAULT 0,
  is_custom   INTEGER NOT NULL DEFAULT 0,  -- گویشی که کاربر ساخته
  color       TEXT,                   -- رنگ برچسب
  sort_order  INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE regions (
  id         TEXT PRIMARY KEY,
  name       TEXT NOT NULL,           -- دوهزار، دیلمان، رشت …
  dialect_id TEXT REFERENCES dialects(id),
  parent_id  TEXT
);
```

- دو زبان پیش‌فرض ساخته می‌شود: `gilaki` (پایه) و `tabari`.
- `dohezari` با `is_default = 1` زیر گیلکی ساخته می‌شود؛ همهٔ واژه‌های تازه با همین گویش و منطقهٔ «دوهزار» پیش‌پر می‌شوند.
- کاربر می‌تواند زیر **هر دو زبان** گویش جدید اضافه کند (`is_custom = 1`)، مثلاً «دوهزار بالا» یا «کلارستاق شرقی». گویش پیش‌فرض حذف نمی‌شود، فقط بایگانی.
- زبان واژه از `dialect.language_id` مشتق می‌شود؛ ستون جداگانه در `entries` لازم نیست.
- معادل‌ها در جدول `dialect_forms` هستند و هیچ‌کدام اجباری نیستند:

```sql
CREATE TABLE dialect_forms (
  id          TEXT PRIMARY KEY,
  entry_id    TEXT NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
  language_id TEXT NOT NULL REFERENCES languages(id),
  dialect_id  TEXT NOT NULL REFERENCES dialects(id),
  form        TEXT NOT NULL,
  roman       TEXT,
  status      TEXT NOT NULL DEFAULT 'reported',  -- reported | confirmed
  source      TEXT,                              -- ویکی‌واژه، نام راوی، کتاب
  note        TEXT
);
```

### ورود دادهٔ اولیه (seed)

فایل `data/dohezari-seed.json` (نسخهٔ ۲) شامل ۳۶ واژه، ۲ زبان و ۱۰ گویش است. هنگام اولین اجرا یا از تنظیمات:

1. `languages` و `dialects` ابتدا درج می‌شوند؛ گویش‌های موجود بازنویسی نمی‌شوند.
2. مقادیر `defaults` (زبان، گویش، منطقه، وضعیت، `needsReview`) روی هر واژه اعمال می‌شود.
3. شناسه‌های خوانا (`dhz-001`) به ULID تبدیل می‌شوند.
4. واژه‌های تکراری (بر اساس `headword_norm` + گویش) رد می‌شوند، نه بازنویسی.
5. `dialectForms` هر واژه با `status: reported` و نام منبع درج می‌شود.
6. ورود داده **همیشه** پیش‌نمایش دارد: «۳۶ واژه، ۰ تکراری، ۳۶ پیش‌نویس».
7. فایل seed جزو بکاپ نیست؛ فقط دادهٔ وارد‌شده بکاپ می‌شود.

نگاشت فیلدهای سادهٔ seed به مدل کامل: `gloss` → `senses[0].glossFa`، `definition` → `senses[0].definitionFa`، `examples` → `senses[0].examples`، `plural` و `verbForms` مستقیم روی واژه، و `dialectForms` به جدول `dialect_forms`.

---

## ۳. نرمال‌سازی فارسی/گیلکی (بحرانی برای جستجو)

تابع `normalizeFa(input)` روی **همهٔ** متن‌های قابل جستجو اجرا و در ستون `_norm` ذخیره می‌شود (هنگام نوشتن، نه هنگام جستجو):

| ورودی | خروجی |
|---|---|
| `ي` `ى` `ئ` | `ی` |
| `ك` | `ک` |
| `ة` `ۀ` | `ه` |
| `أ` `إ` `آ` `ٱ` | `ا` |
| `ؤ` | `و` |
| `ـ` (کشیده) | حذف |
| اعراب (َ ِ ُ ّ ْ ً ٍ ٌ) | حذف |
| نیم‌فاصله U+200C | فاصله |
| فاصلهٔ تکراری | یکی |
| ارقام فارسی/عربی | لاتین |
| `ۊ` `ۇ` `ۆ` `ۈ` | `و` (فقط برای جستجو؛ نمایش دست‌نخورده) |
| `گ` `چ` `پ` `ژ` | حفظ |

نتیجه: «وَآش»، «واش»، «واش» و «واش» همه یک نتیجه می‌دهند.

همچنین `normalizeLatin(q)` : کوچک‌کردن حروف، حذف اعراب لاتین (`ā→a`, `š→s`, `č→c`…) تا تایپ ساده هم کار کند.

---

## ۴. مرتب‌سازی الفبایی گیلکی

ترتیب مرجع:

```
ا ب پ ت ث ج چ ح خ د ذ ر ز ژ س ش ص ض ط ظ ع غ ف ق ک گ ل م ن و ه ی
```

`sort_key` هنگام ذخیره ساخته می‌شود: هر نویسه به یک رقم دوعددی نگاشت می‌شود و بقیهٔ رشته پس از آن می‌آید. مزیت: `ORDER BY sort_key` بدون مقایسهٔ سفارشی در Kotlin.

واژه‌های با «آ» زیر «ا» و واژه‌های با «ۊ» زیر «و» می‌آیند.

---

## ۵. جدول جستجوی FTS5

```sql
CREATE VIRTUAL TABLE entries_fts USING fts5(
  entry_id UNINDEXED,
  headword, headword_variants,
  roman, roman_plain,        -- با و بدون اعراب
  glosses, glosses_en,
  definitions,
  examples, proverbs,
  tags,
  tokenize = 'unicode61 remove_diacritics 2'
);
```

استراتژی جستجو (به ترتیب اولویت):

۱. **پیشوند سرشناسه** — `headword_norm LIKE 'x%'` → سریع‌ترین و طبیعی‌ترین
۲. **FTS کامل** — `entries_fts MATCH 'x*'` روی همهٔ فیلدها
۳. **لاتین** — اگر ورودی لاتین بود، `roman_plain`
۴. **فازی** — اگر نتیجه کمتر از ۳ بود: فاصلهٔ ویرایشی (Levenshtein) روی ۵۰۰ سرشناسهٔ نزدیک
۵. **مترادف** — جستجوی معنی فارسی هم نتیجه می‌دهد («دختر» → «کور»)
۶. **انگلیسی** — از فاز انگلیسی، `glosses_en` و `entries.english` هم جستجو می‌شوند («grass» → «پیجه»)

> در پیاده‌سازی فعلی (MVP) جستجو در حافظه روی `entries` + معنی‌ها + معادل‌ها + انگلیسی + برچسب‌ها انجام می‌شود؛ FTS5 در فاز رشد داده اضافه می‌شود.

> برای تضمین وجود FTS5 با توکنایزر مناسب روی همهٔ دستگاه‌ها، از **SQLite بسته‌بندی‌شده** (`androidx.sqlite:sqlite-bundled`) استفاده می‌کنیم، نه SQLite سیستم.

کارایی هدف: ۱۰٬۰۰۰ واژه، جستجو زیر ۱۰۰ms روی گوشی میان‌رده.

**فیلترها** روی `languages` / `dialects` اعمال می‌شوند، نه روی متن: «گیلکی» همهٔ گویش‌های زیرمجموعه را می‌آورد و «دوهزاری» فقط همان گویش را.

---

## ۶. رسانه

```
files/
  audio/<entryId>/<ulid>.m4a     Opus/AAC، مونو، 32kbps، 16kHz
  audio/raw/<jobId>.m4a          ضبط خام قبل از تبدیل
  images/<entryId>/<ulid>.webp   حداکثر 1600px
  exports/<date>-giltap.zip
```

قواعد:
- ضبط خام **هرگز حذف نمی‌شود** تا اگر رونویسی خطا داشت قابل بازگشت باشد.
- هر فایل صوتی یک رکورد `media` با مدت، حجم، گوینده و کیفیت دارد.
- فشرده‌سازی پس از ضبط در `WorkManager` انجام می‌شود تا رابط کند نشود.
- حداکثر مدت هر یادداشت صوتی: ۱۰ دقیقه (برای جلوگیری از فایل‌های غول‌آسا).

---

## ۷. تاریخچه و نسخه‌ها

هر ذخیره یک رکورد در `revisions` می‌سازد:

```sql
CREATE TABLE revisions (
  id TEXT PRIMARY KEY,
  entry_id TEXT NOT NULL,
  revision INTEGER NOT NULL,
  snapshot_json TEXT NOT NULL,   -- کل واژه در آن لحظه
  change_note TEXT,
  actor TEXT,                    -- human | ai
  created_at INTEGER NOT NULL
);
```

- «بازگردانی به نسخهٔ قبل» برای هر واژه ممکن است.
- تغییرات AI با `actor='ai'` مشخص می‌شوند تا قابل ردیابی باشد.

---

## ۸. پشتیبان‌گیری و خروجی

**قالب بستهٔ پشتیبان (ZIP):**

```
giltap-backup-2026-12-12.zip
├── manifest.json      { schemaVersion, appVersion, createdAt, counts }
├── entries.jsonl      هر خط یک واژه کامل
├── dialects.json
├── sources.json
├── tags.json
└── media/…
```

- `schemaVersion` اجازهٔ مهاجرت بین نسخه‌ها را می‌دهد.
- خروجی‌های افزودنی: CSV (برای Excel)، JSON (برای پژوهش)، PDF (برای چاپ فرهنگ)، Markdown (برای وب).
- اشتراک‌گذاری با SAF انجام می‌شود (بدون نیاز به مجوز ذخیره‌سازی).

**بازیابی:** بررسی نسخه → پیش‌نمایش تعداد واژه‌ها → انتخاب «ادغام» یا «جایگزینی».

---

## ۹. مهاجرت دیتابیس

- نسخه‌بندی با `Room Migration`، هر تغییر جداگانه.
- قانون: هیچ ستونی بدون مقدار پیش‌فرض حذف نمی‌شود؛ ابتدا `deprecated` سپس در نسخهٔ بعد حذف.
- تست مهاجرت با `MigrationTestHelper` و فایل دیتابیس نمونه از هر نسخه.

---

## ۱۰. دادهٔ مرجع بیرونی

دو نوع داده داریم:

| نوع | جای نگهداری | مثال |
|---|---|---|
| دادهٔ خود کاربر | جدول‌های اصلی (`entries`, …) | ۳۶ واژهٔ دوهزاری |
| دادهٔ مرجع | فایل جدا در `data/reference/` | واژه‌های مازندرانی ویکی‌واژه |

- دادهٔ مرجع **هیچ‌وقت** مستقیم به `entries` نمی‌رود؛ فقط در جستجو/پیشنهاد معادل نشان داده می‌شود.
- هر معادلی که از مرجع پذیرفته شود، با `status: reported` و `source` ثبت می‌شود.
- منابعی که مجوز بازتوزیع ندارند (gilaki.app، دیکشنری‌های آنلاین، مجموعهٔ GPL) فقط لینک می‌شوند.
- فهرست کامل منابع و مجوزها: `data/sources.json` و `data/reference/README.md`.
