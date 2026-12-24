package com.rokhou.cinema.data

import com.rokhou.cinema.model.AppLanguage

object Strings {
    private val map: Map<String, Triple<String, String, String>> = mapOf(
        // Brand & Nav
        "app.name" to Triple("روخو سينما", "ROKHOU CINEMA", "ROKHOU CINEMA"),
        "app.tagline" to Triple("سينما ليلية وبث مباشر", "Cinéma nocturne et direct", "Nocturnal cinema & live TV"),
        "nav.home" to Triple("الرئيسية", "Accueil", "Home"),
        "nav.live" to Triple("مباشر", "Live TV", "Live TV"),
        "nav.films" to Triple("أفلام", "Films", "Films"),
        "nav.series" to Triple("مسلسلات", "Séries", "Series"),
        "nav.sport" to Triple("رياضة", "Sport", "Sport"),
        "nav.kids" to Triple("أطفال", "Jeunesse", "Kids"),
        "nav.subs" to Triple("الاشتراكات", "Abonnements", "Subscriptions"),
        "nav.pair" to Triple("ربط الهاتف", "Couplage QR", "QR Pairing"),
        "nav.settings" to Triple("الإعدادات", "Paramètres", "Settings"),
        "nav.about" to Triple("حول التطبيق", "À propos", "About"),
        "nav.more" to Triple("المزيد", "Plus", "More"),

        // Common
        "common.all" to Triple("الكل", "Tout", "All"),
        "common.favorites" to Triple("المفضلة", "Favoris", "Favorites"),
        "common.search" to Triple("بحث...", "Rechercher...", "Search..."),
        "common.play" to Triple("مشاهدة الآن", "Regarder", "Watch now"),
        "common.details" to Triple("التفاصيل", "Détails", "Details"),
        "common.close" to Triple("إغلاق", "Fermer", "Close"),
        "common.cancel" to Triple("إلغاء", "Annuler", "Cancel"),
        "common.save" to Triple("حفظ", "Enregistrer", "Save"),
        "common.delete" to Triple("حذف", "Supprimer", "Delete"),
        "common.edit" to Triple("تعديل", "Modifier", "Edit"),
        "common.add" to Triple("إضافة", "Ajouter", "Add"),
        "common.active" to Triple("نشط", "Actif", "Active"),
        "common.inactive" to Triple("غير نشط", "Inactif", "Inactive"),
        "common.activate" to Triple("تفعيل", "Activer", "Activate"),
        "common.on" to Triple("مفعّل", "Activé", "On"),
        "common.off" to Triple("معطّل", "Désactivé", "Off"),
        "common.live" to Triple("مباشر", "DIRECT", "LIVE"),
        "common.upcoming" to Triple("قادم", "À venir", "Upcoming"),
        "common.min" to Triple("دقيقة", "min", "min"),
        "common.seasons" to Triple("مواسم", "saisons", "seasons"),
        "common.episodes" to Triple("حلقات", "épisodes", "episodes"),
        "common.season" to Triple("الموسم", "Saison", "Season"),
        "common.director" to Triple("الإخراج", "Réalisation", "Director"),
        "common.creator" to Triple("المؤلف", "Créateur", "Creator"),
        "common.cast" to Triple("طاقم العمل", "Distribution", "Cast"),
        "common.noResults" to Triple("لا توجد نتائج مطابقة", "Aucun résultat trouvé", "No matching results"),
        "common.skip" to Triple("تخطي", "Passer", "Skip"),

        // Home
        "home.featured" to Triple("اختيار الليلة", "Sélection du soir", "Tonight's Feature"),
        "home.continue" to Triple("أكمل المشاهدة", "Reprendre la lecture", "Continue Watching"),
        "home.films" to Triple("أحدث الأفلام", "Films à l'affiche", "Featured Films"),
        "home.series" to Triple("مسلسلات مختارة", "Séries populaires", "Popular Series"),
        "home.liveNow" to Triple("قنوات مباشرة الآن", "Chaînes en direct", "Live Channels Now"),
        "home.kids" to Triple("ركن الأطفال", "Coin Jeunesse", "Kids Corner"),
        "home.platforms" to Triple("المنصات", "Plateformes", "Platforms"),
        "home.seeAll" to Triple("عرض الكل", "Tout voir", "See all"),
        "home.noSub" to Triple("لا يوجد اشتراك IPTV مفعّل — وضع المعاينة", "Aucun abonnement IPTV actif — mode aperçu", "No active IPTV subscription — preview mode"),

        // Live TV
        "live.subtitle" to Triple("تصفح القنوات حسب الدولة والباقة", "Parcourez par pays et bouquet", "Browse channels by country & bouquet"),
        "live.countries" to Triple("الدول", "Pays", "Countries"),
        "live.bouquets" to Triple("الباقات", "Bouquets", "Bouquets"),
        "live.channelsCount" to Triple("قناة", "chaînes", "channels"),
        "live.adultLocked" to Triple("الباقة مقفلة برمز الحماية", "Bouquet verrouillé par code PIN", "Bouquet locked by PIN"),

        // Sport
        "sport.subtitle" to Triple("مباريات اليوم والبث الرياضي المباشر", "Matchs du jour et sport en direct", "Today's matches and live sport"),
        "sport.liveMatches" to Triple("مباريات جارية الآن", "En cours", "Live Now"),
        "sport.upcomingMatches" to Triple("مباريات قادمة", "À suivre", "Upcoming"),
        "sport.channels" to Triple("القنوات الرياضية", "Chaînes sport", "Sport Channels"),
        "sport.watchMatch" to Triple("شاهد على", "Regarder sur", "Watch on"),

        // Kids
        "kids.subtitle" to Triple("محتوى آمن وممتع لجميع أفراد العائلة", "Contenu sûr pour toute la famille", "Safe entertainment for the whole family"),
        "kids.films" to Triple("أفلام الأطفال", "Films jeunesse", "Kids Films"),
        "kids.channels" to Triple("قنوات الأطفال", "Chaînes jeunesse", "Kids Channels"),

        // Subscriptions
        "subs.subtitle" to Triple("إدارة روابط Xtream و M3U و Stalker محلياً", "Gérez vos accès Xtream, M3U et Stalker", "Manage Xtream, M3U & Stalker access locally"),
        "subs.add" to Triple("إضافة اشتراك", "Nouvel abonnement", "Add Subscription"),
        "subs.edit" to Triple("تعديل الاشتراك", "Modifier l'abonnement", "Edit Subscription"),
        "subs.pairQr" to Triple("ربط عبر QR", "Coupler via QR", "Pair via QR"),
        "subs.emptyTitle" to Triple("لا توجد اشتراكات مضافة بعد", "Aucun abonnement enregistré", "No subscriptions added yet"),
        "subs.emptyHint" to Triple("أضف اشتراك Xtream Codes أو رابط M3U/M3U8 أو اربط هاتفك عبر رمز QR.", "Ajoutez un accès Xtream, un lien M3U/M3U8 ou associez un téléphone par QR code.", "Add Xtream Codes, an M3U/M3U8 link, or pair a phone via QR code."),
        "subs.name" to Triple("اسم الاشتراك", "Nom de l'abonnement", "Subscription Name"),
        "subs.type" to Triple("نوع الاتصال", "Type de flux", "Connection Type"),
        "subs.server" to Triple("رابط الخادم (Server URL)", "URL du serveur", "Server URL"),
        "subs.username" to Triple("اسم المستخدم", "Utilisateur", "Username"),
        "subs.password" to Triple("كلمة المرور", "Mot de passe", "Password"),
        "subs.m3uUrl" to Triple("رابط M3U / M3U8", "URL M3U / M3U8", "M3U / M3U8 URL"),
        "subs.mac" to Triple("عنوان MAC", "Adresse MAC", "MAC Address"),
        "subs.expires" to Triple("تاريخ الانتهاء (اختياري)", "Expiration (optionnel)", "Expiration (optional)"),
        "subs.deleteConfirmTitle" to Triple("حذف الاشتراك؟", "Supprimer l'abonnement ?", "Delete subscription?"),
        "subs.deleteConfirmBody" to Triple("سيتم إزالة بيانات هذا الاشتراك من جهازك نهائياً.", "Les informations de cet abonnement seront supprimées de l'appareil.", "This subscription will be permanently removed from your device."),
        "subs.qrTitle" to Triple("ربط الجهاز عبر رمز QR", "Couplage mobile par QR", "Pair Device via QR Code"),
        "subs.qrHint" to Triple("امسح هذا الرمز أو افتح شاشة الربط لإدخال بيانات الاشتراك مباشرة.", "Scannez ce code ou ouvrez l'écran de couplage pour saisir vos accès.", "Scan this code or open the pairing form to enter subscription credentials."),
        "subs.openPair" to Triple("فتح شاشة الإدخال", "Ouvrir le formulaire", "Open Pairing Form"),
        "subs.code" to Triple("رمز الجلسة", "Code de session", "Session Code"),
        "subs.hintXtream" to Triple("خادم + مستخدم + كلمة مرور", "Serveur + identifiant + mot de passe", "Server + username + password"),
        "subs.hintM3u" to Triple("رابط قائمة تشغيل .m3u", "Lien de playlist .m3u", ".m3u playlist link"),
        "subs.hintM3u8" to Triple("رابط بث مباشر .m3u8", "Lien de flux direct .m3u8", ".m3u8 live stream link"),
        "subs.hintStalker" to Triple("بوابة Stalker + عنوان MAC", "Portail Stalker + adresse MAC", "Stalker portal + MAC address"),
        "subs.validationError" to Triple("يرجى إدخال اسم الاشتراك ورابط صالح.", "Veuillez renseigner un nom et une URL valide.", "Please provide a name and a valid URL."),

        // Pair
        "pair.subtitle" to Triple("أدخل رمز الجلسة وبيانات اشتراك IPTV لحفظها على هذا الجهاز", "Saisissez le code de session et vos accès IPTV", "Enter the session code and IPTV details to save locally"),
        "pair.sessionCode" to Triple("رمز الاقتران", "Code de couplage", "Pairing Code"),
        "pair.submit" to Triple("تأكيد وحفظ الاشتراك", "Valider et enregistrer", "Confirm & Save Subscription"),
        "pair.success" to Triple("تم ربط الاشتراك وتفعيله بنجاح!", "Abonnement associé et activé !", "Subscription paired and activated!"),

        // Settings
        "settings.subtitle" to Triple("تخصيص اللغة والمشغل والرقابة الأبوية", "Langue, lecteur et contrôle parental", "Language, player and parental control"),
        "settings.general" to Triple("عام", "Général", "General"),
        "settings.language" to Triple("اللغة والاتجاه", "Langue et direction", "Language & Direction"),
        "settings.languageHint" to Triple("تغيير لغة الواجهة (RTL للعربية)", "Changer la langue de l'interface", "Change interface language (RTL for Arabic)"),
        "settings.backgrounds" to Triple("تدوير خلفية الرئيسية", "Rotation des fonds d'écran", "Rotate Hero Backdrop"),
        "settings.backgroundsHint" to Triple("تبديل صور العرض السينمائي تلقائياً", "Alterner les visuels de l'accueil", "Automatically cycle featured artwork"),
        "settings.remote" to Triple("حساسية جهاز التحكم", "Sensibilité télécommande", "Remote Sensitivity"),
        "settings.remoteHint" to Triple("للتنقل على أجهزة Android TV", "Pour la navigation Android TV", "For Android TV navigation"),
        "settings.remoteSlow" to Triple("بطيئة", "Lente", "Slow"),
        "settings.remoteNormal" to Triple("متوسطة", "Normale", "Normal"),
        "settings.remoteFast" to Triple("سريعة", "Rapide", "Fast"),
        "settings.player" to Triple("المشغل", "Lecteur", "Player"),
        "settings.playerEngine" to Triple("محرك التشغيل", "Moteur vidéo", "Player Engine"),
        "settings.quality" to Triple("الجودة المفضلة", "Qualité préférée", "Preferred Quality"),
        "settings.audio" to Triple("لغة الصوت", "Langue audio", "Audio Language"),
        "settings.subtitles" to Triple("الترجمة", "Sous-titres", "Subtitles"),
        "settings.parental" to Triple("الرقابة الأبوية", "Contrôle parental", "Parental Control"),
        "settings.parentalLock" to Triple("قفل باقات البالغين", "Verrouiller les bouquets adultes", "Lock Adult Bouquets"),
        "settings.parentalPin" to Triple("رمز PIN (4 أرقام)", "Code PIN (4 chiffres)", "PIN Code (4 digits)"),
        "settings.pinSaved" to Triple("تم تحديث رمز الحماية", "Code PIN mis à jour", "PIN code updated"),
        "settings.pinInvalid" to Triple("يجب أن يتكون الرمز من 4 أرقام", "Le code doit contenir 4 chiffres", "PIN must be exactly 4 digits"),

        // PIN dialog
        "pin.title" to Triple("محتوى محمي", "Contenu protégé", "Protected Content"),
        "pin.hint" to Triple("أدخل رمز الحماية (الافتراضي: 1234)", "Entrez le code PIN (par défaut : 1234)", "Enter PIN code (default: 1234)"),
        "pin.unlock" to Triple("فتح القفل", "Déverrouiller", "Unlock"),
        "pin.wrong" to Triple("رمز غير صحيح", "Code PIN incorrect", "Incorrect PIN"),

        // Player
        "player.previewMode" to Triple("وضع المعاينة السينمائية — أضف رابط بث M3U/Xtream للبث الفعلي", "Aperçu cinéma — ajoutez un flux M3U/Xtream pour lire en direct", "Cinema preview mode — add an M3U/Xtream link for live playback"),
        "player.connecting" to Triple("جارٍ الاتصال بالبث...", "Connexion au flux...", "Connecting to stream..."),
        "player.liveBadge" to Triple("بث مباشر", "EN DIRECT", "LIVE STREAM"),
        "player.streamError" to Triple("تعذّر فتح رابط البث، تم التحويل لوضع المعاينة.", "Flux indisponible, passage en aperçu.", "Stream unavailable, switched to preview."),

        // About
        "about.subtitle" to Triple("إصدار أندرويد الأصلي بتقنية Jetpack Compose", "Application Android native", "Native Android edition"),
        "about.version" to Triple("الإصدار 1.1.1 (3)", "Version 1.1.1 (3)", "Version 1.1.1 (3)"),
        "about.description" to Triple(
            "روخو سينما هي واجهة سينما وبث مباشر ليلية مصممة للعرض المريح على الهواتف والأجهزة اللوحية وأجهزة Android TV مع دعم كامل للغة العربية (RTL) والفرنسية والإنجليزية.",
            "ROKHOU CINEMA est une interface cinéma nocturne et IPTV pensée pour téléphones, tablettes et Android TV, avec prise en charge complète arabe (RTL), français et anglais.",
            "ROKHOU CINEMA is a nocturnal cinema and IPTV interface crafted for phones, tablets, and Android TV with full Arabic (RTL), French, and English support."
        ),
        "about.devices" to Triple("الأجهزة المدعومة", "Appareils compatibles", "Supported Devices"),
        "about.localNote" to Triple(
            "يتم حفظ جميع الاشتراكات والمفضلة وسجل المشاهدة وإعدادات الرقابة الأبوية محلياً وبأمان على جهازك.",
            "Vos abonnements, favoris, historiques et réglages sont stockés localement sur votre appareil.",
            "All subscriptions, favorites, watch history, and parental settings are stored locally on your device."
        ),
        "subs.sync" to Triple("مزامنة", "Synchroniser", "Sync"),
        "subs.syncing" to Triple("جارٍ المزامنة...", "Synchronisation...", "Syncing..."),
        "subs.syncSuccess" to Triple("تمت المزامنة بنجاح", "Synchronisation réussie", "Sync completed"),
        "subs.syncFailed" to Triple("فشلت المزامنة", "Échec de la synchronisation", "Sync failed"),
        "subs.duplicate" to Triple("تم تحديث الاشتراك الموجود بدلاً من التكرار", "Abonnement existant mis à jour", "Existing subscription updated (duplicate prevented)"),
        "subs.moviesLabel" to Triple("فيلم", "films", "movies"),
        "subs.seriesLabel" to Triple("مسلسل", "séries", "series"),
        "subs.urlInvalid" to Triple("يجب أن يبدأ الرابط بـ http:// أو https://", "L'URL doit commencer par http:// ou https://", "URL must start with http:// or https://"),
        "subs.importedBadge" to Triple("مُستورد من الاشتراك", "Importé depuis l'abonnement", "Imported from subscription"),
        "live.lockParental" to Triple("إعادة القفل", "Verrouiller", "Lock"),
        "player.retry" to Triple("إعادة المحاولة", "Réessayer", "Retry"),
        "player.prevChannel" to Triple("السابقة", "Préc.", "Prev"),
        "player.nextChannel" to Triple("التالية", "Suiv.", "Next"),
        "player.resize" to Triple("الأبعاد", "Format", "Aspect"),
        "series.loadingEpisodes" to Triple("جارٍ تحميل الحلقات...", "Chargement des épisodes...", "Loading episodes..."),
        "series.noEpisodes" to Triple("لم يتم العثور على حلقات", "Aucun épisode disponible", "No episodes available"),
        "home.syncBanner" to Triple("نشط:", "Actif :", "Active:"),
        "nav.music" to Triple("موسيقى", "Musique", "Music"),
        "nav.search" to Triple("بحث", "Recherche", "Search"),
        "nav.profiles" to Triple("الملفات", "Profils", "Profiles"),
        "music.subtitle" to Triple("حفلات وموسيقى وقنوات البث الموسيقي", "Concerts et chaînes musicales", "Concerts & live music channels"),
        "music.liveNow" to Triple("قنوات موسيقية مباشرة", "Chaînes musicales en direct", "Live Music Channels"),
        "music.collections" to Triple("أمسيات موسيقية مختارة", "Sélections musicales", "Curated Music Nights"),
        "live.recent" to Triple("الأخيرة", "Récentes", "Recent"),
        "live.nowPlaying" to Triple("الآن:", "En cours :", "Now:"),
        "search.subtitle" to Triple("ابحث في المباشر والأفلام والمسلسلات بشكل منفصل", "Recherchez Live, Films et Séries séparément", "Search Live TV, Movies & Series separately"),
        "search.recent" to Triple("عمليات بحث أخيرة", "Recherches récentes", "Recent searches"),
        "search.clear" to Triple("مسح", "Effacer", "Clear"),
        "search.hintTv" to Triple("اضغط OK لفتح لوحة المفاتيح", "Appuyez sur OK pour saisir", "Press OK to open keyboard"),
        "settings.bgGallery" to Triple("مكتبة الخلفيات السينمائية", "Galerie de fonds cinéma", "Cinematic Background Gallery"),
        "settings.bgAutoMode" to Triple("تدوير تلقائي كل 60 ثانية", "Rotation auto (60 s)", "Auto-rotate every 60s"),
        "settings.bgManual" to Triple("يدوي", "Manuel", "Manual"),
        "settings.ambientMotion" to Triple("تأثيرات الإضاءة المحيطية", "Effets lumineux subtils", "Ambient Lighting Motion"),
        "settings.ambientMotionHint" to Triple("حركة إضاءة خفيفة فوق الخلفية (تُوقف أثناء التشغيل)", "Lueurs douces (désactivées pendant la lecture)", "Subtle light drift (paused during playback)"),
        "settings.bgActiveLabel" to Triple("مفعل:", "Actif :", "Active:"),
        "profiles.title" to Triple("ملفات المشاهدة", "Profils", "Viewer Profiles"),
        "profiles.subtitle" to Triple("بدّل بين الحساب الرئيسي وملف الأطفال", "Basculez entre profil principal et enfants", "Switch between main and kids profiles"),
        "profiles.add" to Triple("ملف جديد", "Nouveau profil", "New Profile"),
        "profiles.nameHint" to Triple("اسم الملف", "Nom du profil", "Profile name"),
        "profiles.kidsToggle" to Triple("ملف أطفال آمن (يُقفل المحتوى الحساس)", "Mode enfants sécurisé", "Kids-safe mode (locks adult content)"),
        "profiles.switched" to Triple("تم التبديل إلى", "Profil actif :", "Switched to"),
        "profiles.kidsBadge" to Triple("أطفال", "Enfants", "Kids"),
        "player.fullscreen" to Triple("ملء الشاشة", "Plein écran", "Fullscreen"),
        "player.tracks" to Triple("الصوت والترجمة", "Audio & sous-titres", "Audio & Subs"),
        "home.quickAccess" to Triple("وصول سريع", "Accès rapide", "Quick Access"),
        "films.featured" to Triple("فيلم مميز", "Film à la une", "Featured Film"),
        "series.featured" to Triple("مسلسل مميز", "Série à la une", "Featured Series"),
        "common.resume" to Triple("متابعة", "Reprendre", "Resume"),
    )

    fun t(lang: AppLanguage, key: String): String {
        val triple = map[key] ?: return key
        return when (lang) {
            AppLanguage.AR -> triple.first
            AppLanguage.FR -> triple.second
            AppLanguage.EN -> triple.third
        }
    }
}
