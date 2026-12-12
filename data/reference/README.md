# دادهٔ مرجع (Reference Data)

این پوشه داده‌ای نگه می‌دارد که **مستقیماً از منبع بیرونی** آمده و در اپ قابل استفاده است. دادهٔ خود پروژه در `../dohezari-seed.json` است.

## فایل‌ها

| فایل | منبع | مجوز | کاربرد |
|---|---|---|---|
| `mazanderani-wiktionary.json` | [kaikki.org](https://kaikki.org/dictionary/Mazanderani/) / ویکی‌واژهٔ انگلیسی | CC BY-SA 3.0 | معادل‌های طبری، جستجوی مرجع |
| `mazanderani-wiktionary.jsonl` | همان (دادهٔ خام) | CC BY-SA 3.0 | بازتولید فایل پاک‌شده |

## قواعد استفاده

۱. نام منبع و مجوز **باید** در صفحهٔ «دربارهٔ اپ» و در خروجی داده بیاید.
۲. این داده «مرجع» است، نه «واژهٔ تأییدشده»: هر معادلی که از آن برداشته می‌شود با `status: reported` و نام منبع ثبت می‌شود.
۳. واژه‌های خود گویشور همیشه اولویت دارند؛ اگر با منبع بیرونی اختلاف داشت، نظر گویشور مقدم است.
۴. دادهٔ GPL (مثل Top-1000-Words-in-Gilaki) **در بستهٔ اپ نمی‌آید**؛ فقط لینک می‌شود.

## بازتولید فایل پاک‌شده

```bash
node -e "
const fs=require('fs');
const objs=fs.readFileSync('data/reference/mazanderani-wiktionary.jsonl','utf8')
  .trim().split(/\r?\n/).map(JSON.parse);
const words=objs.map(o=>({
  headword:o.word,
  roman:(o.forms||[]).find(f=>(f.tags||[]).includes('romanization'))?.form||null,
  pos:o.pos||null,
  glosses:(o.senses||[]).map(s=>(s.glosses||[]).join('; ')).filter(Boolean)
})).filter(x=>x.glosses.length).sort((a,b)=>a.headword.localeCompare(b.headword,'fa'));
fs.writeFileSync('data/reference/mazanderani-wiktionary.json',
  JSON.stringify({source:'kaikki.org / en.wiktionary (Wiktextract)',language:'mzn',license:'CC BY-SA 3.0',count:words.length,words},null,1));
"
```

## منابع بررسی‌شده که در بسته نمی‌آیند

فهرست کامل با مجوز و تصمیم استفاده در `../sources.json` آمده است. خلاصه:

- **gilaki.app** — ۸۱۱ واژه، مشارکتی؛ فقط لینک.
- **Top 1000 Words in Gilaki** — GPL-3.0؛ فقط لینک و بازبینی دستی.
- **tabari-dic.ir / mazanddic.ir** — واژه‌نامهٔ آنلاین؛ فقط لینک.
- **Glosbe** — حافظهٔ ترجمه؛ فقط لینک.
