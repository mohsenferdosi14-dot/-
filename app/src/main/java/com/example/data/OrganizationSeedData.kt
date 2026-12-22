package com.example.data

data class SeedDirectorate(
    val id: String,
    val code: String,
    val name: String,
    val directorName: String,
    val directorTitle: String,
    val staffNames: List<Pair<String, String>>, // Pair(fullName, roleTitle)
    val proposedSubUnits: List<String>,
)

object OrganizationSeedData {

    val rootDeputyId = "unit_deputy_root"
    val directOfficeId = "unit_direct_office"

    val directorates = listOf(
        SeedDirectorate(
            id = "dir_media",
            code = "01",
            name = "مدیریت رسانه و شبکه شتاب",
            directorName = "آقای برنجی",
            directorTitle = "مدیر رسانه و شبکه شتاب",
            staffNames = emptyList(),
            proposedSubUnits = listOf(
                "تولید و انتشار محتوای رسانه‌ای",
                "شبکه‌های اجتماعی و فضای مجازی",
                "پایش و رصد رسانه‌ای",
                "آموزش و سازماندهی شبکه رسانه‌ای",
            ),
        ),
        SeedDirectorate(
            id = "dir_public_culture",
            code = "02",
            name = "ارشد معاونت و مدیریت فرهنگ عمومی",
            directorName = "آقای عابدی",
            directorTitle = "ارشد معاونت و مدیر فرهنگ عمومی",
            staffNames = listOf("میثم ترکان" to "کارشناس فرهنگ عمومی"),
            proposedSubUnits = listOf(
                "مطالعات و پژوهش فرهنگی",
                "برنامه‌ریزی و ارتقای فرهنگ عمومی",
                "تعاملات و مشارکت‌های مردمی",
                "رویدادها و فعالیت‌های فرهنگی",
            ),
        ),
        SeedDirectorate(
            id = "dir_advertising",
            code = "03",
            name = "مدیریت تبلیغات و فضاسازی فرهنگی",
            directorName = "سید احسان میرزایی",
            directorTitle = "مدیر تبلیغات و فضاسازی فرهنگی",
            staffNames = listOf(
                "عباس حیدرزاده" to "کارشناس تبلیغات و فضاسازی",
                "وحید صالحی" to "کارشناس تبلیغات و فضاسازی",
            ),
            proposedSubUnits = listOf(
                "طراحی و تولید اقلام تبلیغاتی",
                "فضاسازی محیطی و شهری",
                "تبلیغات مناسبتی",
                "اجرا و نظارت بر تبلیغات فرهنگی",
            ),
        ),
        SeedDirectorate(
            id = "dir_enlightenment",
            code = "04",
            name = "مدیریت روشنگری و جهاد تبیین",
            directorName = "محمود میرزایی",
            directorTitle = "مدیر روشنگری و جهاد تبیین",
            staffNames = listOf(
                "علی قدیری کیا" to "کارشناس روشنگری و تبیین",
                "سید رضا موسوی" to "کارشناس روشنگری و تبیین",
            ),
            proposedSubUnits = listOf(
                "شبکه روشنگری و سازماندهی مبلغان",
                "آموزش و توانمندسازی تبیینی",
                "تولید محتوای تبیینی و پاسخ به شبهات",
                "برنامه‌ریزی و اجرای نشست‌های روشنگری",
            ),
        ),
        SeedDirectorate(
            id = "dir_art_center",
            code = "05",
            name = "مدیریت مرکز آفرینش‌های هنری",
            directorName = "آقای شاهین فر",
            directorTitle = "مدیر مرکز آفرینش‌های هنری",
            staffNames = listOf(
                "سید رسول مومنی" to "کارشناس مرکز آفرینش‌های هنری",
                "مهدی تقی زاده" to "مسئول استودیو صوت",
            ),
            proposedSubUnits = listOf(
                "هنرهای تجسمی و گرافیک",
                "تولیدات تصویری و چندرسانه‌ای",
                "ادبیات، شعر و داستان",
                "هنرهای نمایشی و رویدادهای هنری",
            ),
        ),
        SeedDirectorate(
            id = "dir_finance",
            code = "06",
            name = "مدیریت مالی، طرح و برنامه",
            directorName = "محسن کدخدایی",
            directorTitle = "مدیر مالی، طرح و برنامه",
            staffNames = emptyList(),
            proposedSubUnits = listOf(
                "بودجه و اعتبارات",
                "حسابداری و امور مالی",
                "برنامه‌ریزی و تدوین طرح‌ها",
                "ارزیابی عملکرد و نظارت بر برنامه‌ها",
            ),
        ),
        SeedDirectorate(
            id = "dir_secretariat",
            code = "07",
            name = "دبیرخانه مرکزی",
            directorName = "محسن فردوسی",
            directorTitle = "مسئول دبیرخانه مرکزی",
            staffNames = emptyList(),
            proposedSubUnits = listOf(
                "ثبت و صدور مکاتبات",
                "دریافت و ثبت نامه‌های وارده",
                "ارجاعات و پیگیری مکاتبات",
                "بایگانی و اسناد",
            ),
        ),
        SeedDirectorate(
            id = "dir_deputy_office",
            code = "08",
            name = "مسئول دفتر مسئول معاونت",
            directorName = "محسن فردوسی",
            directorTitle = "مسئول دفتر مسئول معاونت",
            staffNames = emptyList(),
            proposedSubUnits = listOf(
                "تنظیم برنامه‌ها و جلسات",
                "هماهنگی و پیگیری دستورات",
                "ارتباطات و ملاقات‌ها",
                "امور اداری و تشریفات دفتر",
            ),
        ),
        SeedDirectorate(
            id = "dir_kosar_store",
            code = "09",
            name = "مدیریت فروشگاه کوثر فرهنگی",
            directorName = "محسن فردوسی",
            directorTitle = "مدیر فروشگاه کوثر فرهنگی",
            staffNames = emptyList(),
            proposedSubUnits = listOf(
                "تأمین و خرید محصولات",
                "فروش و خدمات مشتریان",
                "انبار و مدیریت موجودی",
                "بازاریابی و توسعه فروش",
            ),
        ),
        SeedDirectorate(
            id = "dir_logistics",
            code = "10",
            name = "مدیریت آماد و پشتیبانی",
            directorName = "محمود میرزایی",
            directorTitle = "مدیر آماد و پشتیبانی",
            staffNames = emptyList(),
            proposedSubUnits = listOf(
                "تأمین و تدارکات",
                "انبار و اموال",
                "خدمات و پشتیبانی اجرایی",
                "حمل‌ونقل و پشتیبانی مأموریت‌ها",
            ),
        ),
        SeedDirectorate(
            id = "dir_sarbaz",
            code = "11",
            name = "مدیریت قرارگاه سرباز",
            directorName = "محمود میرزایی",
            directorTitle = "مدیر قرارگاه سرباز",
            staffNames = emptyList(),
            proposedSubUnits = listOf(
                "جذب و سازماندهی",
                "آموزش و توانمندسازی",
                "برنامه‌ریزی و اجرای فعالیت‌ها",
                "ارزیابی و پشتیبانی اعضا",
            ),
        ),
    )

    // Stable deduplicated IDs so multi-role leaders (محسن فردوسی، محمود میرزایی) appear ONCE as a profile
    fun employeeStableId(fullName: String): String = when (fullName.trim()) {
        "آقای برنجی" -> "emp_berenji"
        "آقای عابدی" -> "emp_abedi"
        "میثم ترکان" -> "emp_torkan"
        "سید احسان میرزایی" -> "emp_ehsan_mirzaei"
        "عباس حیدرزاده" -> "emp_heidarzadeh"
        "وحید صالحی" -> "emp_salehi"
        "محمود میرزایی" -> "emp_mahmoud_mirzaei"
        "علی قدیری کیا" -> "emp_ghadirikia"
        "سید رضا موسوی" -> "emp_mousavi"
        "آقای شاهین فر" -> "emp_shahinfar"
        "سید رسول مومنی" -> "emp_momeni"
        "مهدی تقی زاده" -> "emp_taghizadeh"
        "محسن کدخدایی" -> "emp_kadkhodaei"
        "محسن فردوسی" -> "emp_ferdosi"
        "علی افضلی" -> "emp_afzali"
        else -> "emp_${fullName.hashCode().toUInt()}"
    }

    fun employeeDefaultRole(fullName: String): AccessRole = when (fullName.trim()) {
        "محسن فردوسی" -> AccessRole.SUPER_ADMIN
        "آقای عابدی" -> AccessRole.DEPUTY_HEAD
        "آقای برنجی", "سید احسان میرزایی", "محمود میرزایی", "آقای شاهین فر", "محسن کدخدایی" -> AccessRole.DIRECTOR
        "مهدی تقی زاده" -> AccessRole.UNIT_HEAD
        else -> AccessRole.SPECIALIST
    }
}
