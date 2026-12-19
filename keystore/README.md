# Release Signing Keystore

برای انتشار در **کافه‌بازار** و **مایکت** باید از یک کلید امضای اختصاصی و دائمی استفاده کنید (این دو مارکت کلید دیباگ را قبول نمی‌کنند و برای آپدیت نسخه‌های بعدی دقیقاً همان کلید اول لازم است).

## چرا کلید و پسورد در گیت ذخیره نمی‌شود؟
ذخیره فایل `.jks` یا فایل متنی پسورد داخل ریپازیتوری باعث می‌شود هر کسی که به کد دسترسی داشته باشد بتواند نسخه جعلی با امضای شما بسازد. بهترین روش دائمی و امن، ساخت یک‌باره کلید روی سیستم خودتان، بکاپ آفلاین و ثبت آن در **GitHub Actions Secrets** است.

## ۱) ساخت کلید دائمی (فقط یک‌بار)
```bash
keytool -genkeypair -v \
  -keystore keystore/mariagram-release.jks \
  -alias mariagram \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

## ۲) تبدیل کلید به Base64
- در Linux / macOS:
```bash
base64 -w 0 keystore/mariagram-release.jks
```
- در Windows (PowerShell):
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("keystore\mariagram-release.jks"))
```

## ۳) ثبت در GitHub → Settings → Secrets and variables → Actions
این ۴ سکرت را دقیقاً با همین نام‌ها بسازید:
- `RELEASE_KEYSTORE_BASE64`: خروجی Base64 فایل `.jks`
- `RELEASE_STORE_PASSWORD`: رمز فایل keystore
- `RELEASE_KEY_ALIAS`: همان alias (مثلاً `mariagram`)
- `RELEASE_KEY_PASSWORD`: رمز کلید alias

از این به بعد، ورکفلو به‌صورت خودکار برای **تمام** نسخه‌های بعدی یک فایل **APK یونیورسال کم‌حجم R8** امضاشده با همین کلید ثابت (مناسب کافه‌بازار، مایکت و نصب مستقیم) همراه با `mapping.txt` تولید می‌کند.

> نکته: یک نسخه پشتیبان آفلاین از `mariagram-release.jks` و رمزهای آن در جای امن خارج از ریپازیتوری نگه دارید. پوشه `keystore/` در `.gitignore` محافظت شده تا فایل‌های کلید و رمز به اشتباه کامیت نشوند.
