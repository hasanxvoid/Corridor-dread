package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class ProtagonistGender(
    val displayName: String,
    val journalistName: String,
    val bio: String
) {
    MALE(
        displayName = "MALE",
        journalistName = "ETHAN VANCE",
        bio = "American survivor & field investigator trapped inside Blackwood Hollow overnight with only a bodycam and flashlight."
    ),
    FEMALE(
        displayName = "FEMALE",
        journalistName = "CLAIRE VANCE",
        bio = "Field photojournalist trapped in Blackwood Hollow. Quieter footsteps and steadier bodycam handling under panic."
    )
}

enum class ProtagonistOutfit(
    val displayName: String,
    val sleeveColorHex: Long,
    val cuffColorHex: Long,
    val unlockRequirement: String,
    val requiredChaptersCleared: Int
) {
    PRESS_JACKET(
        displayName = "PRESS FIELD JACKET",
        sleeveColorHex = 0xFF2B343E,
        cuffColorHex = 0xFF434E5C,
        unlockRequirement = "Default",
        requiredChaptersCleared = 0
    ),
    RAINCOAT_AMBER(
        displayName = "STORM RAINCOAT",
        sleeveColorHex = 0xFF8C6924,
        cuffColorHex = 0xFFB88D38,
        unlockRequirement = "Default",
        requiredChaptersCleared = 0
    ),
    NIGHT_WATCH(
        displayName = "MIDNIGHT TRENCH",
        sleeveColorHex = 0xFF1F1B24,
        cuffColorHex = 0xFF473E52,
        unlockRequirement = "Escape 2 Chapters",
        requiredChaptersCleared = 2
    ),
    CRIMSON_SURVIVOR(
        displayName = "HOLLOW SURVIVOR",
        sleeveColorHex = 0xFF5A1922,
        cuffColorHex = 0xFF8E2B37,
        unlockRequirement = "Escape 4 Chapters",
        requiredChaptersCleared = 4
    )
}

enum class GameMode(
    val displayName: String,
    val tagline: String
) {
    STORY("STORY MODE", "Nightmare Hollow & Blackwood campaign • Clues, doors & multiple endings"),
    SURVIVAL("SURVIVAL NIGHT", "Dynamic rotating roster of killers as you grab 5 Brass Keys before 6:00 AM"),
    CUSTOM_NIGHTMARE("CUSTOM NIGHTMARE", "Select 1 to 5 specific horror killers from all 10 to hunt you at once"),
    NIGHTMARE("NIGHTMARE MODE", "Brutal AI • Faster door-smashing, scarce batteries & nightmare shifts"),
    FREE_EXPLORE("FREE EXPLORE", "Explore locations & lore safely without lethal chases"),
    HORROR_SHOOTER("SHOOTER MODE", "Loaded pistol & shotgun — hunt & eliminate all horror killers!")
}

enum class Difficulty(
    val displayName: String,
    val speedMult: Float,
    val detectMult: Float,
    val doorDamageMult: Float,
    val startMedkits: Int,
    val startFlares: Int,
    val startPlanks: Int
) {
    EASY("EASY", 0.84f, 0.85f, 0.72f, 2, 3, 4),
    NORMAL("NORMAL", 1.0f, 1.0f, 1.0f, 1, 2, 3),
    HARD("HARD", 1.14f, 1.15f, 1.32f, 1, 1, 2),
    NIGHTMARE("NIGHTMARE", 1.26f, 1.28f, 1.65f, 0, 1, 2)
}

enum class GraphicsQuality(
    val displayName: String,
    val maxPointLights: Int,
    val maxParticles: Int,
    val enableShadows: Boolean,
    val fogQuality: Float
) {
    LOW("LOW", 3, 18, false, 1.15f),
    MEDIUM("MEDIUM", 4, 34, true, 1.05f),
    HIGH("HIGH", 6, 56, true, 1.0f),
    ULTRA("ULTRA", 6, 86, true, 0.94f)
}

enum class EscapeEndingType(
    val title: String,
    val subtitle: String
) {
    STANDARD_ESCAPE(
        title = "SURVIVED UNTIL DAWN",
        subtitle = "You unbolted the heavy steel exit door and fled Blackwood Hollow alive — but the nightmare lingers."
    ),
    SECRET_TRUTH_ENDING(
        title = "TRUTH UNCOVERED ENDING",
        subtitle = "Every hidden case file recovered! Your bodycam tape exposes the Nightmare Hollow murders before 6:00 AM."
    ),
    BOAT_ESCAPE(
        title = "ESCAPED BLACKWOOD COAST",
        subtitle = "The rescue speedboat roars across the foggy bay toward the glowing American skyline — leaving all 10 killers behind on the pier!"
    )
}

enum class CameraMode(val shortLabel: String) {
    THIRD_PERSON("3RD"),
    FIRST_PERSON("1ST")
}

enum class ScreenOrientationMode(val displayName: String) {
    AUTO("AUTO"),
    LANDSCAPE("HORIZONTAL"),
    PORTRAIT("VERTICAL")
}

enum class EquippedTool(
    val displayName: String,
    val shortName: String,
    val isWeapon: Boolean,
    val description: String
) {
    FLASHLIGHT(
        displayName = "FLASHLIGHT",
        shortName = "LIGHT",
        isWeapon = false,
        description = "High-powered coastal beam & tactical stun strobe"
    ),
    FLARE_REVOLVER(
        displayName = "STUN FLARE REVOLVER",
        shortName = "FLARE GUN",
        isWeapon = true,
        description = "Fires a blinding magnesium bolt that stuns ANY killer for 4.5s"
    ),
    BINOCULARS(
        displayName = "BINOCULARS",
        shortName = "SCOPE",
        isWeapon = false,
        description = "2.5x optical zoom & rangefinder to spy on killers from afar"
    ),
    MEDKIT(
        displayName = "FIELD MEDKIT",
        shortName = "MEDKIT",
        isWeapon = false,
        description = "Restores +1 Health immediately during survival chases"
    ),
    DECOY_BOTTLE(
        displayName = "NOISE DECOY BOTTLE",
        shortName = "BOTTLE",
        isWeapon = true,
        description = "Throws a shattering glass bottle to lure patrolling killers away"
    ),
    TASER(
        displayName = "USA POLICE STUN TASER",
        shortName = "TASER",
        isWeapon = true,
        description = "Silent close-range arc stuns ANY killer (3.2s) without alerting others"
    ),
    SHOTGUN_SALT(
        displayName = "12-GAUGE SALT SHOTGUN",
        shortName = "SHOTGUN",
        isWeapon = true,
        description = "Heavy rock-salt blast knocks back & stuns ANY killer (4.2s) — loud boom alerts hunters!"
    )
}

enum class AchievementId(
    val title: String,
    val description: String
) {
    FIRST_ESCAPE("SURVIVED THE NIGHT", "Escape any Nightmare Hollow or Blackwood chapter alive."),
    BARRICADE_SURVIVOR("HOLD THE DOOR!", "Survive a violent monster door siege behind a locked or barricaded door."),
    GHOST_IN_LOCKER("HOLD YOUR BREATH", "Hide inside a closet or under a table while a killer walks right past."),
    BLACKWOOD_TRUTH("BODYCAM EVIDENCE", "Find all hidden lore documents in a chapter and trigger the Secret Truth Ending."),
    SURVIVAL_VETERAN("HOLLOW VETERAN", "Survive over 90 seconds in Survival Night Mode."),
    NIGHTMARE_CONQUEROR("NIGHTMARE ESCAPEE", "Escape in Custom Nightmare, Nightmare Mode, or Nightmare Difficulty.")
}

data class LoreDocument(
    val id: String,
    val chapterNumber: Int,
    val title: String,
    val location: String,
    val body: String
)

enum class KillerType(
    val id: Int,
    val displayName: String,
    val epithet: String,
    val weapon: String,
    @DrawableRes val portraitRes: Int,
    @DrawableRes val spriteRes: Int,
    val baseSpeed: Float,
    val chaseSpeed: Float,
    val detectionRange: Float,
    val doorBreakPower: Float,
    val heightScale: Float,
    val widthScale: Float,
    val strobeVulnerable: Boolean,
    val canIllusionDecoy: Boolean,
    val causesBlackout: Boolean,
    val voicePitch: Float,
    val voiceRate: Float,
    val speakAloud: Boolean,
    val spotDialogues: List<String>,
    val stalkDialogues: List<String>,
    val doorSiegeDialogues: List<String>,
    val attackDialogues: List<String>,
    val dossierSummary: String,
    val ambushBehavior: String,
    val survivalTip: String,
    val threatRating: Int
) {
    SAW_MIME(
        id = 1,
        displayName = "SILENT HARLEQUIN",
        epithet = "Stairwell Silent Mime",
        weapon = "Bloodied Hacksaw & Horn",
        portraitRes = R.drawable.killer_portrait_1,
        spriteRes = R.drawable.killer_sprite_1,
        baseSpeed = 1.72f,
        chaseSpeed = 3.52f,
        detectionRange = 11.6f,
        doorBreakPower = 22f,
        heightScale = 2.18f,
        widthScale = 1.44f,
        strobeVulnerable = true,
        canIllusionDecoy = false,
        causesBlackout = false,
        voicePitch = 0.65f,
        voiceRate = 0.85f,
        speakAloud = false,
        spotDialogues = listOf(
            "*The Silent Harlequin stands motionless on the stairwell landing, tilting his head with a blood-stained grin...*",
            "*A rusted hacksaw scrapes silently down the wooden stair rail...*"
        ),
        stalkDialogues = listOf(
            "*SQUEAK-HONK!* A mocking clown horn echoes right behind you in pitch silence!",
            "*Heavy silent boots creep down the steps directly above your head...*"
        ),
        doorSiegeDialogues = listOf(
            "*SILENT HARLEQUIN SAWS SILENTLY THROUGH THE DOOR FRAME!*",
            "*Terrifying soundless blows rattle the deadbolt!*"
        ),
        attackDialogues = listOf("*SILENT HARLEQUIN LUNGES WITH A BLOODIED HACKSAW!*"),
        dossierSummary = "A completely silent black-and-white harlequin who freezes on stairwells and doorways tilting his head, squeaks a mocking bicycle horn, then erupts into a fast hacksaw lunge.",
        ambushBehavior = "Freezes motionless in doorways & staircases watching you, honks silently in the dark, then launches a furious hacksaw rush.",
        survivalTip = "Check staircase landings with your flashlight before climbing! Slam & barricade doors or stun him with STROBE / Flare.",
        threatRating = 5
    ),
    RED_CLOWN(
        id = 2,
        displayName = "GUTTER JESTER",
        epithet = "Red Balloon Storm Stalker",
        weapon = "Crimson Lure & Claws",
        portraitRes = R.drawable.killer_portrait_2,
        spriteRes = R.drawable.killer_sprite_2,
        baseSpeed = 1.78f,
        chaseSpeed = 3.48f,
        detectionRange = 11.6f,
        doorBreakPower = 22f,
        heightScale = 2.18f,
        widthScale = 1.48f,
        strobeVulnerable = true,
        canIllusionDecoy = true,
        causesBlackout = false,
        voicePitch = 0.78f,
        voiceRate = 0.82f,
        speakAloud = true,
        spotDialogues = listOf(
            "Hehehe... your boat drifted down into my cellar. Come get it!",
            "Look at the red balloon... right behind you!",
            "You should never have entered Blackwood Hollow!"
        ),
        stalkDialogues = listOf(
            "I can smell your fear in the dark...",
            "Come out, survivor... we all float in the basement...",
            "Your heartbeat is so loud... hehehe..."
        ),
        doorSiegeDialogues = listOf(
            "Knock, knock! Let me inside!",
            "Open the door... I brought you a red balloon!"
        ),
        attackDialogues = listOf("TIME TO FLOAT!", "GOTCHA!"),
        dossierSummary = "Spawns floating red balloons as omens, flickers corridor bulbs, laughs with distorted echo, and rushes out of shadows with glowing orange eyes.",
        ambushBehavior = "Flickers lights and spawns red balloon warnings before rushing from dark hallways.",
        survivalTip = "When a red balloon appears or lights flicker, prepare to run, lock a door, or throw a Decoy Flare.",
        threatRating = 4
    ),
    FURNACE_CLAW(
        id = 3,
        displayName = "CINDER CLAW",
        epithet = "Boiler Dream Stalker",
        weapon = "Razor-Bladed Glove",
        portraitRes = R.drawable.killer_portrait_3,
        spriteRes = R.drawable.killer_sprite_3,
        baseSpeed = 1.88f,
        chaseSpeed = 3.62f,
        detectionRange = 12.0f,
        doorBreakPower = 26f,
        heightScale = 2.10f,
        widthScale = 1.38f,
        strobeVulnerable = true,
        canIllusionDecoy = false,
        causesBlackout = true,
        voicePitch = 0.56f,
        voiceRate = 0.78f,
        speakAloud = true,
        spotDialogues = listOf(
            "One, two... Cinder Claw is coming for you!",
            "Welcome to my nightmare corridor!",
            "Hear my blades scraping the walls?!"
        ),
        stalkDialogues = listOf(
            "Three, four... better lock your door!",
            "Don't fall asleep in that closet...",
            "My claws are hungry tonight!"
        ),
        doorSiegeDialogues = listOf(
            "Five, six... wood won't hold my claws!",
            "SCRATCH... SCRATCH... I'M COMING THROUGH!"
        ),
        attackDialogues = listOf("SWEET DREAMS!", "YOU'RE MINE NOW!"),
        dossierSummary = "Triggers the Nightmare Dimension Shift — flooding hallways with pulsing blood-red & purple strobe mist while scraping razor steel along the walls.",
        ambushBehavior = "Warps room lighting into pulsing red/purple nightmare corridors and attacks aggressively until you flee the room.",
        survivalTip = "Leave the room immediately when the Nightmare Shift begins! Flip breakers or STROBE him to escape.",
        threatRating = 5
    ),
    HOLLOW_MASK(
        id = 4,
        displayName = "THE PALE SHAPE",
        epithet = "Doorframe Shadow Stalker",
        weapon = "Kitchen Knife & Brute Force",
        portraitRes = R.drawable.killer_portrait_4,
        spriteRes = R.drawable.killer_sprite_4,
        baseSpeed = 1.72f,
        chaseSpeed = 3.30f,
        detectionRange = 13.0f,
        doorBreakPower = 34f,
        heightScale = 2.22f,
        widthScale = 1.44f,
        strobeVulnerable = false,
        canIllusionDecoy = false,
        causesBlackout = false,
        voicePitch = 0.50f,
        voiceRate = 0.70f,
        speakAloud = false,
        spotDialogues = listOf(
            "*The pale mask stares motionless from behind the doorframe...*",
            "*Heavy rhythmic breathing echoes through the dark hallway.*"
        ),
        stalkDialogues = listOf(
            "*You look away... and hear slow boots closing right behind you.*",
            "*Deep raspy breathing directly behind your neck...*"
        ),
        doorSiegeDialogues = listOf(
            "*MASSIVE SHOULDER SLAMS CRACK THE DOORFRAME!*",
            "*THE PALE SHAPE IS SMASHING RIGHT THROUGH!*"
        ),
        attackDialogues = listOf("*THE PALE SHAPE STRIKES FROM BEHIND!*"),
        dossierSummary = "Relentless slow stalker who peeks from doorframes. Freezes when caught directly in your flashlight beam from afar, but silently repositions behind you when you look away.",
        ambushBehavior = "Freezes in distant flashlight beams, then silently stalks directly behind your back when you turn away!",
        survivalTip = "STROBE does not stop him! Keep checking behind you, barricade doors, and never let him trap you in a dead end.",
        threatRating = 5
    ),
    STITCHED_DOLL(
        id = 5,
        displayName = "STITCHED POPPET",
        epithet = "Low-Floor Speed Rusher",
        weapon = "Carving Knife",
        portraitRes = R.drawable.killer_portrait_5,
        spriteRes = R.drawable.killer_sprite_5,
        baseSpeed = 2.15f,
        chaseSpeed = 3.92f,
        detectionRange = 10.6f,
        doorBreakPower = 18f,
        heightScale = 1.15f,
        widthScale = 0.92f,
        strobeVulnerable = true,
        canIllusionDecoy = false,
        causesBlackout = false,
        voicePitch = 1.52f,
        voiceRate = 1.12f,
        speakAloud = true,
        spotDialogues = listOf(
            "Hi! Wanna play?! Hehehe!",
            "Check the floor, best friend!",
            "Don't run away, playtime just started!"
        ),
        stalkDialogues = listOf(
            "Where are you hiding? Under the bed?!",
            "Friends till the end... hahaha!",
            "Peek-a-boo! Right at your ankles!"
        ),
        doorSiegeDialogues = listOf(
            "Open up! You can't lock me out!",
            "Hehehe! Hacking right through this door!"
        ),
        attackDialogues = listOf("PLAYTIME IS OVER!", "GOT YOU, FRIEND!"),
        dossierSummary = "Ankle-height speed rusher attacking out of dark floor corners with eerie giggles, forcing you to sweep the baseboards with your flashlight.",
        ambushBehavior = "Ultra-fast low-profile corner sprints and sudden ankle ambushes.",
        survivalTip = "Tilt your flashlight down to spot him early! Lock doors to slow him, then STROBE when he rushes.",
        threatRating = 4
    ),
    THE_SHROUD(
        id = 6,
        displayName = "CALLER SHROUD",
        epithet = "Phone-Ring Ambush Killer",
        weapon = "Buck Hunting Knife",
        portraitRes = R.drawable.killer_portrait_6,
        spriteRes = R.drawable.killer_sprite_6,
        baseSpeed = 2.02f,
        chaseSpeed = 3.98f,
        detectionRange = 12.6f,
        doorBreakPower = 26f,
        heightScale = 2.16f,
        widthScale = 1.44f,
        strobeVulnerable = true,
        canIllusionDecoy = true,
        causesBlackout = false,
        voicePitch = 0.62f,
        voiceRate = 0.80f,
        speakAloud = true,
        spotDialogues = listOf(
            "Hello... I heard the latch click. Don't look back up the stairs.",
            "I'm calling from inside the house!",
            "Turn around... I'm right behind you."
        ),
        stalkDialogues = listOf(
            "*RING... RING...* Answer the phone...",
            "You locked the door from the inside with me.",
            "I hear every breath you take."
        ),
        doorSiegeDialogues = listOf(
            "Open the door... let's finish the call!",
            "BARRICADES WON'T SAVE YOU TONIGHT!"
        ),
        attackDialogues = listOf("SURPRISE!", "LIGHTS OUT!"),
        dossierSummary = "Triggers a chilling telephone ring audio cue moments before sprinting out of side rooms to ambush you at hallway corners.",
        ambushBehavior = "Rings a phantom phone before launching a blazing-fast corner ambush sprint.",
        survivalTip = "The second you hear the phone ring, peek corners or dive into a closet and hold your breath!",
        threatRating = 5
    ),
    LEATHERFACE(
        id = 7,
        displayName = "BUTCHER SAW",
        epithet = "Basement Chainsaw Charger",
        weapon = "Revving Gas Chainsaw",
        portraitRes = R.drawable.killer_portrait_7,
        spriteRes = R.drawable.killer_sprite_7,
        baseSpeed = 1.82f,
        chaseSpeed = 4.18f,
        detectionRange = 11.8f,
        doorBreakPower = 42f,
        heightScale = 2.26f,
        widthScale = 1.56f,
        strobeVulnerable = false,
        canIllusionDecoy = false,
        causesBlackout = false,
        voicePitch = 0.48f,
        voiceRate = 0.72f,
        speakAloud = false,
        spotDialogues = listOf(
            "*DEAFENING CHAINSAW ROAR ERUPTS DOWN THE CONCRETE CORRIDOR!*",
            "*Heavy boots thunder as a revving saw blade tears sparks off the wall!*"
        ),
        stalkDialogues = listOf(
            "*Low idling chainsaw engine rumbles through the floorboards...*",
            "*Heavy footsteps stomp down the basement corridor...*"
        ),
        doorSiegeDialogues = listOf(
            "*BUTCHER SAW SHREDS STRAIGHT THROUGH THE WOODEN DOOR!*",
            "*SHREDDING TIMBER & ROARING CHAINSAW SHAKE THE ROOM!*"
        ),
        attackDialogues = listOf("*ROARING CHAINSAW CHARGE!*"),
        dossierSummary = "Massive basement predator with heavy footsteps and a screaming chainsaw. Aggressively patrols corridors and executes terrifying straight-line charges.",
        ambushBehavior = "Revs his chainsaw loudly, shreds doors faster than any other killer, and sprints in lethal straight lines.",
        survivalTip = "Break line of sight around sharp corners! Never rely on a single unbarricaded door against his chainsaw.",
        threatRating = 5
    ),
    VALAK(
        id = 8,
        displayName = "VEILED SISTER",
        epithet = "Misty Corridor Static Apparition",
        weapon = "Cursed Spectral Presence",
        portraitRes = R.drawable.killer_portrait_8,
        spriteRes = R.drawable.killer_sprite_8,
        baseSpeed = 1.74f,
        chaseSpeed = 3.72f,
        detectionRange = 12.2f,
        doorBreakPower = 24f,
        heightScale = 2.24f,
        widthScale = 1.44f,
        strobeVulnerable = true,
        canIllusionDecoy = true,
        causesBlackout = true,
        voicePitch = 0.52f,
        voiceRate = 0.72f,
        speakAloud = true,
        spotDialogues = listOf(
            "*Bodycam static tears across the lens as a black veil hovers in the mist...*",
            "God has abandoned Blackwood Hollow..."
        ),
        stalkDialogues = listOf(
            "*Chilling whispered Latin chants distort your bodycam microphone...*",
            "*EMF static spikes — she is standing in the mist ahead!*"
        ),
        doorSiegeDialogues = listOf(
            "*Freezing frost & violent static shatter the doorway!*",
            "No door can keep the darkness out..."
        ),
        attackDialogues = listOf("*BLINDING STATIC TELEPORT JUMPSCARE!*"),
        dossierSummary = "Appears motionless in misty corridors. Approaching causes severe bodycam static & chromatic aberration followed by a sudden turn-around teleport ambush.",
        ambushBehavior = "Spikes EMF bodycam static severely when close and teleports to ambush when you linger too near.",
        survivalTip = "When your bodycam fills with static and purple mist, back away fast or flash STROBE immediately!",
        threatRating = 5
    ),
    JASON_VOORHEES(
        id = 9,
        displayName = "LAKE REAPER",
        epithet = "Light-Smashing Camp Stalker",
        weapon = "Bloodied Machete",
        portraitRes = R.drawable.killer_portrait_9,
        spriteRes = R.drawable.killer_sprite_9,
        baseSpeed = 1.84f,
        chaseSpeed = 3.56f,
        detectionRange = 13.8f,
        doorBreakPower = 38f,
        heightScale = 2.28f,
        widthScale = 1.52f,
        strobeVulnerable = false,
        canIllusionDecoy = false,
        causesBlackout = true,
        voicePitch = 0.45f,
        voiceRate = 0.68f,
        speakAloud = false,
        spotDialogues = listOf(
            "*Ki... ki... ki... ma... ma... ma... Heavy breathing fills the pitch-black room.*",
            "*Nearby bulbs explode into darkness as a towering hockey mask advances.*"
        ),
        stalkDialogues = listOf(
            "*Shattered glass — Lake Reaper just smashed the corridor lights!*",
            "*He heard your sprint footsteps from across the house...*"
        ),
        doorSiegeDialogues = listOf(
            "*MACHETE CHOPS SPLINTER THE LOCKED DOOR!*",
            "*LAKE REAPER IS BREAKING DOWN THE WALL!*"
        ),
        attackDialogues = listOf("*LAKE REAPER'S MACHETE STRIKES IN PITCH DARKNESS!*"),
        dossierSummary = "Unstoppable juggernaut who smashes nearby room lights into pitch darkness and relentlessly tracks any sprint noise across the entire building.",
        ambushBehavior = "Plunges rooms into sudden blackouts, shrugs off STROBE, and zeroes in on sprinting players.",
        survivalTip = "Crouch-walk quietly instead of sprinting near him! Keep Night Vision and spare batteries ready.",
        threatRating = 5
    ),
    ANNABELLE(
        id = 10,
        displayName = "PORCELAIN WATCHER",
        epithet = "Don't Look Away Cursed Doll",
        weapon = "Demonic Possession",
        portraitRes = R.drawable.killer_portrait_10,
        spriteRes = R.drawable.killer_sprite_10,
        baseSpeed = 1.90f,
        chaseSpeed = 4.10f,
        detectionRange = 12.4f,
        doorBreakPower = 20f,
        heightScale = 1.24f,
        widthScale = 0.94f,
        strobeVulnerable = true,
        canIllusionDecoy = true,
        causesBlackout = false,
        voicePitch = 1.62f,
        voiceRate = 0.88f,
        speakAloud = true,
        spotDialogues = listOf(
            "*A porcelain doll sits staring unblinkingly... DO NOT LOOK AWAY.*",
            "Miss me? Don't turn your back on me..."
        ),
        stalkDialogues = listOf(
            "*Creepy music box chimes — she moved closer the moment you looked away!*",
            "I'm right behind you now..."
        ),
        doorSiegeDialogues = listOf(
            "*Fingernails scratch softly along the bottom of the door...*",
            "Let the Watcher inside..."
        ),
        attackDialogues = listOf("*PORCELAIN WATCHER LUNGES AT YOUR BODYCAM!*"),
        dossierSummary = "Cursed porcelain doll governed by the 'Don't Look Away' rule — freezes while watched, but teleports closer every single time you turn your camera away.",
        ambushBehavior = "Freezes dead still when in your flashlight/camera view, then teleports closer behind you the instant you look away!",
        survivalTip = "Back out of rooms while keeping your eyes glued on her, then shut & lock the door between you!",
        threatRating = 5
    ),
    SANTA_MIME(
        id = 11,
        displayName = "CRIMSON KRINGLE",
        epithet = "Silent Night Chainsaw Mime",
        weapon = "Bloodied Chainsaw & Horn",
        portraitRes = R.drawable.killer_portrait_11,
        spriteRes = 0,
        baseSpeed = 1.94f,
        chaseSpeed = 3.88f,
        detectionRange = 13.0f,
        doorBreakPower = 31f,
        heightScale = 2.18f,
        widthScale = 1.46f,
        strobeVulnerable = true,
        canIllusionDecoy = false,
        causesBlackout = true,
        voicePitch = 0.50f,
        voiceRate = 0.72f,
        speakAloud = false,
        spotDialogues = listOf(
            "*SQUEAK-HONK!* Crimson Kringle grins through the snow-dusted doorway!",
            "*A chainsaw starter cord rips loudly across the motel corridor!*",
            "*Crimson Kringle wipes red snow off his pale mime cheek...*"
        ),
        stalkDialogues = listOf(
            "*Jingle bells drag across wet motel tiles... he's peeking through a door crack.*",
            "*Motel Christmas bulbs snap dark — someone just cut the breaker!*"
        ),
        doorSiegeDialogues = listOf(
            "*CHAINSAW TEETH CHEW THROUGH THE MOTEL DOORFRAME!*",
            "*Crimson Kringle waves mockingly before revving the saw!*"
        ),
        attackDialogues = listOf("*CRIMSON KRINGLE LUNGES WITH A ROARING CHAINSAW!*"),
        dossierSummary = "Holiday variant of the silent harlequin in a soaked crimson winter coat. Peeks through cracked motel & bathroom doors, cuts the lights, and ambushes at full chainsaw sprint.",
        ambushBehavior = "Peeks silently through door cracks, blacks out Christmas lights, then revs his chainsaw into a relentless corridor charge.",
        survivalTip = "Listen for jingle-bell scrapes and flickering bulbs — lock motel doors early and fire a Stun Flare when he revs!",
        threatRating = 5
    ),
    OLD_MARTHA(
        id = 12,
        displayName = "OLD MARTHA",
        epithet = "Hollow-Eyed Nightgown Granny",
        weapon = "Rusted Fireplace Poker",
        portraitRes = R.drawable.killer_portrait_12,
        spriteRes = 0,
        baseSpeed = 1.80f,
        chaseSpeed = 3.96f,
        detectionRange = 12.8f,
        doorBreakPower = 26f,
        heightScale = 1.98f,
        widthScale = 1.24f,
        strobeVulnerable = true,
        canIllusionDecoy = false,
        causesBlackout = true,
        voicePitch = 1.22f,
        voiceRate = 0.72f,
        speakAloud = true,
        spotDialogues = listOf(
            "*An old woman hums softly facing the wall... DO NOT TOUCH THE KEY!*",
            "I hear you creeping through my parlor, dearie..."
        ),
        stalkDialogues = listOf(
            "*Creaking floorboards & a raspy lullaby right behind the doorframe...*",
            "Wait till you turn your back..."
        ),
        doorSiegeDialogues = listOf(
            "*A rusted poker slams hard against the cracked farmhouse door!*",
            "Open up, grandchild! Granny just wants to look at you!"
        ),
        attackDialogues = listOf("*OLD MARTHA SHRIEKS AND LUNGES AT YOUR CAMERA!*"),
        dossierSummary = "A chilling American farmhouse apparition in a faded nightgown and frayed shawl. Stands dead still facing the wall humming softly beside hanging keys — the instant you grab the key or look away, she snaps awake into a screaming sprint!",
        ambushBehavior = "Freezes facing walls or doors humming quietly. Grabbing a key or turning your back triggers a sudden screaming lunge followed by a vanish cooldown.",
        survivalTip = "Peek carefully before grabbing keys near her! Slam doors behind you or weave past her through strobe-lit hallways.",
        threatRating = 5
    )
}

enum class CorridorTheme(
    val title: String,
    val fogR: Float,
    val fogG: Float,
    val fogB: Float,
    val fogDensity: Float,
    val lightR: Float,
    val lightG: Float,
    val lightB: Float,
    val ambientBoost: Float,
    val isOutdoor: Boolean = false,
    val hasRain: Boolean = false
) {
    NIGHTMARE_FARMHOUSE(
        title = "Blackwood Hollow Farmhouse",
        fogR = 0.032f, fogG = 0.028f, fogB = 0.030f, fogDensity = 0.096f,
        lightR = 1.0f, lightG = 0.72f, lightB = 0.46f, ambientBoost = 0.19f
    ),
    HIGH_SCHOOL(
        title = "Blackwood High School",
        fogR = 0.048f, fogG = 0.044f, fogB = 0.038f, fogDensity = 0.088f,
        lightR = 0.96f, lightG = 0.84f, lightB = 0.58f, ambientBoost = 0.22f
    ),
    CEMETERY(
        title = "Blackwood Cemetery",
        fogR = 0.038f, fogG = 0.052f, fogB = 0.082f, fogDensity = 0.094f,
        lightR = 0.70f, lightG = 0.82f, lightB = 1.0f, ambientBoost = 0.22f,
        isOutdoor = true, hasRain = false
    ),
    ABANDONED_CHURCH(
        title = "St. Jude's Abandoned Church",
        fogR = 0.054f, fogG = 0.034f, fogB = 0.028f, fogDensity = 0.092f,
        lightR = 1.0f, lightG = 0.64f, lightB = 0.34f, ambientBoost = 0.21f
    ),
    ABANDONED_HOSPITAL(
        title = "Blackwood General Hospital",
        fogR = 0.030f, fogG = 0.048f, fogB = 0.058f, fogDensity = 0.090f,
        lightR = 0.72f, lightG = 0.92f, lightB = 0.94f, ambientBoost = 0.21f
    ),
    HAUNTED_MANSION(
        title = "Blackwood Estate Mansion",
        fogR = 0.048f, fogG = 0.030f, fogB = 0.032f, fogDensity = 0.092f,
        lightR = 1.0f, lightG = 0.70f, lightB = 0.46f, ambientBoost = 0.21f
    ),
    BLACKWOOD_FOREST(
        title = "Blackwood Forest & Cabin",
        fogR = 0.028f, fogG = 0.042f, fogB = 0.062f, fogDensity = 0.096f,
        lightR = 0.76f, lightG = 0.86f, lightB = 1.0f, ambientBoost = 0.22f,
        isOutdoor = true, hasRain = true
    ),
    UNDERGROUND_CRYPT(
        title = "Blackwood Underground Crypt",
        fogR = 0.064f, fogG = 0.020f, fogB = 0.026f, fogDensity = 0.096f,
        lightR = 1.0f, lightG = 0.44f, lightB = 0.36f, ambientBoost = 0.20f
    ),
    COASTAL_ESTATE_PARTY(
        title = "Blackwood Coast Estate",
        fogR = 0.024f, fogG = 0.034f, fogB = 0.052f, fogDensity = 0.090f,
        lightR = 1.0f, lightG = 0.66f, lightB = 0.42f, ambientBoost = 0.20f,
        isOutdoor = true, hasRain = false
    ),
    FOGGY_LIGHTHOUSE(
        title = "Blackwood Foggy Lighthouse",
        fogR = 0.022f, fogG = 0.050f, fogB = 0.068f, fogDensity = 0.092f,
        lightR = 0.48f, lightG = 0.90f, lightB = 1.0f, ambientBoost = 0.20f,
        isOutdoor = true, hasRain = false
    ),
    COASTAL_DOCKYARD(
        title = "Blackwood Extraction Pier",
        fogR = 0.024f, fogG = 0.036f, fogB = 0.056f, fogDensity = 0.092f,
        lightR = 0.88f, lightG = 0.70f, lightB = 0.56f, ambientBoost = 0.20f,
        isOutdoor = true, hasRain = true
    ),
    TERRIFIER_HOUSE(
        title = "Crimson Blood Stairwell",
        fogR = 0.040f, fogG = 0.020f, fogB = 0.024f, fogDensity = 0.094f,
        lightR = 1.0f, lightG = 0.56f, lightB = 0.40f, ambientBoost = 0.20f
    ),
    COSTUME_SHOP(
        title = "USA Halloween Costume Shop",
        fogR = 0.030f, fogG = 0.018f, fogB = 0.022f, fogDensity = 0.096f,
        lightR = 1.0f, lightG = 0.58f, lightB = 0.30f, ambientBoost = 0.19f
    ),
    SILENT_NIGHT_MOTEL(
        title = "Silent Night Highway Motel",
        fogR = 0.020f, fogG = 0.030f, fogB = 0.050f, fogDensity = 0.094f,
        lightR = 0.96f, lightG = 0.38f, lightB = 0.44f, ambientBoost = 0.19f,
        isOutdoor = false, hasRain = true
    ),
    DERRY_RAINSTORM(
        title = "Blackwood Rainstorm Street & Drain",
        fogR = 0.016f, fogG = 0.024f, fogB = 0.038f, fogDensity = 0.100f,
        lightR = 0.72f, lightG = 0.84f, lightB = 1.0f, ambientBoost = 0.18f,
        isOutdoor = true, hasRain = true
    ),
    NIGHT_SHIFT_HOSPITAL(
        title = "USA Night Shift Hospital",
        fogR = 0.020f, fogG = 0.034f, fogB = 0.034f, fogDensity = 0.096f,
        lightR = 0.68f, lightG = 0.94f, lightB = 0.82f, ambientBoost = 0.18f
    ),
    USA_CROSSOVER_CORRIDOR(
        title = "USA Crossover: Motel • Subway • Mall",
        fogR = 0.028f, fogG = 0.018f, fogB = 0.032f, fogDensity = 0.094f,
        lightR = 1.0f, lightG = 0.62f, lightB = 0.50f, ambientBoost = 0.19f
    ),
    SUBURBAN_HADDONFIELD(
        title = "Suburban House & Porch",
        fogR = 0.020f, fogG = 0.026f, fogB = 0.042f, fogDensity = 0.092f,
        lightR = 0.90f, lightG = 0.72f, lightB = 0.54f, ambientBoost = 0.19f,
        isOutdoor = false, hasRain = false
    ),
    LAKESIDE_CAMP(
        title = "Blackwood Lakeside Summer Camp",
        fogR = 0.016f, fogG = 0.030f, fogB = 0.042f, fogDensity = 0.096f,
        lightR = 0.66f, lightG = 0.84f, lightB = 0.94f, ambientBoost = 0.18f,
        isOutdoor = true, hasRain = true
    ),
    NIGHTMARE_BOILER_SCHOOL(
        title = "Abandoned School & Boiler Tunnel",
        fogR = 0.046f, fogG = 0.022f, fogB = 0.020f, fogDensity = 0.096f,
        lightR = 1.0f, lightG = 0.50f, lightB = 0.28f, ambientBoost = 0.19f
    ),
    TOY_STORE_HOUSE(
        title = "Toy Store & Suburban Home",
        fogR = 0.030f, fogG = 0.022f, fogB = 0.034f, fogDensity = 0.092f,
        lightR = 0.94f, lightG = 0.68f, lightB = 0.48f, ambientBoost = 0.19f
    ),
    SEWER_NEIGHBORHOOD(
        title = "Blackwood Sewer & Flooded Drain",
        fogR = 0.016f, fogG = 0.026f, fogB = 0.024f, fogDensity = 0.100f,
        lightR = 0.68f, lightG = 0.82f, lightB = 0.66f, ambientBoost = 0.18f,
        isOutdoor = false, hasRain = true
    ),
    ABANDONED_CIRCUS(
        title = "Abandoned American Carnival",
        fogR = 0.038f, fogG = 0.016f, fogB = 0.034f, fogDensity = 0.096f,
        lightR = 1.0f, lightG = 0.48f, lightB = 0.66f, ambientBoost = 0.19f,
        isOutdoor = true, hasRain = false
    ),
    BLACKWOOD_FACILITY_MANSION(
        title = "Underground Facility & Final Mansion",
        fogR = 0.026f, fogG = 0.016f, fogB = 0.026f, fogDensity = 0.094f,
        lightR = 0.90f, lightG = 0.46f, lightB = 0.42f, ambientBoost = 0.18f
    );

    val isCoastal: Boolean
        get() = this == COASTAL_ESTATE_PARTY || this == FOGGY_LIGHTHOUSE || this == COASTAL_DOCKYARD
}

data class GridPos(val x: Int, val z: Int)

data class FloorGridPos(
    val floorIndex: Int,
    val x: Int,
    val z: Int
) {
    val gridPos: GridPos get() = GridPos(x, z)
}

data class FloorLayer(
    val floorIndex: Int,
    val label: String,
    val baseY: Float,
    val gridRows: List<String>,
    val roomZones: List<RoomZone>
)

data class RoomZone(
    val name: String,
    val minX: Int,
    val maxX: Int,
    val minZ: Int,
    val maxZ: Int
)

data class LevelConfig(
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val locationBanner: String,
    val theme: CorridorTheme,
    val primaryKiller: KillerType,
    val killers: List<KillerType>,
    val objectiveItemName: String,
    val gridRows: List<String>,
    val roomZones: List<RoomZone>,
    val documents: List<LoreDocument>,
    val briefing: String,
    val difficultyLabel: String,
    val floors: List<FloorLayer> = emptyList(),
    val episodeNumber: Int? = null,
    val nextEpisodeNumber: Int? = null,
    val endingSummary: String = "",
    val nextEpisodeTeaser: String = ""
) {
    val width: Int get() = gridRows.first().length
    val height: Int get() = gridRows.size

    val effectiveFloors: List<FloorLayer>
        get() = if (floors.isNotEmpty()) floors else listOf(FloorLayer(0, "1F", 0f, gridRows, roomZones))

    val isMultiFloor: Boolean
        get() = effectiveFloors.size > 1

    fun roomNameAt(gx: Int, gz: Int, floorIndex: Int = 0): String {
        val layer = effectiveFloors.firstOrNull { it.floorIndex == floorIndex } ?: effectiveFloors.first()
        return layer.roomZones.firstOrNull {
            gx in it.minX..it.maxX && gz in it.minZ..it.maxZ
        }?.name ?: "${layer.label} • ${theme.title.uppercase()}"
    }
}

data class GameSettings(
    val lookSensitivity: Float = 1.05f,
    val brightnessBoost: Float = 1.15f,
    val soundEnabled: Boolean = true,
    val sfxVolume: Float = 0.90f,
    val musicVolume: Float = 0.72f,
    val voiceDialogueEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showMinimapHint: Boolean = true,
    val vhsCameraOverlay: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val controlScale: Float = 1.0f,
    val selectedMode: GameMode = GameMode.STORY,
    val selectedDifficulty: Difficulty = Difficulty.NORMAL,
    val protagonistGender: ProtagonistGender = ProtagonistGender.FEMALE,
    val protagonistOutfit: ProtagonistOutfit = ProtagonistOutfit.PRESS_JACKET,
    val tutorialSeen: Boolean = false,
    val customKillerRoster: Set<KillerType> = setOf(
        KillerType.SAW_MIME,
        KillerType.RED_CLOWN,
        KillerType.HOLLOW_MASK
    ),
    val screenOrientation: ScreenOrientationMode = ScreenOrientationMode.AUTO,
    val showSubtitles: Boolean = true,
    val creatorMode: Boolean = false,
    val oneHitJumpscare: Boolean = false
)

data class LevelRecord(
    val completed: Boolean = false,
    val truthEndingUnlocked: Boolean = false,
    val bestTimeSeconds: Int? = null
)

data class PlayerProgressState(
    val levelRecords: Map<Int, LevelRecord> = emptyMap(),
    val collectedDocIds: Set<String> = emptySet(),
    val unlockedAchievements: Set<AchievementId> = emptySet(),
    val bestSurvivalSeconds: Int = 0,
    val bestSurvivalScore: Int = 0
) {
    val chaptersClearedCount: Int get() = levelRecords.values.count { it.completed }
    val truthEndingsCount: Int get() = levelRecords.values.count { it.truthEndingUnlocked }
    val totalXp: Int
        get() = (chaptersClearedCount * 250) +
            (truthEndingsCount * 150) +
            (collectedDocIds.size * 40) +
            (unlockedAchievements.size * 120) +
            (bestSurvivalScore / 10)
    val hunterRank: String
        get() = when {
            totalXp >= 4500 -> "LEGEND"
            totalXp >= 2500 -> "HUNTER"
            totalXp >= 1200 -> "SURVIVOR"
            totalXp >= 400 -> "TRACKER"
            else -> "ROOKIE"
        }
}

enum class KillerAiState {
    IDLE,
    CREEPY_IDLE,
    SUSPICIOUS,
    PATROL,
    OBSERVE,
    AMBUSH_WAIT,
    INVESTIGATE_SOUND,
    SEARCH,
    STALK,
    APPROACH,
    CHASE,
    DOOR_SIEGE,
    ATTACK,
    RECOVER,
    RETREAT,
    RETURN_TO_PATROL,
    STUNNED
}

enum class HideSpotType {
    NONE,
    LOCKER,
    UNDER_TABLE
}

enum class InteractionPromptType {
    NONE,
    PICKUP_ITEM,
    PICKUP_DOCUMENT,
    PICKUP_MEDKIT,
    PICKUP_BATTERY,
    ENTER_LOCKER,
    LEAVE_LOCKER,
    HIDE_UNDER_TABLE,
    LEAVE_TABLE,
    DOOR_INTERACT,
    FLIP_BREAKER,
    USE_CCTV,
    UNLOCK_EXIT,
    EXIT_LOCKED
}

data class HudSnapshot(
    val levelNumber: Int = 1,
    val levelTitle: String = "",
    val gameMode: GameMode = GameMode.STORY,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val currentRoomName: String = "ENTRANCE HALL",
    val objectiveItemName: String = "BRASS KEY",
    val itemsCollected: Int = 0,
    val itemsTotal: Int = 5,
    val docsCollected: Int = 0,
    val docsTotal: Int = 2,
    val health: Int = 3,
    val maxHealth: Int = 3,
    val stamina: Float = 1f,
    val isCrouching: Boolean = false,
    val isJumping: Boolean = false,
    val peekAmount: Float = 0f,
    val holdingBreath: Boolean = false,
    val breathLevel: Float = 1f,
    val flashlightOn: Boolean = true,
    val nightVisionOn: Boolean = false,
    val battery: Float = 1f,
    val strobeCooldown: Float = 0f,
    val medkitsHeld: Int = 1,
    val flaresHeld: Int = 2,
    val isHiding: Boolean = false,
    val hideSpotType: HideSpotType = HideSpotType.NONE,
    val dreadLevel: Float = 0f,
    val emfGlitchLevel: Float = 0f,
    val nightmareRedFactor: Float = 0f,
    val nightmarePurpleFactor: Float = 0f,
    val isBeingChased: Boolean = false,
    val nearestKillerDistance: Float = 99f,
    val nearestKillerAngleDelta: Float = 0f,
    val exitAngleDelta: Float = 0f,
    val nearbyDoorExists: Boolean = false,
    val nearbyDoorOpen: Boolean = false,
    val nearbyDoorLocked: Boolean = false,
    val nearbyDoorBarricaded: Boolean = false,
    val nearbyDoorBroken: Boolean = false,
    val nearbyDoorDurability: Int = 100,
    val barricadePlanks: Int = 3,
    val barricadeCooldown: Float = 0f,
    val doorSiegeActive: Boolean = false,
    val doorSiegeWarning: String? = null,
    val interactionPrompt: InteractionPromptType = InteractionPromptType.NONE,
    val promptLabel: String = "",
    val statusBanner: String? = null,
    val killerSubtitleSpeaker: String? = null,
    val killerSubtitleText: String? = null,
    val activeDocument: LoreDocument? = null,
    val elapsedSeconds: Int = 0,
    val bodycamTimeString: String = "02:00:00 AM",
    val smoothTimeSec: Float = 0f,
    val survivalScore: Int = 0,
    val activeKillerCount: Int = 1,
    val jumpscareActive: Boolean = false,
    val jumpscareKiller: KillerType? = null,
    val hurtFlashAlpha: Float = 0f,
    val strobeFlashAlpha: Float = 0f,
    val thunderFlashAlpha: Float = 0f,
    val blackoutFactor: Float = 0f,
    val handMoveBob: Float = 0f,
    val handSprintTilt: Float = 0f,
    val handInteractPulse: Float = 0f,
    val handTurnSway: Float = 0f,
    val escaped: Boolean = false,
    val endingType: EscapeEndingType = EscapeEndingType.STANDARD_ESCAPE,
    val died: Boolean = false,
    val playerGridX: Int = 1,
    val playerGridZ: Int = 1,
    val playerYaw: Float = 0f,
    val exitGridPos: GridPos = GridPos(1, 1),
    val remainingItemPositions: List<GridPos> = emptyList(),
    val documentPositions: List<GridPos> = emptyList(),
    val medkitPositions: List<GridPos> = emptyList(),
    val batteryPositions: List<GridPos> = emptyList(),
    val lockerPositions: List<GridPos> = emptyList(),
    val underTablePositions: List<GridPos> = emptyList(),
    val doorPositions: List<GridPos> = emptyList(),
    val closeCalls: Int = 0,
    val doorsSurvivedCount: Int = 0,
    val cameraMode: CameraMode = CameraMode.FIRST_PERSON,
    val equippedTool: EquippedTool = EquippedTool.FLASHLIGHT,
    val flareAmmo: Int = 4,
    val decoyBottles: Int = 3,
    val binocularsActive: Boolean = false,
    val equipmentWheelOpen: Boolean = false,
    val waypointLabel: String = "",
    val waypointDistanceMeters: Int = 0,
    val waypointScreenX: Float = 0.5f,
    val waypointVisibleInFront: Boolean = false,
    val tealMistFactor: Float = 0f,
    val partyTriggered: Boolean = true,
    val beaconActivated: Boolean = false,
    val activeZoneName: String = "",
    val binocularsTargetInfo: String? = null,
    val flareFlashAlpha: Float = 0f,
    val coastalMode: Boolean = false,
    val currentFloorIndex: Int = 0,
    val currentFloorLabel: String = "1F",
    val isMultiFloor: Boolean = false,
    val activeFloorGrid: List<String> = emptyList(),
    val stairUpPositions: List<GridPos> = emptyList(),
    val stairDownPositions: List<GridPos> = emptyList(),
    val jumpscareProgress: Float = 0f,
    val canOpenCctv: Boolean = false,
    val cctvOpen: Boolean = false,
    val cctvFeedIndex: Int = 0,
    val cctvFeedNames: List<String> = emptyList(),
    val cctvAnomalyFeedIndex: Int = -1,
    val cctvAnomalyMessage: String = "",
    val stormDrainNearby: Boolean = false,
    val shotgunAmmo: Int = 2,
    val taserCharges: Int = 3,
    val taserFlashAlpha: Float = 0f,
    val shooterMode: Boolean = false,
    val killsCount: Int = 0,
    val killsTarget: Int = 0,
    val hitMarkerAlpha: Float = 0f,
    val activeKillerHpRatio: Float = 0f,
    val ambushCooldownActive: Boolean = false,
    val nearestKillerName: String = "",
    val nearestKillerDistanceMeters: Int = 0,
    val drainBoatActive: Boolean = false,
    val drainBoatProgress: Float = 0f,
    val drainBoatDangerEyesRed: Boolean = false,
    val oneHitJumpscareActive: Boolean = true,
    val waypointAngleDelta: Float = 0f
)
