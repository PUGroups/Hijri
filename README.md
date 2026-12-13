# التقويم الهجري والتذكير — Android (Kotlin)

## البناء عبر GitHub Actions
| الحالة | نوع البناء |
|---|---|
| push على main / pull request | **dev** (debug، معرّف `com.hijri.reminder.dev`) |
| تاغ يبدأ بـ `v` مثل `v1.0.0` | **release** موقّع + GitHub Release تلقائي |
| Actions ← Run workflow | تختار `dev` أو `release` |

### التوقيع
التوقيع مدمج داخل `.github/workflows/android.yml` (alias: `hijri`، كلمة السر: `HijriApp2026`)، فلا تحتاج أي إعداد.
اختياري: لاستخدام مفتاحك الخاص أضف الأسرار `KEYSTORE_BASE64` و`KEYSTORE_PASSWORD` و`KEY_ALIAS` و`KEY_PASSWORD` فتُستخدم بدلاً منه.
⚠️ اجعل المستودع خاصاً (Private)، فمن يرى الملف يستطيع التوقيع باسم تطبيقك.

### إصدار نسخة
```bash
git tag v1.0.0 && git push origin v1.0.0
```
احتفظ بملف release.jks وكلماته في مكان آمن، ولا ترفعه إلى المستودع.

## الأصوات
- العربية: `app/src/main/res/raw/v_ar_<المفتاح>.mp3` (47 تسجيلاً بصوت «كريم» — Piper، رخصة MIT).
- الإنجليزية: ضع الملفات بنفس المفاتيح باسم `v_en_<المفتاح>.mp3` وستُستعمل تلقائياً في الوضع الإنجليزي.
- قائمة المفاتيح في `Voice.kt`.
