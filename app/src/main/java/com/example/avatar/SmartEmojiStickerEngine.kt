package com.example.avatar

/**
 * Fast, zero-dependency, offline quad-lingual (Persian, Finglish, Arabic, English)
 * semantic engine that recommends personalized Avatar-Emoji Twins and Animated Stickers
 * live as the user types.
 */
data class SmartSuggestionResult(
    val suggestedEmojis: List<String> = emptyList(),
    val suggestedStickers: List<AnimatedStickerId> = emptyList()
) {
    val isEmpty: Boolean get() = suggestedEmojis.isEmpty() && suggestedStickers.isEmpty()
}

private data class SemanticRule(
    val keywords: List<String>,
    val emojis: List<String>,
    val stickers: List<AnimatedStickerId>
)

object SmartEmojiStickerEngine {

    private val rules: List<SemanticRule> = listOf(
        // Greetings
        SemanticRule(
            keywords = listOf("سلام", "درود", "علیک", "هلو", "های", "چطوری", "خوبی", "سلامتی", "مرحبا", "اهلا", "salam", "dorood", "hello", "hey", "hi", "yo", "sup", "khobi", "chetori"),
            emojis = listOf("👋", "😊", "😄", "🫡"),
            stickers = listOf(AnimatedStickerId.WAVE, AnimatedStickerId.COOL)
        ),
        // Goodbye
        SemanticRule(
            keywords = listOf("خداحافظ", "بای", "فعلا", "خدانگهدار", "میرم", "مع السلامة", "bye", "goodbye", "cya", "later", "khodafez", "khodahafez", "felan"),
            emojis = listOf("👋", "🫡", "✌️", "😊"),
            stickers = listOf(AnimatedStickerId.BYE, AnimatedStickerId.WAVE)
        ),
        // Morning / Sun
        SemanticRule(
            keywords = listOf("صبح", "بیدار", "طلوع", "آفتاب", "صباح", "good morning", "morning", "sobh", "sun", "awake"),
            emojis = listOf("☀️", "☕", "😁", "🌟"),
            stickers = listOf(AnimatedStickerId.MORNING, AnimatedStickerId.COFFEE)
        ),
        // Night / Sleep
        SemanticRule(
            keywords = listOf("شب بخیر", "شببخیر", "خواب", "خستم", "خسته", "چرت", "بخواب", "تصبح", "نوم", "sleep", "tired", "goodnight", "night", "nap", "shab", "khab", "khaste", "zzz"),
            emojis = listOf("😴", "🥱", "🌙", "✨"),
            stickers = listOf(AnimatedStickerId.NIGHT, AnimatedStickerId.SLEEP)
        ),
        // Laugh / Funny
        SemanticRule(
            keywords = listOf("خنده", "بخند", "میخندم", "پاره", "جر", "باحال", "شوخی", "مسخره", "دلقک", "خخ", "هاها", "ضحک", "ههه", "haha", "hehe", "lol", "lmao", "rofl", "funny", "joke", "khande", "bahal", "clown", "😂", "🤣"),
            emojis = listOf("😂", "🤣", "😜", "🤪", "🤡"),
            stickers = listOf(AnimatedStickerId.LAUGH, AnimatedStickerId.ROFL, AnimatedStickerId.CLOWN)
        ),
        // Love / Affection
        SemanticRule(
            keywords = listOf("عشق", "عاشق", "دوست دارم", "دوستت", "فدات", "قربون", "عزیزم", "قلب", "بوس", "بغل", "حب", "حبیب", "love", "heart", "miss", "cute", "hug", "kiss", "eshgh", "ashegh", "fadat", "ghorboon", "boos", "baghal", "❤️", "😍", "😘"),
            emojis = listOf("😍", "🥰", "❤️", "💖", "😘", "🤗"),
            stickers = listOf(AnimatedStickerId.LOVE, AnimatedStickerId.HUG, AnimatedStickerId.KISS)
        ),
        // Thanks / Gratitude
        SemanticRule(
            keywords = listOf("ممنون", "مرسی", "سپاس", "متشکر", "دمت", "قربانت", "شکر", "شکریه", "شکرن", "thanks", "thank", "thx", "ty", "appreciate", "mersi", "mamnoon", "mamnun", "sepas", "damet"),
            emojis = listOf("🙏", "💖", "🥰", "👍", "✨"),
            stickers = listOf(AnimatedStickerId.THANKS, AnimatedStickerId.LOVE, AnimatedStickerId.CLAP)
        ),
        // Approval / Praise / Great
        SemanticRule(
            keywords = listOf("عالی", "خفن", "آفرین", "احسنت", "محشر", "فوق العاده", "بی نظیر", "ایول", "درود", "موافقم", "باشه", "حتما", "ممتاز", "رائع", "موافق", "awesome", "great", "amazing", "nice", "perfect", "bravo", "agree", "ok", "yes", "yep", "ali", "khafan", "afarin", "eyval", "bashe", "hatman"),
            emojis = listOf("👍", "👏", "💯", "🔥", "👌", "✅"),
            stickers = listOf(AnimatedStickerId.CLAP, AnimatedStickerId.GG, AnimatedStickerId.FIRE)
        ),
        // Fire / Hype / Boost
        SemanticRule(
            keywords = listOf("اتش", "آتش", "اتیش", "آتیش", "بترکون", "بزن بریم", "بریم", "سوپر", "انفجار", "موشک", "سریع", "حماسی", "نار", "حماس", "fire", "lit", "hype", "boost", "rocket", "launch", "epic", "boom", "atish", "berim", "go"),
            emojis = listOf("🔥", "🚀", "⚡", "💥", "🤩"),
            stickers = listOf(AnimatedStickerId.FIRE, AnimatedStickerId.BOOST, AnimatedStickerId.HYPE)
        ),
        // Party / Birthday / Congrats
        SemanticRule(
            keywords = listOf("تبریک", "مبارک", "تولد", "جشن", "مهمونی", "پارتی", "کیک", "هدیه", "کادو", "عید", "شادی", "رقص", "آهنگ", "موزیک", "مبروک", "حفلة", "party", "congrats", "birthday", "celebrate", "gift", "cake", "music", "dance", "tabrik", "mobarak", "tavalod", "jashn", "raghs"),
            emojis = listOf("🎉", "🥳", "🎊", "🎂", "🎁", "🎵"),
            stickers = listOf(AnimatedStickerId.HYPE, AnimatedStickerId.DANCE, AnimatedStickerId.CLAP)
        ),
        // Gaming / Duel / Win
        SemanticRule(
            keywords = listOf("بازی", "دوئل", "رقابت", "بردم", "باختم", "برنده", "جام", "قهرمان", "گیم", "تیم", "قوی", "عضله", "لعبة", "فوز", "game", "play", "duel", "win", "won", "champ", "trophy", "gg", "1v1", "bazi", "bordam", "ghahreman"),
            emojis = listOf("⚔️", "🏆", "🎮", "💪", "👑"),
            stickers = listOf(AnimatedStickerId.DUEL, AnimatedStickerId.GG, AnimatedStickerId.FIRE)
        ),
        // Shock / Mind-blown
        SemanticRule(
            keywords = listOf("واو", "یاخدا", "پشمام", "عجب", "جدی", "واقعا", "باورنکردنی", "شوک", "مغزم", "یا خدا", "صدمة", "معقول", "wow", "omg", "whoa", "what", "shock", "crazy", "insane", "mind", "ajab", "jedi", "vaghean", "pashmam"),
            emojis = listOf("🤯", "😱", "😮", "👀", "⚡"),
            stickers = listOf(AnimatedStickerId.SHOCK, AnimatedStickerId.MINDBLOWN)
        ),
        // Sad / Cry
        SemanticRule(
            keywords = listOf("گریه", "اشک", "ناراحت", "غم", "غمگین", "دلتنگ", "افسوس", "حیف", "شکست", "بغض", "حزین", "بکاء", "sad", "cry", "sorry", "unhappy", "broken", "grie", "narahat", "gham", "deltangi", "heif"),
            emojis = listOf("😢", "😭", "🥺", "💔"),
            stickers = listOf(AnimatedStickerId.SAD, AnimatedStickerId.HUG)
        ),
        // Angry / Mad
        SemanticRule(
            keywords = listOf("عصبانی", "اعصاب", "حرص", "خشم", "بدم میاد", "متنفر", "عصبی", "کلافه", "غاضب", "زعلان", "angry", "mad", "rage", "hate", "annoyed", "furious", "asabani", "asabi", "khashm"),
            emojis = listOf("😡", "🤬", "😤", "💢"),
            stickers = listOf(AnimatedStickerId.RAGE, AnimatedStickerId.DUEL)
        ),
        // Think / Question / Idea
        SemanticRule(
            keywords = listOf("فکر", "نمیدونم", "چرا", "چطور", "مطمئن", "شاید", "ایده", "سوال", "عجیب", "فكرة", "سؤال", "think", "hmm", "maybe", "why", "how", "idea", "question", "wonder", "fekr", "nemidoonam", "chera", "ideh"),
            emojis = listOf("🤔", "🧐", "❓", "💡", "🤓"),
            stickers = listOf(AnimatedStickerId.THINK)
        ),
        // Cold / Hot / Weather
        SemanticRule(
            keywords = listOf("سرد", "سرما", "یخ", "برف", "زمستان", "گرم", "گرما", "داغ", "تابستان", "برد", "حر", "cold", "freeze", "snow", "ice", "hot", "heat", "warm", "sard", "sarma", "yakh", "barf", "garm", "garma"),
            emojis = listOf("🥶", "🥵", "❄️", "☀️", "😅"),
            stickers = listOf(AnimatedStickerId.FREEZE, AnimatedStickerId.FIRE)
        ),
        // Coffee / Food / Pizza
        SemanticRule(
            keywords = listOf("قهوه", "چای", "کافه", "پیتزا", "غذا", "شام", "ناهار", "گرسنه", "گشنمه", "قهوة", "اکل", "coffee", "tea", "cafe", "pizza", "food", "hungry", "eat", "dinner", "lunch", "ghahve", "chai", "ghaza", "goshne"),
            emojis = listOf("☕", "🍕", "😋", "✨"),
            stickers = listOf(AnimatedStickerId.COFFEE, AnimatedStickerId.MORNING)
        ),
        // Wait / Time
        SemanticRule(
            keywords = listOf("صبر", "وایسا", "الان", "دقیقه", "زود", "کمی", "بمون", "انتظر", "لحظة", "wait", "sec", "hold", "soon", "brb", "moment", "sabr", "vaysa", "alan", "daghighe"),
            emojis = listOf("⏳", "👀", "🫡"),
            stickers = listOf(AnimatedStickerId.WAIT)
        ),
        // Money / Rich / Work
        SemanticRule(
            keywords = listOf("پول", "دلار", "تومان", "ثروت", "درآمد", "حقوق", "خرید", "سود", "بیتکوین", "الماس", "مال", "فلوس", "money", "rich", "cash", "pay", "buy", "profit", "diamond", "pool", "dolar", "sood"),
            emojis = listOf("🤑", "💎", "🚀", "💯"),
            stickers = listOf(AnimatedStickerId.COOL, AnimatedStickerId.BOOST)
        ),
        // Cool / Chill / Secret
        SemanticRule(
            keywords = listOf("کول", "باحال", "لاکشری", "راز", "سکوت", "هیس", "بی صدا", "سیکرت", "cool", "chill", "secret", "shh", "quiet", "stealth", "swag", "boss", "raaz", "sokoot"),
            emojis = listOf("😎", "🤫", "🤐", "😏", "👑"),
            stickers = listOf(AnimatedStickerId.COOL)
        ),
        // Dislike / Reject / No
        SemanticRule(
            keywords = listOf("نه", "خیر", "نخیر", "بد", "اشتباه", "مخالفم", "غلط", "لا", "no", "nope", "bad", "wrong", "nah", "disagree", "nakheir", "ghalat", "eshtebah"),
            emojis = listOf("👎", "❌", "😬"),
            stickers = listOf(AnimatedStickerId.THINK, AnimatedStickerId.WAIT)
        ),
        // Classic Cars & Rides (Peykan, Zamyad, Minibus, Benz, Pride, Moto, Vespa, Bike)
        SemanticRule(
            keywords = listOf("پیکان", "ماشین", "خودرو", "کلاسیک", "نوستالژی", "سواری", "عمو", "بیكان", "peykan", "car", "classic", "retro", "nostalgia", "drive", "🚗"),
            emojis = listOf("🚗", "🥸", "😎"),
            stickers = listOf(AnimatedStickerId.PEYKAN_CHILL, AnimatedStickerId.BENZ_VIP, AnimatedStickerId.PRIDE_DRIVE)
        ),
        SemanticRule(
            keywords = listOf("نیسان", "زامیاد", "وانت", "بار", "جاده", "جاده چالوس", "نیسان آبی", "nissan", "zamyad", "pickup", "truck", "road", "🚙"),
            emojis = listOf("🚙", "😎", "🌻"),
            stickers = listOf(AnimatedStickerId.ZAMYAD_BOSS, AnimatedStickerId.PEYKAN_CHILL)
        ),
        SemanticRule(
            keywords = listOf("مینی‌بوس", "مینی بوس", "اتوبوس", "سفر", "مسافرت", "سفری", "مینی باص", "minibus", "bus", "trip", "roadtrip", "travel", "🚐"),
            emojis = listOf("🚐", "📻", "🎉"),
            stickers = listOf(AnimatedStickerId.MINIBUS_TRIP, AnimatedStickerId.ZAMYAD_BOSS)
        ),
        SemanticRule(
            keywords = listOf("بنز", "لاکچری", "پراید", "آنتیک", "benz", "mercedes", "pride", "vintage", "luxury"),
            emojis = listOf("🚗", "👑", "😎"),
            stickers = listOf(AnimatedStickerId.BENZ_VIP, AnimatedStickerId.PRIDE_DRIVE, AnimatedStickerId.PEYKAN_CHILL)
        ),
        SemanticRule(
            keywords = listOf("موتور", "۱۲۵", "وسپا", "اسکوتر", "پیک", "دوچرخه", "رکاب", "دراجة", "moto", "motorcycle", "vespa", "scooter", "bike", "bicycle", "rider", "🏍️", "🛵", "🚲"),
            emojis = listOf("🏍️", "🛵", "🚲", "🔥"),
            stickers = listOf(AnimatedStickerId.MOTO_RIDER, AnimatedStickerId.VESPA_CHIC, AnimatedStickerId.BIKE_RIDE)
        ),
        // Tea, Samovar, Tar/Setar, Seeds, Ice Cream, Backgammon
        SemanticRule(
            keywords = listOf("چای", "استکان", "سماور", "چایی", "نبات", "استکان چای", "شاي", "سماور", "tea", "chai", "chay", "samovar", "estekan", "🍵", "🫖"),
            emojis = listOf("🍵", "🫖", "☕"),
            stickers = listOf(AnimatedStickerId.TEA_TIME, AnimatedStickerId.SAMOVAR_WARM, AnimatedStickerId.COFFEE)
        ),
        SemanticRule(
            keywords = listOf("تار", "سه تار", "سه‌تار", "سنتی", "ساز", "ضبط", "کاست", "موسیقی", "نوازنده", "راديو", "tar", "setar", "boombox", "cassette", "radio", "music", "folk", "🪕", "📻"),
            emojis = listOf("🪕", "📻", "🎵"),
            stickers = listOf(AnimatedStickerId.TAR_MUSIC, AnimatedStickerId.DANCE, AnimatedStickerId.MINIBUS_TRIP)
        ),
        SemanticRule(
            keywords = listOf("تخمه", "آفتابگردان", "تخمه آفتابگردان", "فیلم", "بستنی", "سنتی", "بستنی سنتی", "دورهمی", "بزر", "seeds", "sunflower", "ice cream", "tokhme", "bastani", "🍦", "🌻"),
            emojis = listOf("🌻", "🍦", "😂"),
            stickers = listOf(AnimatedStickerId.SEEDS_CHILL, AnimatedStickerId.ICE_CREAM)
        ),
        SemanticRule(
            keywords = listOf("تخته", "نرد", "تخته نرد", "تاس", "طاولة", "backgammon", "takhte", "nard", "dice", "🎲"),
            emojis = listOf("🎲", "🏆", "😏"),
            stickers = listOf(AnimatedStickerId.BACKGAMMON_GG, AnimatedStickerId.GG)
        ),
        SemanticRule(
            keywords = listOf("دسته گل", "گل", "بهار", "باغ", "دوربین", "عکس", "سلفی", "bouquet", "flower", "garden", "camera", "photo", "gol", "doorbin", "💐", "📷"),
            emojis = listOf("💐", "📷", "🌹"),
            stickers = listOf(AnimatedStickerId.VESPA_CHIC, AnimatedStickerId.BIKE_RIDE, AnimatedStickerId.LOVE)
        ),
        SemanticRule(
            keywords = listOf("احترام", "چشم", "دست به کمر", "پیروزی", "لگد", "سیبیل", "پهلوان", "خاله", "salute", "peace", "victory", "kick", "mustache", "sibil", "✌️", "🫡"),
            emojis = listOf("🫡", "✌️", "🥸", "🕺"),
            stickers = listOf(AnimatedStickerId.SALUTE_SIR, AnimatedStickerId.PEACE_V, AnimatedStickerId.KICK_PARTY, AnimatedStickerId.HIPS_SASS)
        )
    )

    /**
     * Normalizes Persian, Arabic, Finglish, and English text for resilient matching:
     * - Arabic letter forms -> Persian unified forms (ي->ی, ك->ک, ة->ه)
     * - Removes diacritics & ZWNJ noise
     * - Collapses elongated repeats (e.g. "تبرییییک" -> "تبریک", "hahahaha" -> "hha")
     */
    fun normalize(raw: String): String {
        val sb = StringBuilder(raw.length)
        var lastChar = '\u0000'
        var repeatCount = 0
        for (ch in raw.lowercase()) {
            val mapped = when (ch) {
                'ي', 'ى' -> 'ی'
                'ك' -> 'ک'
                'ة' -> 'ه'
                'أ', 'إ', 'آ' -> 'ا'
                'ؤ' -> 'و'
                'ئ' -> 'ی'
                '\u200C', '\u200D', '\uFE0F', '\u0640' -> ' '
                '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652' -> continue
                else -> ch
            }
            if (mapped.isLetterOrDigit() || mapped == ' ' || mapped == '\'') {
                if (mapped == lastChar && mapped != ' ') {
                    repeatCount++
                    if (repeatCount >= 2) continue
                } else {
                    lastChar = mapped
                    repeatCount = 0
                }
                sb.append(mapped)
            } else {
                sb.append(' ')
                lastChar = ' '
                repeatCount = 0
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Scores all semantic rules against the typed message in <1ms completely offline.
     * Also elevates personalized Avatar-Emoji Twins for any raw emoji already inside the draft.
     */
    fun suggest(rawText: String, maxEmojis: Int = 8, maxStickers: Int = 6): SmartSuggestionResult {
        if (rawText.isBlank()) return SmartSuggestionResult()

        val norm = normalize(rawText)
        val tokens = if (norm.isBlank()) emptyList() else norm.split(' ')
        val emojiScores = linkedMapOf<String, Int>()
        val stickerScores = linkedMapOf<AnimatedStickerId, Int>()

        // 1) Detect any raw emojis directly typed inside the draft and promote their avatar twins!
        AvatarEmojiTwinEngine.extractFirstEmoji(rawText)?.let { typedEmoji ->
            emojiScores[typedEmoji] = (emojiScores[typedEmoji] ?: 0) + 120
        }
        for (entry in AvatarEmojiTwinEngine.curatedEntries) {
            if (rawText.contains(entry.emoji)) {
                emojiScores[entry.emoji] = (emojiScores[entry.emoji] ?: 0) + 100
            }
        }

        // 2) Semantic phrase + prefix + stem scoring across Persian / Finglish / Arabic / English
        for (rule in rules) {
            var score = 0
            for (kw in rule.keywords) {
                val nkw = normalize(kw)
                if (nkw.isEmpty()) continue
                if (nkw.contains(' ')) {
                    if (norm.contains(nkw)) score += 30
                } else {
                    // Exact match or Persian morphological containment (e.g. "میخندم" contains "خند")
                    for (tok in tokens) {
                        when {
                            tok == nkw -> score += 24
                            tok.length >= 3 && nkw.length >= 3 && tok.startsWith(nkw) -> score += 16
                            tok.length >= 3 && nkw.length >= 3 && nkw.startsWith(tok) -> score += 11
                            tok.length >= 4 && nkw.length >= 3 && tok.contains(nkw) -> score += 10
                        }
                    }
                    // Also handle emoji keyword directly
                    if (rawText.contains(kw)) score += 28
                }
            }
            if (score > 0) {
                rule.emojis.forEachIndexed { idx, e ->
                    val bonus = (rule.emojis.size - idx).coerceAtLeast(1)
                    emojiScores[e] = (emojiScores[e] ?: 0) + score + bonus
                }
                rule.stickers.forEachIndexed { idx, s ->
                    val bonus = (rule.stickers.size - idx).coerceAtLeast(1)
                    stickerScores[s] = (stickerScores[s] ?: 0) + score + bonus
                }
            }
        }

        val topEmojis = emojiScores.entries
            .sortedByDescending { it.value }
            .take(maxEmojis)
            .map { it.key }
        val topStickers = stickerScores.entries
            .sortedByDescending { it.value }
            .take(maxStickers)
            .map { it.key }

        return SmartSuggestionResult(
            suggestedEmojis = topEmojis,
            suggestedStickers = topStickers
        )
    }

    /**
     * Filters curated avatar-emoji twins by category and optional text/emoji query.
     * If the query contains ANY arbitrary Unicode emoji not yet in the list, it is
     * synthesized live on the fly and prepended at index 0!
     */
    fun filterEmojis(query: String, category: EmojiTwinCategory): List<EmojiTwinEntry> {
        val base = if (category == EmojiTwinCategory.ALL) {
            AvatarEmojiTwinEngine.curatedEntries
        } else {
            AvatarEmojiTwinEngine.curatedEntries.filter { it.category == category }
        }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return base

        val suggested = suggest(trimmed, maxEmojis = 24, maxStickers = 0).suggestedEmojis
        val hits = linkedMapOf<String, EmojiTwinEntry>()

        // Allow typing/pasting ANY arbitrary Unicode emoji to generate its twin live!
        val directEmoji = AvatarEmojiTwinEngine.extractFirstEmoji(trimmed)
        if (directEmoji != null) {
            hits[directEmoji] = EmojiTwinEntry(
                emoji = directEmoji,
                category = EmojiTwinCategory.ALL,
                spec = AvatarEmojiTwinEngine.specFor(directEmoji)
            )
        }
        for (e in suggested) {
            hits.putIfAbsent(e, EmojiTwinEntry(e, EmojiTwinCategory.ALL, AvatarEmojiTwinEngine.specFor(e)))
        }
        for (entry in base) {
            if (entry.emoji.contains(trimmed)) {
                hits.putIfAbsent(entry.emoji, entry)
            }
        }
        return hits.values.toList()
    }
}
