# ROKHOU CINEMA — « Crystal Marquee » (2026-12)

## الهوية البصرية
- **المفهوم:** واجهة سينما كريستالية — جرافيت `#080B11`، لوح `#10151F`، فضّي `#A9B8CC` / `#E8EEF6`، عنبر `#F2B24C` / `#FFE9B8`، ياقوت `#B5243A`، جليد `#A5D6EC`.
- **الشعار الأصلي:** `Crystal Marquee R` — ميدالية ثمانية الأضلاع من بلّورات الأبرشور (Faceted Aperture) بأوجه جليدية/فضية/ياقوتية/عنبرية حول حرف R هندسي بلمسة نجمة، مع مصابيح ماركيه ذهبية حول الإطار. الأصول: `public/redesign/logo.svg`، `logo.webp`، `logo.png`، و`public/favicon.png`.
- **الخلفيات:** `public/redesign/cover.webp` (ستائر مخملية ياقوتية، واجهة مسرح، لافتة ماركيه بمصابيح، شريط فيلم كريستالي متموّج، شظايا بلّور) و`public/redesign/splash.webp` (بوابة سينما عمودية) — WebP ~61KB لكلٍّ.
- **الخطوط:** Cinzel للعناوين اللاتينية (ROKHOU / Cinema)، Cairo/Tajawal للعربية.

## ما تم تغييره (داخل `rokhou-cinema-source.zip` ثم إعادة ضغطه وتحديث نسختي المستودع)
- `src/pages/SplashPage.tsx`: شاشة انطلاق Crystal Marquee كاملة — خلفية WebP، ميدالية متوهّجة بحلقات مصابيح، عنوان ROKHOU/CINEMA، شريط مصابيح، شريط تقدّم، زر تخطٍّ ≥44px بتركيز واضح.
- `src/index.css`: استبدال متغيّرات الثيم (فاتح/داكن) بلوحة Crystal Marquee، إضافة خط Cinzel، وطبقة هوية كاملة: شريط جانبي بإطار ماركيه، لوحة هيرو زجاجية بحدود فضية ومصابيح علوية وشريط جانبي ياقوتي/جليدي، إطارات كروت كريستالية، إطار تركيز D-pad عنبري واضح، شريط تمرير مخصص، واحترام `prefers-reduced-motion`.
- `src/pages/HomePage.tsx`: الهيرو يستخدم `cover.webp` كطبقة أساسية مع خفض طبقة الخلفيات الدوّارة، ولوحة زجاجية `.cm-hero-panel` تحوي الشعار والعنوان والشارة، وزرّا CTA بتصميم ماركيه ذهبي/زجاجي.
- `src/components/layouts/TvShell.tsx`: الشريط الجانبي `.cm-sidebar` وعلامة براند بشعار كريستالي `logo.webp`.
- `index.html`: العنوان `ROKHOU CINEMA — Crystal Marquee`، `theme-color`، وأيقونة الموقع `logo.svg`، وإصلاح `lang="fr"`.
- `resources/android-icons/` + `scripts/patch-android-tv.mjs`: مجموعة أيقونات Launcher متكيّفة (mdpi→xxxhdpi + round + foreground) ولافتة Android TV `tv_banner.png` (640×360) بهوية Crystal Marquee، مع `android:banner="@drawable/tv_banner"` وألوان `colors.xml` (colorPrimary عنبري).
- حُدّثت نسختا الأرشيف: `rokhou-cinema-source.zip` في الجذر و`.github/workflows/rokhou-cinema-source.zip`.

## الوظائف المحفوظة
- جميع الصفحات والمسارات (الرئيسية، البث المباشر، الأفلام، المسلسلات، الرياضة، الأطفال، البحث، المفضلة/السجل، الاشتراكات، الإعدادات، حول التطبيق).
- الترجمة متعددة اللغات، المصادقة/الملف الشخصي عبر Supabase، Xtream/M3U/Stalker، المشغّل، التخزين المحلي، Capacitor/Android TV — دون أي تغيير منطقي.
- لم تُحذف أي بيانات أو صفحات أو أقسام.

## التحقق
- `tsc -p tsconfig.check.json --noEmit`: ناجح.
- `vite build`: ناجح.
- `node --check scripts/patch-android-tv.mjs`: ناجح.
- لقطات قبل/بعد في `redesign-2026/screenshots/rokhou-cinema/` (1440×900).
- بناء APK عبر GitHub Actions (`main.yml` — workflow_dispatch على الفرع) — النتيجة في التقرير النهائي.

## ملاحظات
- تم تصحيح خطأ توقيت في أول لقطة للشاشة الافتتاحية (كانت بيضاء بسبب سباق تحميل Vite البطيء) وأُعيد التقاطها بنجاح.
- أُزيلت علامة BOM من `scripts/patch-android-tv.mjs` قبل إعادة الضغط.
