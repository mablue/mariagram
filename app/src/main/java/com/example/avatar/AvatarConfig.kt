package com.example.avatar

import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import kotlin.math.absoluteValue
import kotlin.random.Random

enum class AvatarSex(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    ALIEN("Alien"),
    ROBOT("Robot")
}

enum class HairStyle(val label: String) {
    SPIKY("Spiky"),
    AFRO("Big Afro"),
    LONG("Long Flow"),
    MOHAWK("Mohawk"),
    PIGTAILS("Pigtails"),
    POMPADOUR("Pompadour"),
    MULLET("Mullet"),
    BOB("Classic Bob"),
    BALD("Shiny Bald")
}

enum class EyeStyle(val label: String) {
    NORMAL("Chill"),
    GOOGLY("Googly"),
    WINK("Wink"),
    HEART("Heart Eyes"),
    MONEY("Cash $$"),
    LASER("Laser Glow"),
    SLEEPY("Sleepy"),
    CYCLOPS("Cyclops")
}

enum class EyebrowStyle(val label: String) {
    NORMAL("Normal"),
    UNIBROW("Unibrow"),
    ANGRY("Angry V"),
    SHOCKED("Raised"),
    FANCY("Arch")
}

enum class NoseStyle(val label: String) {
    BUTTON("Button"),
    CLOWN("Clown Ball"),
    PINOCCHIO("Long Pointy"),
    PIGGY("Piggy Snout"),
    CLASSIC("Classic")
}

enum class MouthStyle(val label: String) {
    GRIN("Big Grin"),
    TONGUE("Tongue Out"),
    BUCK_TEETH("Buck Teeth"),
    SHOCKED("Shocked O"),
    SMIRK("Smirk"),
    GRILLZ("Gold Grillz")
}

enum class FacialHairStyle(val label: String) {
    NONE("Clean"),
    HANDLEBAR("Handlebar"),
    WIZARD_BEARD("Wizard Beard"),
    GOATEE("Goatee"),
    STUBBLE("Stubble")
}

enum class TopStyle(val label: String) {
    TSHIRT("T-Shirt"),
    HOODIE("Hoodie"),
    TUXEDO("Tuxedo"),
    HAWAIIAN("Hawaiian"),
    SUPERHERO("Hero Cape"),
    ASTRONAUT("Space Suit"),
    WIZARD_ROBE("Wizard Robe"),
    TRACKSUIT("Tracksuit"),
    CROP_TOP("Crop Top")
}

enum class BottomStyle(val label: String) {
    JEANS("Jeans"),
    SHORTS("Shorts"),
    SKIRT("Skirt"),
    CARGO("Cargo Pants"),
    SWEATS("Sweatpants"),
    SPACE_LEGS("Space Suit")
}

enum class ShoeStyle(val label: String) {
    SNEAKERS("Sneakers"),
    BOOTS("Boots"),
    CLOWN("Clown Shoes"),
    ROLLER_SKATES("Roller Skates"),
    FLIP_FLOPS("Flip-Flops")
}

enum class EyewearStyle(val label: String) {
    NONE("None"),
    THUG_SHADES("Pixel Shades"),
    ROUND_GLASSES("Nerd Glasses"),
    HEART_SHADES("Heart Shades"),
    MONOCLE("Fancy Monocle"),
    VR_HEADSET("VR Visor"),
    GLASSES_3D("3D Red/Blue")
}

enum class HatStyle(val label: String) {
    NONE("None"),
    PROPELLER("Propeller Cap"),
    CROWN("Royal Crown"),
    COWBOY("Cowboy Hat"),
    CAT_EARS("Cat Ears"),
    VIKING("Viking Horns"),
    CHEF("Chef Hat"),
    CAP("Backwards Cap"),
    TINFOIL("Tin Foil Hat")
}

enum class HandPropStyle(val label: String) {
    NONE("Empty"),
    COFFEE("Coffee Mug"),
    PIZZA("Pizza Slice"),
    CHICKEN("Rubber Chicken"),
    GUITAR("Electric Guitar"),
    WAND("Magic Wand"),
    DUMBBELL("Dumbbell"),
    PHONE("Selfie Phone")
}

enum class AvatarPose(val label: String) {
    CHILL("Chill"),
    WAVE("Wave Hi"),
    FLEX("Muscle Flex"),
    PARTY("Party Jump"),
    COOL("Arms Cross")
}

object AvatarPalettes {
    val skinTones = listOf(
        Color(0xFFFFDFC4), // Fair
        Color(0xFFF3C6A5), // Warm peach
        Color(0xFFE0AC69), // Golden tan
        Color(0xFFC68642), // Olive / caramel
        Color(0xFF8D5524), // Chestnut
        Color(0xFF5C381A), // Deep brown
        Color(0xFF7BE495), // Alien mint
        Color(0xFFFF9EE5), // Bubblegum
        Color(0xFFB8C6D9)  // Chrome robot
    )

    val hairColors = listOf(
        Color(0xFF1F242D), // Jet black
        Color(0xFF5A3825), // Chestnut
        Color(0xFFF4C44E), // Blonde
        Color(0xFFD9532F), // Ginger
        Color(0xFF29B6F6), // Electric blue
        Color(0xFFFF4081), // Neon pink
        Color(0xFF2ECC71), // Slime green
        Color(0xFFECEFF1)  // Platinum white
    )

    val outfitColors = listOf(
        Color(0xFF3390EC), // Telegram Blue
        Color(0xFFE53935), // Crimson
        Color(0xFF43A047), // Emerald
        Color(0xFF8E24AA), // Royal Purple
        Color(0xFFFB8C00), // Tangerine
        Color(0xFF00ACC1), // Cyan
        Color(0xFFF06292), // Hot Pink
        Color(0xFF263238)  // Stealth Charcoal
    )
}

data class AvatarConfig(
    val sex: AvatarSex = AvatarSex.MALE,
    val heightScale: Float = 1.0f, // 0.78f (Short) .. 1.25f (Giant)
    val weightScale: Float = 1.0f, // 0.76f (Slim) .. 1.35f (Chubby)
    val skinIndex: Int = 1,
    val hairStyle: HairStyle = HairStyle.SPIKY,
    val hairColorIndex: Int = 0,
    val eyeStyle: EyeStyle = EyeStyle.NORMAL,
    val eyebrowStyle: EyebrowStyle = EyebrowStyle.NORMAL,
    val noseStyle: NoseStyle = NoseStyle.BUTTON,
    val mouthStyle: MouthStyle = MouthStyle.GRIN,
    val facialHair: FacialHairStyle = FacialHairStyle.NONE,
    val topStyle: TopStyle = TopStyle.HOODIE,
    val bottomStyle: BottomStyle = BottomStyle.JEANS,
    val shoeStyle: ShoeStyle = ShoeStyle.SNEAKERS,
    val outfitPrimaryIndex: Int = 0,
    val outfitAccentIndex: Int = 4,
    val eyewear: EyewearStyle = EyewearStyle.NONE,
    val hat: HatStyle = HatStyle.NONE,
    val handProp: HandPropStyle = HandPropStyle.NONE,
    val pose: AvatarPose = AvatarPose.CHILL
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("sex", sex.name)
        put("h", heightScale.toDouble())
        put("w", weightScale.toDouble())
        put("skin", skinIndex)
        put("hair", hairStyle.name)
        put("hairColor", hairColorIndex)
        put("eyes", eyeStyle.name)
        put("brows", eyebrowStyle.name)
        put("nose", noseStyle.name)
        put("mouth", mouthStyle.name)
        put("beard", facialHair.name)
        put("top", topStyle.name)
        put("bottom", bottomStyle.name)
        put("shoes", shoeStyle.name)
        put("oc1", outfitPrimaryIndex)
        put("oc2", outfitAccentIndex)
        put("eyewear", eyewear.name)
        put("hat", hat.name)
        put("prop", handProp.name)
        put("pose", pose.name)
    }

    fun toJsonString(): String = toJson().toString()

    companion object {
        private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
            if (raw.isNullOrBlank()) return fallback
            return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: fallback
        }

        fun fromJsonString(json: String?): AvatarConfig? {
            if (json.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(json)
                AvatarConfig(
                    sex = parseEnum(obj.optString("sex"), AvatarSex.MALE),
                    heightScale = obj.optDouble("h", 1.0).toFloat().coerceIn(0.75f, 1.3f),
                    weightScale = obj.optDouble("w", 1.0).toFloat().coerceIn(0.74f, 1.38f),
                    skinIndex = obj.optInt("skin", 1).coerceIn(0, AvatarPalettes.skinTones.lastIndex),
                    hairStyle = parseEnum(obj.optString("hair"), HairStyle.SPIKY),
                    hairColorIndex = obj.optInt("hairColor", 0).coerceIn(0, AvatarPalettes.hairColors.lastIndex),
                    eyeStyle = parseEnum(obj.optString("eyes"), EyeStyle.NORMAL),
                    eyebrowStyle = parseEnum(obj.optString("brows"), EyebrowStyle.NORMAL),
                    noseStyle = parseEnum(obj.optString("nose"), NoseStyle.BUTTON),
                    mouthStyle = parseEnum(obj.optString("mouth"), MouthStyle.GRIN),
                    facialHair = parseEnum(obj.optString("beard"), FacialHairStyle.NONE),
                    topStyle = parseEnum(obj.optString("top"), TopStyle.HOODIE),
                    bottomStyle = parseEnum(obj.optString("bottom"), BottomStyle.JEANS),
                    shoeStyle = parseEnum(obj.optString("shoes"), ShoeStyle.SNEAKERS),
                    outfitPrimaryIndex = obj.optInt("oc1", 0).coerceIn(0, AvatarPalettes.outfitColors.lastIndex),
                    outfitAccentIndex = obj.optInt("oc2", 4).coerceIn(0, AvatarPalettes.outfitColors.lastIndex),
                    eyewear = parseEnum(obj.optString("eyewear"), EyewearStyle.NONE),
                    hat = parseEnum(obj.optString("hat"), HatStyle.NONE),
                    handProp = parseEnum(obj.optString("prop"), HandPropStyle.NONE),
                    pose = parseEnum(obj.optString("pose"), AvatarPose.CHILL)
                )
            } catch (_: Exception) {
                null
            }
        }

        fun fromSeed(seed: String): AvatarConfig {
            val rnd = Random(seed.hashCode().absoluteValue)
            return randomWith(rnd)
        }

        fun randomize(): AvatarConfig = randomWith(Random(System.nanoTime()))

        private fun randomWith(rnd: Random): AvatarConfig {
            val sex = AvatarSex.entries[rnd.nextInt(AvatarSex.entries.size)]
            val skin = when (sex) {
                AvatarSex.ALIEN -> 6
                AvatarSex.ROBOT -> 8
                else -> rnd.nextInt(6)
            }
            return AvatarConfig(
                sex = sex,
                heightScale = 0.82f + rnd.nextFloat() * 0.40f,
                weightScale = 0.80f + rnd.nextFloat() * 0.50f,
                skinIndex = skin,
                hairStyle = HairStyle.entries[rnd.nextInt(HairStyle.entries.size)],
                hairColorIndex = rnd.nextInt(AvatarPalettes.hairColors.size),
                eyeStyle = EyeStyle.entries[rnd.nextInt(EyeStyle.entries.size)],
                eyebrowStyle = EyebrowStyle.entries[rnd.nextInt(EyebrowStyle.entries.size)],
                noseStyle = NoseStyle.entries[rnd.nextInt(NoseStyle.entries.size)],
                mouthStyle = MouthStyle.entries[rnd.nextInt(MouthStyle.entries.size)],
                facialHair = if (sex == AvatarSex.FEMALE && rnd.nextFloat() < 0.8f) FacialHairStyle.NONE else FacialHairStyle.entries[rnd.nextInt(FacialHairStyle.entries.size)],
                topStyle = TopStyle.entries[rnd.nextInt(TopStyle.entries.size)],
                bottomStyle = BottomStyle.entries[rnd.nextInt(BottomStyle.entries.size)],
                shoeStyle = ShoeStyle.entries[rnd.nextInt(ShoeStyle.entries.size)],
                outfitPrimaryIndex = rnd.nextInt(AvatarPalettes.outfitColors.size),
                outfitAccentIndex = rnd.nextInt(AvatarPalettes.outfitColors.size),
                eyewear = EyewearStyle.entries[rnd.nextInt(EyewearStyle.entries.size)],
                hat = HatStyle.entries[rnd.nextInt(HatStyle.entries.size)],
                handProp = HandPropStyle.entries[rnd.nextInt(HandPropStyle.entries.size)],
                pose = AvatarPose.entries[rnd.nextInt(AvatarPose.entries.size)]
            )
        }
    }
}
