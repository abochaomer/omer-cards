package com.omer.cards.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.omer.cards.model.AppUiTheme
import com.omer.cards.model.CardQrTarget
import com.omer.cards.model.CardTemplate
import com.omer.cards.model.CardThemePreset
import com.omer.cards.model.QrDotStyle
import com.omer.cards.model.QrKind

data class AppStrings(
    val isArabic: Boolean,
    val appTitle: String,
    val langToggleLabel: String,
    // Bottom Nav
    val navCards: String,
    val navQrStudio: String,
    val navScanner: String,
    // Main Card Screen
    val cardDefaultTitle: String,
    val newCardBtn: String,
    val emptyCardBannerHint: String,
    val editCardBtn: String,
    val presentShort: String,
    val shareShort: String,
    val saveShort: String,
    val moreShort: String,
    val shareVcfBtn: String,
    val duplicateCardBtn: String,
    val deleteCardBtn: String,
    // Editor Tabs & Actions
    val tabProfile: String,
    val tabContacts: String,
    val tabDesignQr: String,
    val pickPhotoBtn: String,
    val rotatePhotoBtn: String,
    val removePhotoBtn: String,
    val lblTemplate: String,
    val lblTheme: String,
    val lblQrStyle: String,
    val lblQrTarget: String,
    val lblCenterBadge: String,
    val lblCardName: String,
    val lblFullName: String,
    val lblJobTitle: String,
    val lblCompany: String,
    val lblBio: String,
    val lblLocation: String,
    val lblPhone: String,
    val lblWhatsapp: String,
    val lblEmail: String,
    val lblLinkedin: String,
    val lblWebsite: String,
    val saveChanges: String,
    // Sample preview placeholders when card is empty
    val sampleName: String,
    val sampleJob: String,
    val sampleCompany: String,
    val sampleLocation: String,
    // Card QR captions
    val scanToConnect: String,
    val scanWhatsApp: String,
    val scanLinkedIn: String,
    val scanWebsite: String,
    val presentModeHint: String,
    val closeBtn: String,
    // QR Studio Tab
    val studioTitle: String,
    val studioSub: String,
    val lblQrCaption: String,
    val lblColorPalette: String,
    val fldUrl: String,
    val fldWaPhone: String,
    val fldWaMessage: String,
    val fldWifiSsid: String,
    val fldWifiPassword: String,
    val fldWifiHidden: String,
    val fldWifiOpen: String,
    val fldLat: String,
    val fldLng: String,
    val fldEmailTo: String,
    val fldEmailSubject: String,
    val fldFreeText: String,
    val saveToHistoryBtn: String,
    val savedHistoryTitle: String,
    val emptyQrPrompt: String,
    // Secondary Scanner Tab
    val scannerTitle: String,
    val scannerSub: String,
    val startCameraBtn: String,
    val stopCameraBtn: String,
    val scanFromGalleryBtn: String,
    val scannedResultTitle: String,
    val copyTextBtn: String,
    val openLinkBtn: String,
    val saveContactBtn: String,
    val noQrFoundInImage: String,
    // Feedback messages
    val savedToGalleryMsg: String,
    val copiedMsg: String,
    val savedHistoryMsg: String,
    val deleteConfirmMsg: String
) {
    fun uiThemeName(t: AppUiTheme): String = when (t) {
        AppUiTheme.LIGHT -> if (isArabic) "فاتح" else "Light"
        AppUiTheme.GRAY -> if (isArabic) "رمادي" else "Gray"
        AppUiTheme.NIGHT -> if (isArabic) "ليلي" else "Night"
    }

    fun templateName(t: CardTemplate): String = when (t) {
        CardTemplate.LINKEDIN_CLASSIC -> if (isArabic) "كلاسيك" else "Classic"
        CardTemplate.EXECUTIVE_SPLIT -> if (isArabic) "عريض" else "Split"
        CardTemplate.CONFERENCE_BADGE -> if (isArabic) "طولي" else "Badge"
    }

    fun themeName(t: CardThemePreset): String = when (t) {
        CardThemePreset.LINKEDIN_LIGHT -> if (isArabic) "أزرق رسمي" else "LinkedIn Blue"
        CardThemePreset.CLEAN_MINIMAL -> if (isArabic) "كحلي فاتح" else "Clean Slate"
        CardThemePreset.OMER_EMERALD -> if (isArabic) "زمردي داكن" else "Emerald Dark"
        CardThemePreset.LINKEDIN_DARK -> if (isArabic) "أزرق ليلي" else "Midnight Blue"
        CardThemePreset.ROYAL_GOLD -> if (isArabic) "ذهبي فخم" else "Royal Gold"
        CardThemePreset.INDIGO_EXEC -> if (isArabic) "بنفسجي عصري" else "Indigo Pro"
    }

    fun dotStyleName(s: QrDotStyle): String = when (s) {
        QrDotStyle.ROUNDED -> if (isArabic) "مستدير" else "Rounded"
        QrDotStyle.DOTS -> if (isArabic) "نقاط" else "Dots"
        QrDotStyle.CLASSIC -> if (isArabic) "مربع" else "Classic"
    }

    fun qrTargetName(t: CardQrTarget): String = when (t) {
        CardQrTarget.VCARD -> if (isArabic) "حفظ جهة الاتصال (vCard)" else "Full Contact (vCard)"
        CardQrTarget.WHATSAPP -> if (isArabic) "محادثة واتساب" else "WhatsApp Chat"
        CardQrTarget.LINKEDIN -> if (isArabic) "حساب لينكد إن" else "LinkedIn Profile"
        CardQrTarget.WEBSITE -> if (isArabic) "الموقع الإلكتروني" else "Website"
    }

    fun qrCaptionForTarget(t: CardQrTarget): String = when (t) {
        CardQrTarget.VCARD -> scanToConnect
        CardQrTarget.WHATSAPP -> scanWhatsApp
        CardQrTarget.LINKEDIN -> scanLinkedIn
        CardQrTarget.WEBSITE -> scanWebsite
    }

    fun qrKindName(k: QrKind): String = when (k) {
        QrKind.URL -> if (isArabic) "رابط" else "URL"
        QrKind.WHATSAPP -> if (isArabic) "واتساب" else "WhatsApp"
        QrKind.WIFI -> if (isArabic) "واي فاي" else "Wi-Fi"
        QrKind.VCARD_QUICK -> if (isArabic) "جهة اتصال" else "Contact"
        QrKind.LOCATION -> if (isArabic) "موقع" else "Location"
        QrKind.EMAIL -> if (isArabic) "بريد" else "Email"
        QrKind.TEXT -> if (isArabic) "نص" else "Text"
    }
}

val ArabicStrings = AppStrings(
    isArabic = true,
    appTitle = "Business Card Maker",
    langToggleLabel = "EN",
    navCards = "البطاقات",
    navQrStudio = "صانع QR",
    navScanner = "قارئ QR",
    cardDefaultTitle = "بطاقة",
    newCardBtn = "جديدة",
    emptyCardBannerHint = "اضغط «تعديل البطاقة» لإضافة اسمك وصورتك وبيانات التواصل",
    editCardBtn = "تعديل وتخصيص البطاقة",
    presentShort = "عرض",
    shareShort = "مشاركة",
    saveShort = "حفظ",
    moreShort = "المزيد",
    shareVcfBtn = "مشاركة كملف جهة اتصال (.vcf)",
    duplicateCardBtn = "إنشاء نسخة من البطاقة",
    deleteCardBtn = "حذف البطاقة",
    tabProfile = "الهوية",
    tabContacts = "التواصل",
    tabDesignQr = "التصميم و QR",
    pickPhotoBtn = "اختيار صورة",
    rotatePhotoBtn = "تدوير 90°",
    removePhotoBtn = "حذف",
    lblTemplate = "تخطيط البطاقة",
    lblTheme = "ألوان البطاقة",
    lblQrStyle = "شكل نقاط الباركود",
    lblQrTarget = "عند مسح الباركود يفتح",
    lblCenterBadge = "إظهار الصورة أو الأحرف وسط الباركود",
    lblCardName = "عنوان البطاقة (مثلاً: بطاقة العمل)",
    lblFullName = "الاسم الكامل",
    lblJobTitle = "المسمى الوظيفي",
    lblCompany = "الشركة أو المؤسسة",
    lblBio = "نبذة مختصرة (اختياري)",
    lblLocation = "المدينة / الدولة",
    lblPhone = "رقم الهاتف",
    lblWhatsapp = "رقم الواتساب (مع رمز الدولة مثل 9665...)",
    lblEmail = "البريد الإلكتروني",
    lblLinkedin = "حساب لينكد إن (الرابط أو اسم المستخدم)",
    lblWebsite = "الموقع الإلكتروني",
    saveChanges = "حفظ",
    sampleName = "الاسم الكامل",
    sampleJob = "المسمى الوظيفي",
    sampleCompany = "اسم الشركة أو الجهة",
    sampleLocation = "المدينة",
    scanToConnect = "امسح لحفظ جهة الاتصال",
    scanWhatsApp = "امسح للمراسلة على واتساب",
    scanLinkedIn = "امسح لزيارة لينكد إن",
    scanWebsite = "امسح لزيارة الموقع",
    presentModeHint = "وجّه كاميرا الهاتف الآخر نحو الرمز لحفظ بياناتك مباشرة",
    closeBtn = "إغلاق",
    studioTitle = "صانع الباركود المخصص",
    studioSub = "أنشئ رمز QR أنيق للروابط أو الواتساب أو الواي فاي بضغطة زر",
    lblQrCaption = "عنوان أسفل الباركود (اختياري)",
    lblColorPalette = "الألوان",
    fldUrl = "رابط الموقع (https://...)",
    fldWaPhone = "رقم الواتساب مع رمز الدولة",
    fldWaMessage = "رسالة جاهزة (اختياري)",
    fldWifiSsid = "اسم شبكة Wi-Fi",
    fldWifiPassword = "كلمة المرور",
    fldWifiHidden = "شبكة مخفية",
    fldWifiOpen = "شبكة مفتوحة بدون كلمة مرور",
    fldLat = "خط العرض (Latitude)",
    fldLng = "خط الطول (Longitude)",
    fldEmailTo = "البريد الإلكتروني",
    fldEmailSubject = "الموضوع",
    fldFreeText = "أدخل النص هنا...",
    saveToHistoryBtn = "حفظ بالسجل",
    savedHistoryTitle = "الرموز المحفوظة",
    emptyQrPrompt = "أدخل البيانات بالأعلى لمعاينة رمز QR مباشرة",
    scannerTitle = "قارئ الباركود السريع",
    scannerSub = "اقرأ أي باركود من صورة محفوظة بجهازك أو عبر الكاميرا",
    startCameraBtn = "مسح بالكاميرا",
    stopCameraBtn = "إيقاف الكاميرا",
    scanFromGalleryBtn = "اختيار صورة من الاستوديو",
    scannedResultTitle = "نتيجة القراءة",
    copyTextBtn = "نسخ",
    openLinkBtn = "فتح الرابط",
    saveContactBtn = "حفظ كجهة اتصال",
    noQrFoundInImage = "لم يتم العثور على باركود واضح في هذه الصورة",
    savedToGalleryMsg = "تم حفظ الصورة بجودة عالية في الاستوديو",
    copiedMsg = "تم النسخ إلى الحافظة",
    savedHistoryMsg = "تم الحفظ في السجل",
    deleteConfirmMsg = "تم الحذف"
)

val EnglishStrings = AppStrings(
    isArabic = false,
    appTitle = "Business Card Maker",
    langToggleLabel = "عربي",
    navCards = "Cards",
    navQrStudio = "QR Maker",
    navScanner = "Scanner",
    cardDefaultTitle = "Card",
    newCardBtn = "New",
    emptyCardBannerHint = "Tap \"Edit & Customize Card\" to add your photo, name, and contact details",
    editCardBtn = "Edit & Customize Card",
    presentShort = "Present",
    shareShort = "Share",
    saveShort = "Save",
    moreShort = "More",
    shareVcfBtn = "Share Contact File (.vcf)",
    duplicateCardBtn = "Duplicate Card",
    deleteCardBtn = "Delete Card",
    tabProfile = "Profile",
    tabContacts = "Contact",
    tabDesignQr = "Design & QR",
    pickPhotoBtn = "Choose Photo",
    rotatePhotoBtn = "Rotate 90°",
    removePhotoBtn = "Remove",
    lblTemplate = "Card Layout",
    lblTheme = "Card Colors",
    lblQrStyle = "QR Dot Style",
    lblQrTarget = "QR Scan Action",
    lblCenterBadge = "Show photo or initials inside QR",
    lblCardName = "Card Label (e.g. Work Card)",
    lblFullName = "Full Name",
    lblJobTitle = "Job Title",
    lblCompany = "Company / Organization",
    lblBio = "Short Bio / Tagline (Optional)",
    lblLocation = "City / Country",
    lblPhone = "Phone Number",
    lblWhatsapp = "WhatsApp Number (with country code)",
    lblEmail = "Email Address",
    lblLinkedin = "LinkedIn URL or Username",
    lblWebsite = "Website",
    saveChanges = "Save",
    sampleName = "Your Full Name",
    sampleJob = "Job Title / Role",
    sampleCompany = "Company Name",
    sampleLocation = "City",
    scanToConnect = "Scan to save contact",
    scanWhatsApp = "Scan to chat on WhatsApp",
    scanLinkedIn = "Scan for LinkedIn profile",
    scanWebsite = "Scan to visit website",
    presentModeHint = "Point another phone's camera at the QR code to save your contact instantly",
    closeBtn = "Close",
    studioTitle = "Custom QR Maker",
    studioSub = "Create clean QR codes for websites, WhatsApp, Wi-Fi, and contacts",
    lblQrCaption = "Label Below QR (Optional)",
    lblColorPalette = "Colors",
    fldUrl = "Website URL (https://...)",
    fldWaPhone = "WhatsApp Number (with country code)",
    fldWaMessage = "Pre-filled Message (Optional)",
    fldWifiSsid = "Wi-Fi Name (SSID)",
    fldWifiPassword = "Password",
    fldWifiHidden = "Hidden Network",
    fldWifiOpen = "Open Network (No Password)",
    fldLat = "Latitude",
    fldLng = "Longitude",
    fldEmailTo = "Email Address",
    fldEmailSubject = "Subject",
    fldFreeText = "Enter text...",
    saveToHistoryBtn = "Save",
    savedHistoryTitle = "Saved QR Codes",
    emptyQrPrompt = "Fill in the details above to preview your QR code",
    scannerTitle = "Quick QR Scanner",
    scannerSub = "Decode QR codes from gallery images or live camera",
    startCameraBtn = "Camera Scan",
    stopCameraBtn = "Stop Camera",
    scanFromGalleryBtn = "Scan from Gallery",
    scannedResultTitle = "Decoded Result",
    copyTextBtn = "Copy",
    openLinkBtn = "Open Link",
    saveContactBtn = "Add Contact",
    noQrFoundInImage = "No readable QR code found in this image",
    savedToGalleryMsg = "Saved high-res PNG to Gallery",
    copiedMsg = "Copied to clipboard",
    savedHistoryMsg = "Saved to history",
    deleteConfirmMsg = "Deleted"
)

val LocalAppStrings = staticCompositionLocalOf { ArabicStrings }
