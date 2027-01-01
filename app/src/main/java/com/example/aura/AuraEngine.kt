package com.example.aura

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.min
import kotlin.math.sqrt

enum class AuraBelt(
    val minXp: Int,
    val danPips: Int,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val isAnimated: Boolean,
    val labelEn: String,
    val labelFa: String,
    val labelAr: String,
    val subtitleEn: String,
    val subtitleFa: String,
    val subtitleAr: String
) {
    NONE(
        minXp = 0,
        danPips = 0,
        primaryHex = 0x00000000,
        secondaryHex = 0x00000000,
        accentHex = 0x00000000,
        isAnimated = false,
        labelEn = "Unranked",
        labelFa = "بدون کمربند",
        labelAr = "بدون حزام",
        subtitleEn = "No ring yet — start a mission",
        subtitleFa = "هنوز حلقه‌ای نداری — اولین مأموریت را انجام بده",
        subtitleAr = "لا حلقة بعد — ابدأ أول مهمة"
    ),
    WHITE(
        minXp = 10,
        danPips = 0,
        primaryHex = 0xFFF7F9FC,
        secondaryHex = 0xFFBAC8DA,
        accentHex = 0xFFFFFFFF,
        isAnimated = false,
        labelEn = "White Belt",
        labelFa = "کمربند سفید",
        labelAr = "الحزام الأبيض",
        subtitleEn = "First steps in the network",
        subtitleFa = "نخستین قدم در شبکه",
        subtitleAr = "أول خطوة في الشبكة"
    ),
    YELLOW(
        minXp = 400,
        danPips = 0,
        primaryHex = 0xFFFFE566,
        secondaryHex = 0xFFF29F05,
        accentHex = 0xFFFFF8CC,
        isAnimated = false,
        labelEn = "Yellow Belt",
        labelFa = "کمربند زرد",
        labelAr = "الحزام الأصفر",
        subtitleEn = "Spark of active presence",
        subtitleFa = "جرقه حضور فعال",
        subtitleAr = "شرارة الحضور النشط"
    ),
    GREEN(
        minXp = 1000,
        danPips = 0,
        primaryHex = 0xFF56E39F,
        secondaryHex = 0xFF129460,
        accentHex = 0xFFC5FCE3,
        isAnimated = false,
        labelEn = "Green Belt",
        labelFa = "کمربند سبز",
        labelAr = "الحزام الأخضر",
        subtitleEn = "Growing roots & trust",
        subtitleFa = "رشد و اعتمادسازی در جامعه",
        subtitleAr = "نمو وبناء الثقة"
    ),
    BLUE(
        minXp = 1900,
        danPips = 0,
        primaryHex = 0xFF58B9FF,
        secondaryHex = 0xFF1558CE,
        accentHex = 0xFFC4E5FF,
        isAnimated = false,
        labelEn = "Blue Belt",
        labelFa = "کمربند آبی",
        labelAr = "الحزام الأزرق",
        subtitleEn = "Trusted rising voice",
        subtitleFa = "صدای معتبر در حال رشد",
        subtitleAr = "صوت موثوق متنامٍ"
    ),
    RED(
        minXp = 3100,
        danPips = 0,
        primaryHex = 0xFFFF5E6C,
        secondaryHex = 0xFFA91532,
        accentHex = 0xFFFFC7CD,
        isAnimated = false,
        labelEn = "Red Belt",
        labelFa = "کمربند قرمز",
        labelAr = "الحزام الأحمر",
        subtitleEn = "High-energy veteran",
        subtitleFa = "کهنه‌کار پرانرژی شبکه",
        subtitleAr = "مخضرم نشط في الشبكة"
    ),
    BLACK_DAN_1(
        minXp = 4600,
        danPips = 1,
        primaryHex = 0xFF2D313D,
        secondaryHex = 0xFF0A0C10,
        accentHex = 0xFFFFD54F,
        isAnimated = false,
        labelEn = "Black Belt · 1st Dan",
        labelFa = "کمربند مشکی · دان ۱",
        labelAr = "الحزام الأسود · دان ١",
        subtitleEn = "Recognized pillar",
        subtitleFa = "ستون شناخته‌شده شبکه",
        subtitleAr = "ركيزة معترف بها"
    ),
    BLACK_DAN_3(
        minXp = 6500,
        danPips = 3,
        primaryHex = 0xFF252934,
        secondaryHex = 0xFF080A0D,
        accentHex = 0xFFFFC107,
        isAnimated = false,
        labelEn = "Black Belt · 3rd Dan",
        labelFa = "کمربند مشکی · دان ۳",
        labelAr = "الحزام الأسود · دان ٣",
        subtitleEn = "Master contributor",
        subtitleFa = "استاد مشارکت و اعتبار",
        subtitleAr = "أستاذ المساهمة والثقة"
    ),
    BLACK_DAN_5(
        minXp = 8800,
        danPips = 5,
        primaryHex = 0xFF1A1D26,
        secondaryHex = 0xFF050608,
        accentHex = 0xFFFFE082,
        isAnimated = true,
        labelEn = "Black Belt · 5th Dan",
        labelFa = "کمربند مشکی · دان ۵",
        labelAr = "الحزام الأسود · دان ٥",
        subtitleEn = "Elite network guardian",
        subtitleFa = "نگهبان نخبه شبکه",
        subtitleAr = "حارس نخبة الشبكة"
    ),
    GOLDEN_GRANDMASTER(
        minXp = 11500,
        danPips = 5,
        primaryHex = 0xFFFFE57F,
        secondaryHex = 0xFFD98200,
        accentHex = 0xFFFFF8E1,
        isAnimated = true,
        labelEn = "Golden Grandmaster",
        labelFa = "گرندمستر طلایی",
        labelAr = "غراند ماستر الذهبي",
        subtitleEn = "Pure liquid-gold aura",
        subtitleFa = "هاله درخشان طلای زنده",
        subtitleAr = "هالة الذهب السائل المضيئة"
    ),
    COSMIC_PRISM(
        minXp = 15000,
        danPips = 5,
        primaryHex = 0xFF8C6BFF,
        secondaryHex = 0xFF00E5FF,
        accentHex = 0xFFFF66C4,
        isAnimated = true,
        labelEn = "Cosmic Prism",
        labelFa = "منشور کیهانی",
        labelAr = "المنشور الكوني",
        subtitleEn = "Legendary iridescent halo",
        subtitleFa = "هاله افسانه‌ای رنگین‌کمانی",
        subtitleAr = "هالة أسطورية قزحية"
    );

    fun label(lang: String): String = when (lang) {
        "fa" -> labelFa
        "ar" -> labelAr
        else -> labelEn
    }

    fun shortLabel(lang: String): String = when (this) {
        NONE -> when (lang) { "fa" -> "شروع"; "ar" -> "بداية"; else -> "Start" }
        WHITE -> when (lang) { "fa" -> "سفید"; "ar" -> "أبيض"; else -> "White" }
        YELLOW -> when (lang) { "fa" -> "زرد"; "ar" -> "أصفر"; else -> "Yellow" }
        GREEN -> when (lang) { "fa" -> "سبز"; "ar" -> "أخضر"; else -> "Green" }
        BLUE -> when (lang) { "fa" -> "آبی"; "ar" -> "أزرق"; else -> "Blue" }
        RED -> when (lang) { "fa" -> "قرمز"; "ar" -> "أحمر"; else -> "Red" }
        BLACK_DAN_1 -> when (lang) { "fa" -> "دان ۱"; "ar" -> "دان ١"; else -> "Dan 1" }
        BLACK_DAN_3 -> when (lang) { "fa" -> "دان ۳"; "ar" -> "دان ٣"; else -> "Dan 3" }
        BLACK_DAN_5 -> when (lang) { "fa" -> "دان ۵"; "ar" -> "دان ٥"; else -> "Dan 5" }
        GOLDEN_GRANDMASTER -> when (lang) { "fa" -> "طلایی"; "ar" -> "ذهبي"; else -> "Gold" }
        COSMIC_PRISM -> when (lang) { "fa" -> "کیهانی"; "ar" -> "كوني"; else -> "Cosmic" }
    }

    fun subtitle(lang: String): String = when (lang) {
        "fa" -> subtitleFa
        "ar" -> subtitleAr
        else -> subtitleEn
    }

    fun nextBelt(): AuraBelt? {
        val all = entries
        return if (ordinal + 1 < all.size) all[ordinal + 1] else null
    }

    companion object {
        val MAX_RANK_NUMBER: Int get() = entries.size - 1

        fun forXp(xp: Int): AuraBelt {
            var current = NONE
            for (belt in entries) {
                if (xp >= belt.minXp) {
                    current = belt
                }
            }
            return current
        }
    }
}

enum class AuraQuestAction {
    EDIT_PROFILE,
    AVATAR_STUDIO,
    POST_STORY,
    OPEN_CHATS,
    OPEN_CONTACTS,
    BACKUP_NSEC,
    OPEN_MAP,
    CREATE_BOT
}

enum class AuraQuest(
    val id: String,
    val xpReward: Int,
    val action: AuraQuestAction,
    val titleEn: String,
    val titleFa: String,
    val titleAr: String,
    val guideEn: String,
    val guideFa: String,
    val guideAr: String,
    val ctaEn: String,
    val ctaFa: String,
    val ctaAr: String
) {
    COMPLETE_NAME_BIO(
        id = "complete_name_bio",
        xpReward = 20,
        action = AuraQuestAction.EDIT_PROFILE,
        titleEn = "Introduce Yourself",
        titleFa = "معرفی خودت",
        titleAr = "عرّف بنفسك",
        guideEn = "Add both a display name and short bio so peers trust who you are.",
        guideFa = "نام نمایشی و بیو کوتاهت را بنویس تا بقیه راحت‌تر بشناسنت و اعتمادت بالا برود.",
        guideAr = "أضف اسماً ونبذة قصيرة حتى يتعرف عليك الآخرون ويثقوا بك.",
        ctaEn = "Edit Profile",
        ctaFa = "ویرایش پروفایل",
        ctaAr = "تعديل الملف"
    ),
    CUSTOM_AVATAR(
        id = "custom_avatar",
        xpReward = 25,
        action = AuraQuestAction.AVATAR_STUDIO,
        titleEn = "Sculpt Your Avatar",
        titleFa = "ساخت آواتار اختصاصی",
        titleAr = "صمّم صورتك",
        guideEn = "Design a unique character inside Avatar Studio to stand out in chats.",
        guideFa = "در استودیوی آواتار یک شخصیت خاص بساز تا توی چت‌ها و لیست مخاطبین بدرخشی.",
        guideAr = "صمّم شخصية مميزة داخل استوديو الصور الرمزية لتبرز في المحادثات.",
        ctaEn = "Open Studio",
        ctaFa = "باز کردن استودیو",
        ctaAr = "افتح الاستوديو"
    ),
    CLAIM_HANDLE(
        id = "claim_handle",
        xpReward = 20,
        action = AuraQuestAction.EDIT_PROFILE,
        titleEn = "Claim a @username",
        titleFa = "ثبت نام کاربری @",
        titleAr = "احجز معرّف @",
        guideEn = "Set a memorable @username so friends can find and mention you instantly.",
        guideFa = "یک @یوزرنیم ساده انتخاب کن تا دوستانت بدون نیاز به کلید طولانی پیدایت کنند.",
        guideAr = "اختر @معرّفاً سهلاً ليجدك أصدقاؤك فوراً.",
        ctaEn = "Set Handle",
        ctaFa = "ثبت یوزرنیم",
        ctaAr = "تعيين المعرّف"
    ),
    FIRST_MESSAGE(
        id = "first_message",
        xpReward = 15,
        action = AuraQuestAction.OPEN_CHATS,
        titleEn = "Spark a Conversation",
        titleFa = "شروع اولین گفتگو",
        titleAr = "ابدأ أول محادثة",
        guideEn = "Send your first message in a DM or group to awaken your White Belt ring.",
        guideFa = "اولین پیامت را در یک چت یا گروه ارسال کن تا حلقه کمربند سفیدت روشن شود.",
        guideAr = "أرسل أول رسالة في محادثة أو مجموعة لإيقاظ حلقة الحزام الأبيض.",
        ctaEn = "Open Chats",
        ctaFa = "رفتن به چت‌ها",
        ctaAr = "افتح المحادثات"
    ),
    FIRST_STORY(
        id = "first_story",
        xpReward = 30,
        action = AuraQuestAction.POST_STORY,
        titleEn = "Share a Live Story",
        titleFa = "انتشار اولین استوری",
        titleAr = "انشر أول قصة",
        guideEn = "Post a 24-hour story update — stories earn visibility and community likes.",
        guideFa = "یک استوری ۲۴ ساعته بگذار؛ استوری‌ها سریع‌ترین راه گرفتن ویو و لایک هستند.",
        guideAr = "انشر قصة لمدة ٢٤ ساعة لكسب التفاعل والإعجابات.",
        ctaEn = "New Story",
        ctaFa = "ساخت استوری",
        ctaAr = "قصة جديدة"
    ),
    ADD_CONTACT(
        id = "add_contact",
        xpReward = 20,
        action = AuraQuestAction.OPEN_CONTACTS,
        titleEn = "Build Your Circle",
        titleFa = "افزودن مخاطب معتمد",
        titleAr = "كوّن دائرتك",
        guideEn = "Save at least one contact to unlock quick encrypted chats and mesh discovery.",
        guideFa = "حداقل یک مخاطب اضافه کن تا دایره اعتماد و ارتباطات سریع‌ترت شکل بگیرد.",
        guideAr = "أضف جهة اتصال واحدة على الأقل لبناء دائرة ثقتك.",
        ctaEn = "Contacts",
        ctaFa = "مخاطبین",
        ctaAr = "جهات الاتصال"
    ),
    JOIN_OR_CREATE_GROUP(
        id = "join_or_create_group",
        xpReward = 30,
        action = AuraQuestAction.OPEN_CHATS,
        titleEn = "Enter a Community",
        titleFa = "ورود یا ساخت گروه",
        titleAr = "انضم لمجتمع",
        guideEn = "Join a public group/channel or launch your own space to multiply XP.",
        guideFa = "عضو یک گروه یا کانال شو یا فضای خودت را بساز تا اعتبار شبکه‌ات جهش کند.",
        guideAr = "انضم إلى مجموعة أو قناة أو أنشئ مساحتك الخاصة.",
        ctaEn = "Explore",
        ctaFa = "مشاهده چت‌ها",
        ctaAr = "استكشاف"
    ),
    BACKUP_NSEC(
        id = "backup_nsec",
        xpReward = 40,
        action = AuraQuestAction.BACKUP_NSEC,
        titleEn = "Protect Your Keys",
        titleFa = "پشتیبان‌گیری از کلید",
        titleAr = "احمِ مفاتيحك",
        guideEn = "Back up your secret key (nsec) safely — you own your identity, no servers can.",
        guideFa = "از کلید خصوصی (nsec) بکاپ امن بگیر؛ هویتت فقط دست خودت است و هیچ سروری مالکش نیست.",
        guideAr = "احتفظ بنسخة احتياطية من مفتاحك السري nsec — هويتك ملكك وحدك.",
        ctaEn = "Backup Now",
        ctaFa = "بکاپ کلید",
        ctaAr = "نسخ احتياطي"
    ),
    PIN_WORLD_MAP(
        id = "pin_world_map",
        xpReward = 30,
        action = AuraQuestAction.OPEN_MAP,
        titleEn = "Drop a Map Pin",
        titleFa = "ثبت مکان روی نقشه",
        titleAr = "ضع دبوساً على الخريطة",
        guideEn = "Share a city or approximate pin on the World Map so nearby peers discover you.",
        guideFa = "یک موقعیت تقریبی یا شهر روی نقشه جهانی ثبت کن تا کاربران نزدیک‌تر پیدایت کنند.",
        guideAr = "شارك موقعاً تقريبياً على الخريطة العالمية ليجدك القريبون.",
        ctaEn = "Open Map",
        ctaFa = "باز کردن نقشه",
        ctaAr = "افتح الخريطة"
    ),
    CREATE_BOT(
        id = "create_bot",
        xpReward = 110,
        action = AuraQuestAction.CREATE_BOT,
        titleEn = "Launch a Bot or Game",
        titleFa = "ساخت ربات یا مینی‌اپ",
        titleAr = "أنشئ بوت أو لعبة",
        guideEn = "Craft your own interactive bot or mini-game inside the Bot Studio.",
        guideFa = "یک ربات تعاملی یا مینی‌اپ جذاب در استودیوی ربات بساز و امتیاز ویژه بگیر.",
        guideAr = "اصنع بوتاً تفاعلياً أو لعبة مصغرة داخل استوديو البوتات.",
        ctaEn = "Bot Studio",
        ctaFa = "استودیو ربات",
        ctaAr = "استوديو البوتات"
    ),
    KEEP_STREAK_3(
        id = "keep_streak_3",
        xpReward = 90,
        action = AuraQuestAction.OPEN_CHATS,
        titleEn = "3-Day Activity Streak",
        titleFa = "استریک ۳ روزه حضور",
        titleAr = "سلسلة نشاط ٣ أيام",
        guideEn = "Return to Mariagram 3 days in a row to prove steady real-world presence.",
        guideFa = "۳ روز پیاپی به ماریگرام سر بزن تا ثبات حضورت باعث رشد سریع‌تر حلقه شود.",
        guideAr = "ارجع للتطبيق ٣ أيام متتالية لإثبات حضورك المستمر.",
        ctaEn = "Stay Active",
        ctaFa = "ادامه فعالیت",
        ctaAr = "استمر في النشاط"
    ),
    CONVERSATION_PRO(
        id = "conversation_pro",
        xpReward = 50,
        action = AuraQuestAction.OPEN_CHATS,
        titleEn = "Active Conversationalist",
        titleFa = "هم‌صحبت فعال",
        titleAr = "محاور نشط",
        guideEn = "Exchange 15 real messages in DMs or groups to prove steady participation.",
        guideFa = "۱۵ پیام واقعی در چت یا گروه بفرست تا حضورت در گفتگوها جدی‌تر ثبت شود.",
        guideAr = "أرسل ١٥ رسالة حقيقية لإثبات تفاعلك المستمر.",
        ctaEn = "Open Chats",
        ctaFa = "رفتن به چت‌ها",
        ctaAr = "افتح المحادثات"
    ),
    KEEP_STREAK_7(
        id = "keep_streak_7",
        xpReward = 220,
        action = AuraQuestAction.OPEN_CHATS,
        titleEn = "7-Day Iron Discipline",
        titleFa = "استریک ۷ روزه فولادین",
        titleAr = "انضباط ٧ أيام متتالية",
        guideEn = "Keep your daily streak alive for a full week for a massive XP surge.",
        guideFa = "یک هفته کامل هر روز سر بزن تا جهش بزرگ امتیاز و اعتماد بگیری.",
        guideAr = "حافظ على سلسلتك لأسبوع كامل لتحصل على دفعة XP كبيرة.",
        ctaEn = "Keep Going",
        ctaFa = "ادامه استریک",
        ctaAr = "واصل السلسلة"
    ),
    SOCIAL_STAR(
        id = "social_star",
        xpReward = 140,
        action = AuraQuestAction.POST_STORY,
        titleEn = "Earn 5 Community Likes",
        titleFa = "دریافت ۵ لایک از کاربران",
        titleAr = "اكسب ٥ إعجابات",
        guideEn = "Collect 5 likes across your profile, stories, groups, or bots — real trust!",
        guideFa = "۵ لایک روی پروفایل، استوری، گروه یا رباتت بگیر تا اعتبار واقعیت ثبت شود.",
        guideAr = "اجمع ٥ إعجابات على ملفك أو قصصك أو مجموعاتك أو بوتاتك.",
        ctaEn = "Share Story",
        ctaFa = "انتشار استوری",
        ctaAr = "شارك قصة"
    );

    fun title(lang: String): String = when (lang) {
        "fa" -> titleFa
        "ar" -> titleAr
        else -> titleEn
    }

    fun guide(lang: String): String = when (lang) {
        "fa" -> guideFa
        "ar" -> guideAr
        else -> guideEn
    }

    fun cta(lang: String): String = when (lang) {
        "fa" -> ctaFa
        "ar" -> ctaAr
        else -> ctaEn
    }

    fun isCompleted(input: AuraInput): Boolean = when (this) {
        COMPLETE_NAME_BIO -> input.hasName && input.hasBio
        CUSTOM_AVATAR -> input.hasCustomAvatar
        CLAIM_HANDLE -> input.hasUsername
        FIRST_MESSAGE -> input.messagesSent >= 1
        FIRST_STORY -> input.storiesPosted >= 1
        ADD_CONTACT -> input.contactsCount >= 1
        JOIN_OR_CREATE_GROUP -> input.groupsJoined >= 1 || input.groupsOwned >= 1
        BACKUP_NSEC -> input.nsecBackedUp
        PIN_WORLD_MAP -> input.hasMapPin
        CREATE_BOT -> input.botsCreated >= 1
        KEEP_STREAK_3 -> input.streakDays >= 3
        CONVERSATION_PRO -> input.messagesSent >= 15
        KEEP_STREAK_7 -> input.streakDays >= 7
        SOCIAL_STAR -> input.totalLikes >= 5
    }
}

data class AuraInput(
    val hasName: Boolean = false,
    val hasBio: Boolean = false,
    val hasUsername: Boolean = false,
    val hasCustomAvatar: Boolean = false,
    val hasNip05OrRelays: Boolean = false,
    val hasMapPin: Boolean = false,
    val messagesSent: Int = 0,
    val profileLikesReceived: Int = 0,
    val storyLikesReceived: Int = 0,
    val groupLikesReceived: Int = 0,
    val botLikesReceived: Int = 0,
    val storiesPosted: Int = 0,
    val groupsJoined: Int = 0,
    val groupsOwned: Int = 0,
    val contactsCount: Int = 0,
    val botsCreated: Int = 0,
    val accountAgeDays: Int = 0,
    val streakDays: Int = 0,
    val nsecBackedUp: Boolean = false
) {
    val totalLikes: Int
        get() = profileLikesReceived.coerceAtLeast(0) +
            storyLikesReceived.coerceAtLeast(0) +
            groupLikesReceived.coerceAtLeast(0) +
            botLikesReceived.coerceAtLeast(0)
}

data class AuraBreakdown(
    val identityXp: Int,
    val likesXp: Int,
    val messagesXp: Int,
    val storiesXp: Int,
    val communityXp: Int,
    val longevityXp: Int,
    val streakXp: Int,
    val securityXp: Int,
    val questsXp: Int
)

data class AuraSnapshot(
    val pubkey: String,
    val displayName: String,
    val avatarJson: String?,
    val imageUrl: String?,
    val totalXp: Int,
    val belt: AuraBelt,
    val progressToNext: Float,
    val nextBeltXp: Int?,
    val breakdown: AuraBreakdown,
    val streakDays: Int,
    val accountAgeDays: Int,
    val totalLikes: Int,
    val messagesSent: Int,
    val storiesPosted: Int,
    val completedQuestIds: Set<String>
) {
    val remainingXpToNext: Int
        get() = nextBeltXp?.let { (it - totalXp).coerceAtLeast(0) } ?: 0

    val masteryPercent: Int
        get() = ((totalXp.toFloat() / AuraEngine.TOTAL_MAX_XP.coerceAtLeast(1).toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 100)
}

object AuraEngine {
    const val MAX_IDENTITY_XP = 140
    const val MAX_LIKES_XP = 5000
    const val MAX_MESSAGES_XP = 2400
    const val MAX_STORIES_XP = 2400
    const val MAX_COMMUNITY_XP = 2200
    const val MAX_LONGEVITY_XP = 3600
    const val MAX_STREAK_XP = 2400
    const val MAX_SECURITY_XP = 50
    val MAX_QUESTS_XP: Int get() = AuraQuest.entries.sumOf { it.xpReward }
    val TOTAL_MAX_XP: Int
        get() = MAX_IDENTITY_XP +
            MAX_LIKES_XP +
            MAX_MESSAGES_XP +
            MAX_STORIES_XP +
            MAX_COMMUNITY_XP +
            MAX_LONGEVITY_XP +
            MAX_STREAK_XP +
            MAX_SECURITY_XP +
            MAX_QUESTS_XP

    fun nextRecommendedQuest(completedIds: Set<String>): AuraQuest? {
        val priorityOrder = listOf(
            AuraQuest.COMPLETE_NAME_BIO,
            AuraQuest.CUSTOM_AVATAR,
            AuraQuest.FIRST_MESSAGE,
            AuraQuest.FIRST_STORY,
            AuraQuest.BACKUP_NSEC,
            AuraQuest.CLAIM_HANDLE,
            AuraQuest.ADD_CONTACT,
            AuraQuest.JOIN_OR_CREATE_GROUP,
            AuraQuest.PIN_WORLD_MAP,
            AuraQuest.CONVERSATION_PRO,
            AuraQuest.KEEP_STREAK_3,
            AuraQuest.SOCIAL_STAR,
            AuraQuest.CREATE_BOT,
            AuraQuest.KEEP_STREAK_7
        )
        return priorityOrder.firstOrNull { it.id !in completedIds }
    }

    fun compute(
        pubkey: String,
        input: AuraInput,
        displayName: String = "",
        avatarJson: String? = null,
        imageUrl: String? = null,
        includeSelfQuests: Boolean = true
    ): AuraSnapshot {
        val identityXp = (
            (if (input.hasName) 15 else 0) +
                (if (input.hasBio) 15 else 0) +
                (if (input.hasUsername) 25 else 0) +
                (if (input.hasCustomAvatar) 30 else 0) +
                (if (input.hasNip05OrRelays) 20 else 0) +
                (if (input.hasMapPin) 35 else 0)
            ).coerceAtMost(MAX_IDENTITY_XP)

        val likesXp = (
            input.profileLikesReceived.coerceAtLeast(0) * 25 +
                input.storyLikesReceived.coerceAtLeast(0) * 18 +
                input.botLikesReceived.coerceAtLeast(0) * 22 +
                input.groupLikesReceived.coerceAtLeast(0) * 16
            ).coerceAtMost(MAX_LIKES_XP)

        // Diminishing square-root curve resists message spamming.
        val messagesXp = min(
            MAX_MESSAGES_XP,
            (sqrt(input.messagesSent.coerceAtLeast(0).toDouble()) * 35.0).toInt()
        )
        val storiesXp = min(
            MAX_STORIES_XP,
            (sqrt(input.storiesPosted.coerceAtLeast(0).toDouble()) * 60.0).toInt()
        )

        val communityXp = (
            input.groupsJoined.coerceAtLeast(0) * 25 +
                input.groupsOwned.coerceAtLeast(0) * 120 +
                input.contactsCount.coerceAtLeast(0) * 15 +
                input.botsCreated.coerceAtLeast(0) * 120
            ).coerceAtMost(MAX_COMMUNITY_XP)

        val longevityXp = (input.accountAgeDays.coerceAtLeast(0) * 12).coerceAtMost(MAX_LONGEVITY_XP)
        val streakXp = (input.streakDays.coerceAtLeast(0) * 25).coerceAtMost(MAX_STREAK_XP)
        val securityXp = if (input.nsecBackedUp) MAX_SECURITY_XP else 0

        val completedIds = if (includeSelfQuests) {
            AuraQuest.entries.filter { it.isCompleted(input) }.map { it.id }.toSet()
        } else {
            AuraQuest.entries
                .filter {
                    it != AuraQuest.BACKUP_NSEC &&
                        it != AuraQuest.KEEP_STREAK_3 &&
                        it != AuraQuest.KEEP_STREAK_7 &&
                        it.isCompleted(input)
                }
                .map { it.id }
                .toSet()
        }
        val questsXp = AuraQuest.entries
            .filter { it.id in completedIds }
            .sumOf { it.xpReward }

        val breakdown = AuraBreakdown(
            identityXp = identityXp,
            likesXp = likesXp,
            messagesXp = messagesXp,
            storiesXp = storiesXp,
            communityXp = communityXp,
            longevityXp = longevityXp,
            streakXp = streakXp,
            securityXp = securityXp,
            questsXp = questsXp
        )

        val totalXp = (
            identityXp +
                likesXp +
                messagesXp +
                storiesXp +
                communityXp +
                longevityXp +
                streakXp +
                securityXp +
                questsXp
            ).coerceAtLeast(0)

        val belt = AuraBelt.forXp(totalXp)
        val next = belt.nextBelt()
        val progress = if (next == null) {
            1f
        } else {
            val span = (next.minXp - belt.minXp).coerceAtLeast(1)
            ((totalXp - belt.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        return AuraSnapshot(
            pubkey = pubkey,
            displayName = displayName,
            avatarJson = avatarJson,
            imageUrl = imageUrl,
            totalXp = totalXp,
            belt = belt,
            progressToNext = progress,
            nextBeltXp = next?.minXp,
            breakdown = breakdown,
            streakDays = input.streakDays.coerceAtLeast(0),
            accountAgeDays = input.accountAgeDays.coerceAtLeast(0),
            totalLikes = input.totalLikes,
            messagesSent = input.messagesSent.coerceAtLeast(0),
            storiesPosted = input.storiesPosted.coerceAtLeast(0),
            completedQuestIds = completedIds
        )
    }
}

object AuraStore {
    private const val PREFS_NAME = "mariagram_aura_store"
    private const val KEY_FIRST_SEEN = "first_seen_sec_"
    private const val KEY_LAST_DAY = "last_active_day_"
    private const val KEY_STREAK = "streak_days_"
    private const val KEY_LAST_BELT = "last_belt_ord_"
    private const val KEY_NSEC_BACKED = "nsec_backed_up_"
    private const val KEY_CUSTOM_AVATAR = "custom_avatar_done_"
    private const val SECONDS_PER_DAY = 86_400L

    private val _snapshots = MutableStateFlow<Map<String, AuraSnapshot>>(emptyMap())
    val snapshots: StateFlow<Map<String, AuraSnapshot>> = _snapshots.asStateFlow()

    private val _selfSnapshot = MutableStateFlow<AuraSnapshot?>(null)
    val selfSnapshot: StateFlow<AuraSnapshot?> = _selfSnapshot.asStateFlow()

    private val _pendingRankUp = MutableStateFlow<AuraBelt?>(null)
    val pendingRankUp: StateFlow<AuraBelt?> = _pendingRankUp.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
        }
    }

    private fun prefs(context: Context? = appContext) =
        context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recordAppActive(pubkey: String, nowSec: Long, context: Context? = appContext) {
        val p = prefs(context) ?: return
        if (pubkey.isBlank()) return
        val editor = p.edit()
        val firstKey = KEY_FIRST_SEEN + pubkey
        if (!p.contains(firstKey) || p.getLong(firstKey, 0L) <= 0L) {
            editor.putLong(firstKey, nowSec)
        }
        val today = (nowSec / SECONDS_PER_DAY).coerceAtLeast(1L)
        val lastDayKey = KEY_LAST_DAY + pubkey
        val streakKey = KEY_STREAK + pubkey
        val lastDay = p.getLong(lastDayKey, 0L)
        val curStreak = p.getInt(streakKey, 0)
        when {
            // Same day: keep existing streak (0 on signup Day 1)
            lastDay == today -> Unit
            // Returned the next consecutive day: Day 2 => streak 2, Day 3 => streak 3, etc.
            lastDay == today - 1L -> editor.putInt(streakKey, if (curStreak < 2) 2 else curStreak + 1)
            // First ever signup day or streak broken: start at 0 until user actually returns
            else -> editor.putInt(streakKey, 0)
        }
        editor.putLong(lastDayKey, today)
        editor.apply()
    }

    fun getFirstSeenSec(pubkey: String, fallbackSec: Long): Long {
        val p = prefs() ?: return fallbackSec
        val saved = p.getLong(KEY_FIRST_SEEN + pubkey, 0L)
        return when {
            saved > 0L && fallbackSec > 0L -> minOf(saved, fallbackSec)
            saved > 0L -> saved
            else -> fallbackSec
        }
    }

    fun getStreakDays(pubkey: String): Int {
        val raw = prefs()?.getInt(KEY_STREAK + pubkey, 0) ?: 0
        return if (raw < 2) 0 else raw
    }

    fun clearSession() {
        _snapshots.value = emptyMap()
        _selfSnapshot.value = null
        _pendingRankUp.value = null
    }

    fun markNsecBackedUp(pubkey: String) {
        if (pubkey.isBlank()) return
        prefs()?.edit()?.putBoolean(KEY_NSEC_BACKED + pubkey, true)?.apply()
    }

    fun isNsecBackedUp(pubkey: String): Boolean {
        return prefs()?.getBoolean(KEY_NSEC_BACKED + pubkey, false) ?: false
    }

    fun markAvatarCustomized(pubkey: String) {
        if (pubkey.isBlank()) return
        prefs()?.edit()?.putBoolean(KEY_CUSTOM_AVATAR + pubkey, true)?.apply()
    }

    fun isAvatarCustomized(pubkey: String): Boolean {
        return prefs()?.getBoolean(KEY_CUSTOM_AVATAR + pubkey, false) ?: false
    }

    fun updateAll(selfPubkey: String, map: Map<String, AuraSnapshot>) {
        _snapshots.value = map
        val self = map[selfPubkey]
        _selfSnapshot.value = self
        if (self != null) {
            val p = prefs()
            if (p != null) {
                val beltKey = KEY_LAST_BELT + selfPubkey
                val hasPrevious = p.contains(beltKey)
                val previousOrd = p.getInt(beltKey, AuraBelt.NONE.ordinal)
                if (!hasPrevious || self.belt.ordinal < previousOrd) {
                    p.edit().putInt(beltKey, self.belt.ordinal).apply()
                } else if (self.belt.ordinal > previousOrd && self.belt != AuraBelt.NONE) {
                    p.edit().putInt(beltKey, self.belt.ordinal).apply()
                    _pendingRankUp.value = self.belt
                }
            }
        }
    }

    fun consumeRankUp() {
        _pendingRankUp.value = null
    }

    fun beltFor(pubkey: String): AuraBelt = _snapshots.value[pubkey]?.belt ?: AuraBelt.NONE

    fun snapshotFor(pubkey: String): AuraSnapshot? = _snapshots.value[pubkey]
}
