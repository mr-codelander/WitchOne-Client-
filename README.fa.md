# WitchOne Client V1 — Source + GitHub Actions

این مخزن، سورس اختصاصی WitchOne و گردش‌کار بیلد آن است. خروجی به شکل نسخهٔ Minecraft است، نه مود:

```text
.minecraft/versions/WitchOne-1.8.9/
├── WitchOne-1.8.9.json
├── WitchOne-1.8.9.jar       # bootstrap کوچک شبیه الگوی CM
└── WitchOne_app.jar         # کلاینت کامل 1.8.9 + منابع WitchOne
```

## بیلد با گوشی

1. این پوشه را در یک Repository جدید GitHub آپلود کن.
2. از تب **Actions** گردش‌کار **Build WitchOne Client V1** را اجرا کن؛ با هر Push به شاخهٔ `main` نیز اجرا می‌شود.
3. پس از موفقیت، از بخش Artifacts فایل `WitchOne-Client-V1` را دریافت کن.
4. پوشهٔ `WitchOne-1.8.9` را داخل `.minecraft/versions/` قرار بده و از لانچر Minecraft نسخهٔ `WitchOne-1.8.9` را انتخاب کن.

## پایهٔ فنی

- نسخه: Minecraft Java 1.8.9
- پایهٔ سورس: [MavenMCP-1.8.9](https://github.com/Marcelektro/MavenMCP-1.8.9)؛ سورس بازی در زمان اجرای GitHub Actions دریافت می‌شود تا فایل‌های بازی Mojang داخل این Repository کپی نشوند.
- بیلد پایه: Java 8 + `mvn clean package`.
- ساختار خروجی: یک JAR کوچک نسخه، یک JAR اصلی کلاینت و JSON؛ مشابه الگوی bootstrap بررسی‌شده در `cmclient.zip`.
- بدون Forge، بدون مود Forge و بدون لانچر اختصاصی.
- JARهای CM داخل خروجی WitchOne کپی نمی‌شوند؛ فقط ساختار نسخه بررسی شده و قابلیت‌ها به‌صورت مستقل نوشته شده‌اند.

## فایل‌های تصویری

- `src/main/resources/assets/witchone/textures/gui/mainmenu.png`: بنر اصلی ارسالی؛ تمام صفحه کشیده می‌شود.
- `src/main/resources/assets/witchone/textures/gui/witchone-mark.png`: نشان اختصاصی؛ همچنین در `pack.png` استفاده شده است.

## منوی اصلی

- تصویر بنر خودش نام WitchOne Client را دارد؛ کد هیچ عنوان اضافه‌ای روی آن نمی‌نویسد.
- فقط دو دکمهٔ **Singleplayer** و **Multiplayer** زیر ناحیهٔ لوگو قرار می‌گیرند.
- دکمه‌های **Settings**، **Accounts** و **Exit** در بالا سمت راست و با ترتیب آینه‌ای قرار دارند.
- دکمه‌ها بنفش/مشکی و دارای حالت Hover هستند.

## کلیدها

- Right Shift: باز کردن ClickGUI
- Right Alt: باز کردن Edit HUD
- B: روشن/خاموش کردن Fast Placement
- C: نگه‌داشتن برای Zoom
- F6: ارسال متن آماده (متن پیش‌فرض `gg`؛ مقدار قابل تغییر با JVM property به نام `witchone.autoText`)
- در Freecam: WASD حرکت افقی، Space/Left Shift حرکت عمودی، Left Control افزایش سرعت

## وضعیت قابلیت‌ها در این سورس

| قابلیت | وضعیت سورس فعلی |
|---|---|
| Main Menu اختصاصی | پیاده‌سازی شده |
| ClickGUI و ذخیرهٔ روشن/خاموش ماژول‌ها | پیاده‌سازی شده |
| Edit HUD و ذخیرهٔ موقعیت‌ها | پیاده‌سازی شده |
| Motion Blur | پاس مستقل feedback با OpenGL روی فریم دنیای سه‌بعدی (بدون HUD)؛ نیازمند تست روی کارت‌های گرافیک مختلف |
| Fullbright | پیاده‌سازی شده با بازیابی Gamma قبلی |
| Freecam | نسخهٔ محلی دوربین آزاد؛ حرکت آن به سرور ارسال نمی‌شود |
| Fast Placement | کاهش تایمر کلیک راست در سمت کلاینت |
| Hit Delay Fix | کاهش شمارندهٔ تأخیر کلیک چپ در سمت کلاینت |
| Keystrokes / CPS / FPS / Ping | پیاده‌سازی شده |
| Mini Map | در این نسخه Radar بازیکنان نزدیک است، نه نقشهٔ کامل بلوک‌ها |
| Auto Text | ارسال پیام ذخیره‌شده با F6 |
| Zoom Animations | زوم نرم با C و تغییر ضریب با اسکرول |
| Add Mod | API افزونهٔ اختصاصی WitchOne از مسیر `.minecraft/mods` |
| Hit Color | در ClickGUI به‌عنوان Planned نمایش داده می‌شود؛ هنوز پیاده‌سازی نشده |
| Old Animation | در ClickGUI به‌عنوان Planned نمایش داده می‌شود؛ هنوز پیاده‌سازی نشده |
| OptiFine | در این سورس بسته‌بندی نشده؛ به‌دلیل مجوز توزیع باید جداگانه و با فایل مجاز ادغام شود |

## نکتهٔ تست

این محیط به مخزن GitHub دسترسی شبکه/نوشتن ندارد؛ بنابراین اجرای واقعی workflow و تست داخل بازی را نمی‌توانم تأیید کنم. بیلد اول باید در GitHub اجرا شود تا اگر API یا امضای متدی در نسخهٔ فعلی MavenMCP تغییر کرده بود، خطای کامپایل برطرف شود. Motion Blur نیز نیازمند تست واقعی روی کارت‌های گرافیک مختلف است.
