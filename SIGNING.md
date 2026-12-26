# ساخت کلید امضا و نسخه نهایی (فقط با گوشی)

## ۱. ساخت کلید در ترمینال KALI MOBILE
صفحه‌کلید را انگلیسی کنید. دستورها را یکی‌یکی بزنید:

```bash
apt update && apt install -y openssl
mkdir -p ~/signing && cd ~/signing
read -rsp "Password: " P; echo; export P
openssl req -x509 -newkey rsa:2048 -nodes -days 10000 -subj "/CN=Kali Mobile" -keyout key.pem -out cert.pem
openssl pkcs12 -export -name kali -inkey key.pem -in cert.pem -out release.p12 -passout env:P
rm key.pem cert.pem
base64 -w0 release.p12 > release-key.txt
unset P
```

هنگام `Password:` چیزی نمایش داده نمی‌شود. رمز قوی (حداقل ۱۲ حرف) بگذارید و جایی امن بنویسید.

## ۲. بردن فایل‌ها به گوشی
ابزارها ← مدیریت فایل ← پوشه `signing` ← هر دو فایل `release.p12` و `release-key.txt` را «ذخیره در گوشی» کنید.

**`release.p12` و رمز را حتماً نگه دارید.** بدون آن‌ها نمی‌توانید نسخه بعد را روی نسخه نصب‌شده آپدیت کنید. این فایل را هرگز در مخزن آپلود نکنید.

## ۳. ثبت در GitHub
مخزن ← Settings ← Secrets and variables ← Actions ← New repository secret (در صورت نیاز Desktop site):

| Name | Secret |
|---|---|
| `SIGNING_KEY_BASE64` | کل متن داخل `release-key.txt` (باز کنید، Select all، Copy) |
| `SIGNING_PASSWORD` | همان رمز |

بعد `release-key.txt` را از گوشی پاک کنید.

## ۴. Workflow جدید
فایل `.github/workflows/build.yml` را در GitHub باز کنید ← آیکن مداد ← همه را پاک و محتوای `build.yml` جدید را جای‌گذاری ← Commit.

## ۵. ساخت
تب Actions ← Build APK ← Run workflow. پس از تیک سبز، `KaliMobile-release-apk` را دانلود کنید.
برای انتشار عمومی، گزینه publish را فعال کنید (ابتدا بخش «پیش از انتشار» در README را بخوانید).

## ۶. نصب
امضای Release با نسخه آزمایشی فرق دارد، پس باید نسخه Debug **حذف** شود و **Kali و همه فایل‌های داخلش پاک می‌شوند.** پیش از حذف، فایل‌های مهم (و `release.p12`) را در گوشی ذخیره کنید. این فقط یک بار لازم است.
