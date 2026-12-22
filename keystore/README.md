# کلیدهای امضای ثابت ریلیز ماریاگرام

این پوشه شامل کلیدهای دائمی امضا برای تمام پلتفرم‌ها است (فقط در ریپازیتوری **Private** نگهداری شود):

## اندروید (تغییرناپذیر)
- `mariagram-release.jks` — کلید اصلی امضای APK و AAB/BIN (RSA 4096-bit)
- `mariagram-release.jks.base64` — نسخه Base64 کلید اصلی
- `keystore-passwords.properties` و `keystore-passwords.txt` — اطلاعات دسترسی کلید اندروید

## ویندوز، مک و لینوکس (امضای خودکار در ورک‌فلو مستقیم)
- `mariagram-win-codesign.pfx` / `.cer` — گواهی امضای Authenticode ویندوز (RSA 4096-bit، SHA-256)
- `mariagram-mac-codesign.p12` / `.cer` — گواهی امضای macOS (RSA 4096-bit، SHA-256)
- `mariagram-gpg-private.asc` / `mariagram-gpg-public.asc` — کلید امضای GPG (RSA 4096-bit) برای امضای جداگانه `.asc` روی چک‌سام‌ها و بسته‌های لینوکس/سایر پلتفرم‌ها
- `platform-signing.properties` — رمزهای خواندنی توسط `.github/workflows/tag-release-direct.yml`

> **نکته مهم:** گواهی‌های self-signed ویندوز، مک و آیفون اصالت و تغییرنکردن فایل را تضمین می‌کنند، اما برای حذف هشدار سیستمی SmartScreen/Gatekeeper یا نصب مستقیم App Store در iOS، در صورت نیاز بعدی باید گواهی تجاری CA / حساب Apple Developer جایگزین شود.

> **امنیت:** هرگز این کلیدها را حذف یا بازتولید نکنید. پیش از Public کردن ریپازیتوری، تمام رمزها و کلیدهای خصوصی را به GitHub Secrets منتقل کرده و فایل‌های خصوصی را از تاریخچه Git پاک کنید.
