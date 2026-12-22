package com.example.avatar

import androidx.compose.ui.graphics.Color
import org.json.JSONObject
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
    BALD("Shiny Bald"),
    // Classic & modern female and nostalgic male styles
    CURLY_WAVY("Curly Wavy"),
    HIGH_BUN("High Bun"),
    BRAIDS("Twin Braids"),
    SIDE_SWEEP("Side Sweep"),
    LAYERED_LONG("Layered Long"),
    PONYTAIL("High Ponytail"),
    CURLY_BANGS("Curly Bangs"),
    CLASSIC_PART("Classic Part"),
    DISCO_AFRO("70s Disco Afro"),
    SHAGGY_70S("70s Shaggy")
}

enum class EyeStyle(val label: String) {
    NORMAL("Chill"),
    GOOGLY("Googly"),
    WINK("Wink"),
    HEART("Heart Eyes"),
    MONEY("Cash $$"),
    LASER("Laser Glow"),
    SLEEPY("Sleepy"),
    CYCLOPS("Cyclops"),
    SPARKLE_GLAM("Sparkle Glam"),
    SMUG_HALF("Smug Side-Eye")
}

enum class EyebrowStyle(val label: String) {
    NORMAL("Normal"),
    UNIBROW("Unibrow"),
    ANGRY("Angry V"),
    SHOCKED("Raised"),
    FANCY("Arch"),
    CLASSIC_THICK("Classic Thick"),
    SCULPTED("Sculpted Wing")
}

enum class NoseStyle(val label: String) {
    BUTTON("Button"),
    CLOWN("Clown Ball"),
    PINOCCHIO("Long Pointy"),
    PIGGY("Piggy Snout"),
    CLASSIC("Classic"),
    AQUILINE("Bold Retro")
}

enum class MouthStyle(val label: String) {
    GRIN("Big Grin"),
    TONGUE("Tongue Out"),
    BUCK_TEETH("Buck Teeth"),
    SHOCKED("Shocked O"),
    SMIRK("Smirk"),
    GRILLZ("Gold Grillz"),
    KISS_POUT("Glam Pout"),
    WHISTLE("Whistle"),
    LAUGH_WIDE("Big Laugh")
}

enum class FacialHairStyle(val label: String) {
    NONE("Clean"),
    HANDLEBAR("Handlebar"),
    WIZARD_BEARD("Wizard Beard"),
    GOATEE("Goatee"),
    STUBBLE("Stubble"),
    // Classic & funny Iranian mustaches and beards
    CHAHO_CURL("Chaho Curl"),
    GHABLI_THICK("Pahlevan Thick"),
    TEHRAN_HANDLEBAR("Tehran Curled"),
    PENCIL_CLASSIC("Cinema Pencil"),
    SHERVIN_FANCY("Fancy Chevron"),
    BABA_BEARD("Baba Full Beard"),
    DAEI_BUSHY("Daei Bushy"),
    CHOP_SIDEBURNS("70s Sideburns")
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
    CROP_TOP("Crop Top"),
    // Classic & modern stylish tops
    FLORAL_TUNIC("Floral Manto"),
    LEATHER_JACKET("Leather Jacket"),
    DENIM_JACKET("Denim Jacket"),
    RETRO_POLO("Retro Polo"),
    EMBROIDERED_SHIRT("Traditional Stitch"),
    CARDIGAN("Cozy Cardigan"),
    PUFFER_JACKET("Winter Puffer")
}

enum class BottomStyle(val label: String) {
    JEANS("Jeans"),
    SHORTS("Shorts"),
    SKIRT("Skirt"),
    CARGO("Cargo Pants"),
    SWEATS("Sweatpants"),
    SPACE_LEGS("Space Suit"),
    PLEATED_SKIRT("Pleated Skirt"),
    BAGGY_90S("90s Baggy"),
    BELL_BOTTOMS("70s Bell-Bottoms"),
    CLASSIC_SLACKS("Classic Slacks")
}

enum class ShoeStyle(val label: String) {
    SNEAKERS("Sneakers"),
    BOOTS("Boots"),
    CLOWN("Clown Shoes"),
    ROLLER_SKATES("Roller Skates"),
    FLIP_FLOPS("Flip-Flops"),
    LOAFERS("Classic Loafers"),
    HEELS_CUTE("Cute Heels"),
    PLASTIC_SANDAL("Retro Sandal"),
    CHELSEA_BOOTS("Chelsea Boots")
}

enum class EyewearStyle(val label: String) {
    NONE("None"),
    THUG_SHADES("Pixel Shades"),
    ROUND_GLASSES("Nerd Glasses"),
    HEART_SHADES("Heart Shades"),
    MONOCLE("Fancy Monocle"),
    VR_HEADSET("VR Visor"),
    GLASSES_3D("3D Red/Blue"),
    AVIATOR_CLASSIC("Gold Aviator"),
    CAT_EYE_RETRO("Retro Cat-Eye"),
    OVERSIZED_GLAM("Glam Oversized"),
    HALF_RIM_PROF("Professor Rim"),
    SHUTTER_SHADES("Party Shutters")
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
    TINFOIL("Tin Foil Hat"),
    // Headwear, scarves, shawls & classic caps
    SHAWL_COLORFUL("Colorful Shawl"),
    SILK_SCARF("Patterned Scarf"),
    HEADBAND_BOW("Cute Bow Band"),
    FLAT_CAP("Classic Flat Cap"),
    KOLA_NAMADI("Felt Kola Cap"),
    FEDORA_CLASSIC("Retro Fedora"),
    BEANIE_KNIT("Knit Beanie"),
    STRAW_HAT("Sun Straw Hat"),
    FLOWER_CROWN("Flower Crown")
}

enum class HandPropStyle(val label: String) {
    NONE("Empty"),
    COFFEE("Coffee Mug"),
    PIZZA("Pizza Slice"),
    CHICKEN("Rubber Chicken"),
    GUITAR("Electric Guitar"),
    WAND("Magic Wand"),
    DUMBBELL("Dumbbell"),
    PHONE("Selfie Phone"),
    // Nostalgic & joyful everyday props
    TEA_GLASS("Slim Tea Glass"),
    SAMOVAR_POT("Golden Samovar"),
    TAR_SETAR("Tar / Setar"),
    BOOMBOX("Cassette Boombox"),
    SUNFLOWER_SEEDS("Roasted Seeds"),
    ICE_CREAM_CONE("Saffron Ice Cream"),
    BACKGAMMON("Backgammon Box"),
    BOUQUET("Flower Bouquet"),
    CAMERA_RETRO("Film Camera"),
    NOTEBOOK_PEN("Notebook & Pen")
}

enum class AvatarPose(val label: String) {
    CHILL("Chill"),
    WAVE("Wave Hi"),
    FLEX("Muscle Flex"),
    PARTY("Party Jump"),
    COOL("Arms Cross"),
    // Articulated standing & action stances
    HANDS_ON_HIPS("Hands on Hips"),
    PEACE_SIGN("Peace Sign"),
    POINT_COOL("Point Cool"),
    LEAN_CAR("Lean on Ride"),
    ARMS_UP_JOY("Arms Up Joy"),
    THINKING("Thinking"),
    SALUTE("Salute"),
    KICK_FUN("Fun Kick"),
    RUN_HAPPY("Happy Run")
}

enum class VehicleStyle(val label: String) {
    NONE("No Vehicle"),
    PEYKAN_CLASSIC("Classic Peykan"),
    NISSAN_ZAMYAD("Blue Pickup"),
    CLASSIC_MINIBUS("Vintage Minibus"),
    BENZ_CLASSIC("Classic Benz"),
    PRIDE_RETRO("Retro City Car"),
    MOTORCYCLE_CLASSIC("Street Moto 125"),
    VESPA_SCOOTER("Retro Vespa"),
    BICYCLE_RETRO("Classic Bicycle")
}

enum class AvatarBackdrop(val label: String) {
    NONE("Studio Glow"),
    SUNSET_STREET("Sunset Boulevard"),
    BAZAAR_ARCH("Traditional Arch"),
    MOUNTAIN_ROAD("Mountain Highway"),
    RETRO_TILE("Turquoise Tile"),
    NEON_CITY("Evening City"),
    GARDEN_PARK("Garden Courtyard")
}

enum class FaceEffectStyle(val label: String) {
    NONE("None"),
    LAUGH_TEARS("Laugh Tears"),
    HEART_FLOAT("Floating Hearts"),
    SPARKLE_GLOW("Sparkles"),
    SWEAT_DROP("Sweat Drop"),
    ANGER_VEIN("Anger Vein"),
    STEAM_PUFF("Steam Puff"),
    SLEEP_ZZZ("Sleepy Zzz"),
    MUSIC_NOTES("Music Notes"),
    QUESTION_MARK("Question ?"),
    EXCLAIM_BOLT("Exclaim !"),
    BLUSH_STICKER("Heart Blush"),
    HALO_RING("Golden Halo"),
    SNOW_FROST("Snowflakes"),
    FIRE_AURA("Fire Aura"),
    CONFETTI_POP("Party Confetti"),
    KISS_MARK("Kiss Mark"),
    THUMBS_BADGE("Check Badge"),
    DIZZY_STARS("Dizzy Stars")
}

data class AvatarPreset(
    val id: String,
    val label: String,
    val emoji: String,
    val config: AvatarConfig
)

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
        Color(0xFF3E2723), // Dark espresso
        Color(0xFF5A3825), // Chestnut
        Color(0xFF9C6644), // Warm caramel
        Color(0xFFF4C44E), // Blonde
        Color(0xFFD9532F), // Ginger
        Color(0xFF8E9AAF), // Salt & pepper silver
        Color(0xFF29B6F6), // Electric blue
        Color(0xFFFF4081), // Neon pink
        Color(0xFFECEFF1)  // Platinum white
    )

    val outfitColors = listOf(
        Color(0xFF0068FD), // Royal Blue
        Color(0xFFE53955), // Crimson
        Color(0xFF00897B), // Persian Turquoise
        Color(0xFF43A047), // Emerald
        Color(0xFF8E24AA), // Royal Purple
        Color(0xFFFB8C00), // Saffron Tangerine
        Color(0xFFFA4F9B), // Rose Flamingo
        Color(0xFF5D4037), // Walnut Brown
        Color(0xFF1E1B54), // Deep Indigo
        Color(0xFFF5ECE0)  // Warm Cream
    )

    val vehicleColors = listOf(
        Color(0xFFF2E8D5), // Classic Peykan Cream
        Color(0xFF1565C0), // Iconic Zamyad Blue
        Color(0xFFE65100), // Vintage Minibus Orange
        Color(0xFFC62828), // Classic Crimson
        Color(0xFF2E7D32), // Forest Emerald
        Color(0xFF546E7A), // Vintage Silver-Blue
        Color(0xFF26C6DA), // Retro Vespa Aqua
        Color(0xFFF48FB1), // Pastel Vespa Pink
        Color(0xFFFFCA28), // Taxi Mustard Gold
        Color(0xFF263238)  // Midnight Classic
    )
}

data class AvatarConfig(
    val sex: AvatarSex = AvatarSex.MALE,
    val heightScale: Float = 1.0f, // 0.78f (Short) .. 1.25f (Giant)
    val weightScale: Float = 1.0f, // 0.76f (Slim) .. 1.35f (Chubby)
    val skinIndex: Int = 1,
    val hairStyle: HairStyle = HairStyle.CLASSIC_PART,
    val hairColorIndex: Int = 0,
    val eyeStyle: EyeStyle = EyeStyle.NORMAL,
    val eyebrowStyle: EyebrowStyle = EyebrowStyle.CLASSIC_THICK,
    val noseStyle: NoseStyle = NoseStyle.CLASSIC,
    val mouthStyle: MouthStyle = MouthStyle.GRIN,
    val facialHair: FacialHairStyle = FacialHairStyle.NONE,
    val topStyle: TopStyle = TopStyle.HOODIE,
    val bottomStyle: BottomStyle = BottomStyle.JEANS,
    val shoeStyle: ShoeStyle = ShoeStyle.SNEAKERS,
    val outfitPrimaryIndex: Int = 0,
    val outfitAccentIndex: Int = 5,
    val eyewear: EyewearStyle = EyewearStyle.NONE,
    val hat: HatStyle = HatStyle.NONE,
    val handProp: HandPropStyle = HandPropStyle.NONE,
    val pose: AvatarPose = AvatarPose.CHILL,
    val vehicle: VehicleStyle = VehicleStyle.NONE,
    val vehicleColorIndex: Int = 0,
    val backdrop: AvatarBackdrop = AvatarBackdrop.NONE,
    val faceEffect: FaceEffectStyle = FaceEffectStyle.NONE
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
        put("vehicle", vehicle.name)
        put("vColor", vehicleColorIndex)
        put("backdrop", backdrop.name)
        put("faceFx", faceEffect.name)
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
                    hairStyle = parseEnum(obj.optString("hair"), HairStyle.CLASSIC_PART),
                    hairColorIndex = obj.optInt("hairColor", 0).coerceIn(0, AvatarPalettes.hairColors.lastIndex),
                    eyeStyle = parseEnum(obj.optString("eyes"), EyeStyle.NORMAL),
                    eyebrowStyle = parseEnum(obj.optString("brows"), EyebrowStyle.CLASSIC_THICK),
                    noseStyle = parseEnum(obj.optString("nose"), NoseStyle.CLASSIC),
                    mouthStyle = parseEnum(obj.optString("mouth"), MouthStyle.GRIN),
                    facialHair = parseEnum(obj.optString("beard"), FacialHairStyle.NONE),
                    topStyle = parseEnum(obj.optString("top"), TopStyle.HOODIE),
                    bottomStyle = parseEnum(obj.optString("bottom"), BottomStyle.JEANS),
                    shoeStyle = parseEnum(obj.optString("shoes"), ShoeStyle.SNEAKERS),
                    outfitPrimaryIndex = obj.optInt("oc1", 0).coerceIn(0, AvatarPalettes.outfitColors.lastIndex),
                    outfitAccentIndex = obj.optInt("oc2", 5).coerceIn(0, AvatarPalettes.outfitColors.lastIndex),
                    eyewear = parseEnum(obj.optString("eyewear"), EyewearStyle.NONE),
                    hat = parseEnum(obj.optString("hat"), HatStyle.NONE),
                    handProp = parseEnum(obj.optString("prop"), HandPropStyle.NONE),
                    pose = parseEnum(obj.optString("pose"), AvatarPose.CHILL),
                    vehicle = parseEnum(obj.optString("vehicle"), VehicleStyle.NONE),
                    vehicleColorIndex = obj.optInt("vColor", 0).coerceIn(0, AvatarPalettes.vehicleColors.lastIndex),
                    backdrop = parseEnum(obj.optString("backdrop"), AvatarBackdrop.NONE),
                    faceEffect = parseEnum(obj.optString("faceFx"), FaceEffectStyle.NONE)
                )
            } catch (_: Exception) {
                null
            }
        }

        val presets: List<AvatarPreset> = listOf(
            AvatarPreset(
                id = "uncle_peykan",
                label = "Uncle Peykan",
                emoji = "🚗",
                config = AvatarConfig(
                    sex = AvatarSex.MALE,
                    heightScale = 0.98f,
                    weightScale = 1.16f,
                    skinIndex = 2,
                    hairStyle = HairStyle.CLASSIC_PART,
                    hairColorIndex = 6,
                    eyeStyle = EyeStyle.NORMAL,
                    eyebrowStyle = EyebrowStyle.CLASSIC_THICK,
                    noseStyle = NoseStyle.AQUILINE,
                    mouthStyle = MouthStyle.GRIN,
                    facialHair = FacialHairStyle.GHABLI_THICK,
                    topStyle = TopStyle.CARDIGAN,
                    bottomStyle = BottomStyle.CLASSIC_SLACKS,
                    shoeStyle = ShoeStyle.LOAFERS,
                    outfitPrimaryIndex = 7,
                    outfitAccentIndex = 9,
                    eyewear = EyewearStyle.AVIATOR_CLASSIC,
                    hat = HatStyle.FLAT_CAP,
                    handProp = HandPropStyle.TEA_GLASS,
                    pose = AvatarPose.LEAN_CAR,
                    vehicle = VehicleStyle.PEYKAN_CLASSIC,
                    vehicleColorIndex = 0,
                    backdrop = AvatarBackdrop.SUNSET_STREET
                )
            ),
            AvatarPreset(
                id = "cafe_girl",
                label = "Cafe Chic",
                emoji = "🛵",
                config = AvatarConfig(
                    sex = AvatarSex.FEMALE,
                    heightScale = 0.98f,
                    weightScale = 0.88f,
                    skinIndex = 1,
                    hairStyle = HairStyle.CURLY_WAVY,
                    hairColorIndex = 2,
                    eyeStyle = EyeStyle.SPARKLE_GLAM,
                    eyebrowStyle = EyebrowStyle.SCULPTED,
                    noseStyle = NoseStyle.BUTTON,
                    mouthStyle = MouthStyle.KISS_POUT,
                    facialHair = FacialHairStyle.NONE,
                    topStyle = TopStyle.FLORAL_TUNIC,
                    bottomStyle = BottomStyle.JEANS,
                    shoeStyle = ShoeStyle.HEELS_CUTE,
                    outfitPrimaryIndex = 2,
                    outfitAccentIndex = 6,
                    eyewear = EyewearStyle.CAT_EYE_RETRO,
                    hat = HatStyle.SHAWL_COLORFUL,
                    handProp = HandPropStyle.BOUQUET,
                    pose = AvatarPose.PEACE_SIGN,
                    vehicle = VehicleStyle.VESPA_SCOOTER,
                    vehicleColorIndex = 7,
                    backdrop = AvatarBackdrop.GARDEN_PARK
                )
            ),
            AvatarPreset(
                id = "dash_classic",
                label = "Classic Gent",
                emoji = "🎩",
                config = AvatarConfig(
                    sex = AvatarSex.MALE,
                    heightScale = 1.08f,
                    weightScale = 1.12f,
                    skinIndex = 3,
                    hairStyle = HairStyle.POMPADOUR,
                    hairColorIndex = 0,
                    eyeStyle = EyeStyle.SMUG_HALF,
                    eyebrowStyle = EyebrowStyle.UNIBROW,
                    noseStyle = NoseStyle.AQUILINE,
                    mouthStyle = MouthStyle.SMIRK,
                    facialHair = FacialHairStyle.TEHRAN_HANDLEBAR,
                    topStyle = TopStyle.TUXEDO,
                    bottomStyle = BottomStyle.CLASSIC_SLACKS,
                    shoeStyle = ShoeStyle.CHELSEA_BOOTS,
                    outfitPrimaryIndex = 8,
                    outfitAccentIndex = 1,
                    eyewear = EyewearStyle.NONE,
                    hat = HatStyle.FEDORA_CLASSIC,
                    handProp = HandPropStyle.BACKGAMMON,
                    pose = AvatarPose.HANDS_ON_HIPS,
                    vehicle = VehicleStyle.BENZ_CLASSIC,
                    vehicleColorIndex = 9,
                    backdrop = AvatarBackdrop.BAZAAR_ARCH
                )
            ),
            AvatarPreset(
                id = "zamyad_driver",
                label = "Blue Pickup",
                emoji = "🚙",
                config = AvatarConfig(
                    sex = AvatarSex.MALE,
                    heightScale = 1.02f,
                    weightScale = 1.24f,
                    skinIndex = 2,
                    hairStyle = HairStyle.CLASSIC_PART,
                    hairColorIndex = 1,
                    eyeStyle = EyeStyle.WINK,
                    eyebrowStyle = EyebrowStyle.CLASSIC_THICK,
                    noseStyle = NoseStyle.CLASSIC,
                    mouthStyle = MouthStyle.LAUGH_WIDE,
                    facialHair = FacialHairStyle.DAEI_BUSHY,
                    topStyle = TopStyle.EMBROIDERED_SHIRT,
                    bottomStyle = BottomStyle.BAGGY_90S,
                    shoeStyle = ShoeStyle.PLASTIC_SANDAL,
                    outfitPrimaryIndex = 0,
                    outfitAccentIndex = 5,
                    eyewear = EyewearStyle.AVIATOR_CLASSIC,
                    hat = HatStyle.KOLA_NAMADI,
                    handProp = HandPropStyle.SUNFLOWER_SEEDS,
                    pose = AvatarPose.POINT_COOL,
                    vehicle = VehicleStyle.NISSAN_ZAMYAD,
                    vehicleColorIndex = 1,
                    backdrop = AvatarBackdrop.MOUNTAIN_ROAD
                )
            ),
            AvatarPreset(
                id = "minibus_crew",
                label = "Roadtrip Bus",
                emoji = "🚐",
                config = AvatarConfig(
                    sex = AvatarSex.MALE,
                    heightScale = 1.0f,
                    weightScale = 1.08f,
                    skinIndex = 2,
                    hairStyle = HairStyle.SHAGGY_70S,
                    hairColorIndex = 2,
                    eyeStyle = EyeStyle.NORMAL,
                    eyebrowStyle = EyebrowStyle.FANCY,
                    noseStyle = NoseStyle.CLASSIC,
                    mouthStyle = MouthStyle.WHISTLE,
                    facialHair = FacialHairStyle.CHOP_SIDEBURNS,
                    topStyle = TopStyle.DENIM_JACKET,
                    bottomStyle = BottomStyle.BELL_BOTTOMS,
                    shoeStyle = ShoeStyle.BOOTS,
                    outfitPrimaryIndex = 5,
                    outfitAccentIndex = 9,
                    eyewear = EyewearStyle.HALF_RIM_PROF,
                    hat = HatStyle.NONE,
                    handProp = HandPropStyle.BOOMBOX,
                    pose = AvatarPose.ARMS_UP_JOY,
                    vehicle = VehicleStyle.CLASSIC_MINIBUS,
                    vehicleColorIndex = 2,
                    backdrop = AvatarBackdrop.MOUNTAIN_ROAD
                )
            ),
            AvatarPreset(
                id = "setar_artist",
                label = "Folk Musician",
                emoji = "🎶",
                config = AvatarConfig(
                    sex = AvatarSex.FEMALE,
                    heightScale = 1.02f,
                    weightScale = 0.90f,
                    skinIndex = 1,
                    hairStyle = HairStyle.BRAIDS,
                    hairColorIndex = 1,
                    eyeStyle = EyeStyle.NORMAL,
                    eyebrowStyle = EyebrowStyle.SCULPTED,
                    noseStyle = NoseStyle.BUTTON,
                    mouthStyle = MouthStyle.GRIN,
                    facialHair = FacialHairStyle.NONE,
                    topStyle = TopStyle.EMBROIDERED_SHIRT,
                    bottomStyle = BottomStyle.PLEATED_SKIRT,
                    shoeStyle = ShoeStyle.LOAFERS,
                    outfitPrimaryIndex = 4,
                    outfitAccentIndex = 2,
                    eyewear = EyewearStyle.ROUND_GLASSES,
                    hat = HatStyle.FLOWER_CROWN,
                    handProp = HandPropStyle.TAR_SETAR,
                    pose = AvatarPose.WAVE,
                    vehicle = VehicleStyle.BICYCLE_RETRO,
                    vehicleColorIndex = 6,
                    backdrop = AvatarBackdrop.RETRO_TILE
                )
            ),
            AvatarPreset(
                id = "disco_70s",
                label = "70s Disco",
                emoji = "🕺",
                config = AvatarConfig(
                    sex = AvatarSex.MALE,
                    heightScale = 1.06f,
                    weightScale = 0.96f,
                    skinIndex = 2,
                    hairStyle = HairStyle.DISCO_AFRO,
                    hairColorIndex = 1,
                    eyeStyle = EyeStyle.SPARKLE_GLAM,
                    eyebrowStyle = EyebrowStyle.FANCY,
                    noseStyle = NoseStyle.CLASSIC,
                    mouthStyle = MouthStyle.LAUGH_WIDE,
                    facialHair = FacialHairStyle.SHERVIN_FANCY,
                    topStyle = TopStyle.RETRO_POLO,
                    bottomStyle = BottomStyle.BELL_BOTTOMS,
                    shoeStyle = ShoeStyle.CHELSEA_BOOTS,
                    outfitPrimaryIndex = 1,
                    outfitAccentIndex = 5,
                    eyewear = EyewearStyle.AVIATOR_CLASSIC,
                    hat = HatStyle.NONE,
                    handProp = HandPropStyle.CAMERA_RETRO,
                    pose = AvatarPose.KICK_FUN,
                    vehicle = VehicleStyle.PEYKAN_CLASSIC,
                    vehicleColorIndex = 3,
                    backdrop = AvatarBackdrop.NEON_CITY
                )
            ),
            AvatarPreset(
                id = "speedy_125",
                label = "City Rider",
                emoji = "🏍️",
                config = AvatarConfig(
                    sex = AvatarSex.MALE,
                    heightScale = 0.95f,
                    weightScale = 0.92f,
                    skinIndex = 2,
                    hairStyle = HairStyle.SPIKY,
                    hairColorIndex = 0,
                    eyeStyle = EyeStyle.WINK,
                    eyebrowStyle = EyebrowStyle.SHOCKED,
                    noseStyle = NoseStyle.BUTTON,
                    mouthStyle = MouthStyle.GRIN,
                    facialHair = FacialHairStyle.PENCIL_CLASSIC,
                    topStyle = TopStyle.LEATHER_JACKET,
                    bottomStyle = BottomStyle.JEANS,
                    shoeStyle = ShoeStyle.SNEAKERS,
                    outfitPrimaryIndex = 8,
                    outfitAccentIndex = 1,
                    eyewear = EyewearStyle.THUG_SHADES,
                    hat = HatStyle.BEANIE_KNIT,
                    handProp = HandPropStyle.ICE_CREAM_CONE,
                    pose = AvatarPose.RUN_HAPPY,
                    vehicle = VehicleStyle.MOTORCYCLE_CLASSIC,
                    vehicleColorIndex = 3,
                    backdrop = AvatarBackdrop.SUNSET_STREET
                )
            ),
            AvatarPreset(
                id = "joyful_aunt",
                label = "Sunny Auntie",
                emoji = "🍵",
                config = AvatarConfig(
                    sex = AvatarSex.FEMALE,
                    heightScale = 0.92f,
                    weightScale = 1.18f,
                    skinIndex = 1,
                    hairStyle = HairStyle.HIGH_BUN,
                    hairColorIndex = 6,
                    eyeStyle = EyeStyle.NORMAL,
                    eyebrowStyle = EyebrowStyle.CLASSIC_THICK,
                    noseStyle = NoseStyle.BUTTON,
                    mouthStyle = MouthStyle.LAUGH_WIDE,
                    facialHair = FacialHairStyle.NONE,
                    topStyle = TopStyle.CARDIGAN,
                    bottomStyle = BottomStyle.PLEATED_SKIRT,
                    shoeStyle = ShoeStyle.LOAFERS,
                    outfitPrimaryIndex = 6,
                    outfitAccentIndex = 9,
                    eyewear = EyewearStyle.OVERSIZED_GLAM,
                    hat = HatStyle.SILK_SCARF,
                    handProp = HandPropStyle.SAMOVAR_POT,
                    pose = AvatarPose.HANDS_ON_HIPS,
                    vehicle = VehicleStyle.PRIDE_RETRO,
                    vehicleColorIndex = 8,
                    backdrop = AvatarBackdrop.BAZAAR_ARCH
                )
            ),
            AvatarPreset(
                id = "retro_student",
                label = "Retro Student",
                emoji = "🚲",
                config = AvatarConfig(
                    sex = AvatarSex.FEMALE,
                    heightScale = 1.0f,
                    weightScale = 0.94f,
                    skinIndex = 1,
                    hairStyle = HairStyle.PONYTAIL,
                    hairColorIndex = 2,
                    eyeStyle = EyeStyle.NORMAL,
                    eyebrowStyle = EyebrowStyle.SCULPTED,
                    noseStyle = NoseStyle.BUTTON,
                    mouthStyle = MouthStyle.GRIN,
                    facialHair = FacialHairStyle.NONE,
                    topStyle = TopStyle.PUFFER_JACKET,
                    bottomStyle = BottomStyle.BAGGY_90S,
                    shoeStyle = ShoeStyle.SNEAKERS,
                    outfitPrimaryIndex = 3,
                    outfitAccentIndex = 5,
                    eyewear = EyewearStyle.ROUND_GLASSES,
                    hat = HatStyle.HEADBAND_BOW,
                    handProp = HandPropStyle.NOTEBOOK_PEN,
                    pose = AvatarPose.THINKING,
                    vehicle = VehicleStyle.BICYCLE_RETRO,
                    vehicleColorIndex = 4,
                    backdrop = AvatarBackdrop.GARDEN_PARK
                )
            )
        )

        fun fromSeed(seed: String): AvatarConfig {
            val rnd = Random(seed.hashCode() and 0x7FFFFFFF)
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
            val femaleHairs = listOf(
                HairStyle.CURLY_WAVY, HairStyle.HIGH_BUN, HairStyle.BRAIDS,
                HairStyle.SIDE_SWEEP, HairStyle.LAYERED_LONG, HairStyle.PONYTAIL,
                HairStyle.CURLY_BANGS, HairStyle.LONG, HairStyle.BOB, HairStyle.PIGTAILS
            )
            val maleHairs = listOf(
                HairStyle.CLASSIC_PART, HairStyle.POMPADOUR, HairStyle.SPIKY,
                HairStyle.DISCO_AFRO, HairStyle.SHAGGY_70S, HairStyle.MULLET,
                HairStyle.AFRO, HairStyle.MOHAWK, HairStyle.BALD
            )
            val hair = when (sex) {
                AvatarSex.FEMALE -> femaleHairs[rnd.nextInt(femaleHairs.size)]
                AvatarSex.MALE -> maleHairs[rnd.nextInt(maleHairs.size)]
                else -> HairStyle.entries[rnd.nextInt(HairStyle.entries.size)]
            }
            val hat = if (rnd.nextFloat() < 0.7f) {
                HatStyle.entries[rnd.nextInt(HatStyle.entries.size)]
            } else HatStyle.NONE
            val vehicle = if (rnd.nextFloat() < 0.65f) {
                VehicleStyle.entries[1 + rnd.nextInt(VehicleStyle.entries.size - 1)]
            } else VehicleStyle.NONE
            val backdrop = if (rnd.nextFloat() < 0.75f) {
                AvatarBackdrop.entries[1 + rnd.nextInt(AvatarBackdrop.entries.size - 1)]
            } else AvatarBackdrop.NONE

            return AvatarConfig(
                sex = sex,
                heightScale = 0.85f + rnd.nextFloat() * 0.32f,
                weightScale = 0.82f + rnd.nextFloat() * 0.44f,
                skinIndex = skin,
                hairStyle = hair,
                hairColorIndex = rnd.nextInt(AvatarPalettes.hairColors.size),
                eyeStyle = EyeStyle.entries[rnd.nextInt(EyeStyle.entries.size)],
                eyebrowStyle = EyebrowStyle.entries[rnd.nextInt(EyebrowStyle.entries.size)],
                noseStyle = NoseStyle.entries[rnd.nextInt(NoseStyle.entries.size)],
                mouthStyle = MouthStyle.entries[rnd.nextInt(MouthStyle.entries.size)],
                facialHair = if (sex == AvatarSex.FEMALE) {
                    FacialHairStyle.NONE
                } else {
                    FacialHairStyle.entries[rnd.nextInt(FacialHairStyle.entries.size)]
                },
                topStyle = TopStyle.entries[rnd.nextInt(TopStyle.entries.size)],
                bottomStyle = BottomStyle.entries[rnd.nextInt(BottomStyle.entries.size)],
                shoeStyle = ShoeStyle.entries[rnd.nextInt(ShoeStyle.entries.size)],
                outfitPrimaryIndex = rnd.nextInt(AvatarPalettes.outfitColors.size),
                outfitAccentIndex = rnd.nextInt(AvatarPalettes.outfitColors.size),
                eyewear = if (rnd.nextFloat() < 0.6f) EyewearStyle.entries[rnd.nextInt(EyewearStyle.entries.size)] else EyewearStyle.NONE,
                hat = hat,
                handProp = if (rnd.nextFloat() < 0.75f) HandPropStyle.entries[rnd.nextInt(HandPropStyle.entries.size)] else HandPropStyle.NONE,
                pose = AvatarPose.entries[rnd.nextInt(AvatarPose.entries.size)],
                vehicle = vehicle,
                vehicleColorIndex = rnd.nextInt(AvatarPalettes.vehicleColors.size),
                backdrop = backdrop
            )
        }
    }
}
