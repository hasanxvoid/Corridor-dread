package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.data.CorridorTheme
import kotlin.random.Random

/**
 * Generates crisp, well-lit, realistic American horror environment textures for all 7 Blackwood, Ohio
 * locations, physical hinged/barricaded/damaged doors, hideable desks, breakers, lore documents,
 * rain/dust particles, hanging lamps, and ground contact shadows.
 */
object ProceduralTextures {

    private const val TEX_SIZE = 256

    fun createWallTexture(theme: CorridorTheme): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(theme.ordinal * 9173 + 17)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (theme) {
            CorridorTheme.NIGHTMARE_FARMHOUSE -> {
                // Peeling dirty American farmhouse plaster + moldy concrete basement wainscoting + bloody handprint smears
                c.drawColor(Color.rgb(112, 104, 92))
                drawBrickPattern(c, 64, 32, Color.rgb(66, 62, 56), rng)
                // Peeling wallpaper strips
                repeat(7) {
                    val px = rng.nextFloat() * 220f
                    val pw = 18f + rng.nextFloat() * 28f
                    paint.color = Color.argb(120, 74, 68, 58)
                    c.drawRect(px, 16f, px + pw, 152f, paint)
                }
                // Damp concrete lower wall
                paint.color = Color.rgb(68, 66, 64)
                c.drawRect(0f, 148f, 256f, 256f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(145, 118, 12, 18), 14)
                // Bloody handprint smudge near doorway height
                paint.color = Color.argb(155, 132, 14, 18)
                c.drawCircle(186f, 116f, 14f, paint)
                for (fi in -2..2) {
                    c.drawLine(186f + fi * 5f, 108f, 186f + fi * 6.5f, 88f + kotlin.math.abs(fi) * 4f, paint.apply { strokeWidth = 4.2f })
                }
            }
            CorridorTheme.HIGH_SCHOOL -> {
                // Blackwood High School cinderblock upper wall + vintage green-gray lockers & tiled lower half
                c.drawColor(Color.rgb(132, 128, 114))
                drawBrickPattern(c, 64, 28, Color.rgb(74, 72, 66), rng)
                // School hallway locker strip / wainscoting
                paint.color = Color.rgb(74, 88, 96)
                c.drawRect(0f, 128f, 256f, 256f, paint)
                paint.color = Color.rgb(44, 54, 60)
                paint.strokeWidth = 3f
                for (x in 0 until TEX_SIZE step 42) {
                    c.drawLine(x.toFloat(), 128f, x.toFloat(), 240f, paint)
                    // Locker vent slats
                    for (vy in 144..166 step 7) {
                        c.drawRect((x + 8).toFloat(), vy.toFloat(), (x + 34).toFloat(), (vy + 3).toFloat(), paint)
                    }
                }
                // Yellow school hallway stripe
                paint.color = Color.rgb(176, 138, 48)
                c.drawRect(0f, 120f, 256f, 128f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(120, 115, 16, 20), 9)
            }
            CorridorTheme.CEMETERY -> {
                // Blackwood Cemetery weathered stone mausoleum wall & wrought-iron fence bars
                c.drawColor(Color.rgb(78, 86, 98))
                drawBrickPattern(c, 64, 32, Color.rgb(38, 44, 52), rng)
                // Wrought iron fence spears along upper half
                paint.color = Color.rgb(26, 30, 36)
                for (x in 12 until TEX_SIZE step 28) {
                    c.drawRect(x.toFloat(), 0f, (x + 6).toFloat(), 148f, paint)
                }
                c.drawRect(0f, 44f, 256f, 52f, paint)
                c.drawRect(0f, 142f, 256f, 154f, paint)
                // Mossy stone base
                drawBloodAndGrimeDrips(c, rng, Color.argb(95, 38, 66, 44), 16)
            }
            CorridorTheme.ABANDONED_CHURCH -> {
                // St. Jude's stone nave wall with gothic stained-glass window arch!
                c.drawColor(Color.rgb(104, 92, 82))
                drawBrickPattern(c, 64, 32, Color.rgb(52, 44, 38), rng)
                // Gothic stained-glass window inset
                paint.color = Color.rgb(36, 28, 24)
                c.drawRoundRect(74f, 24f, 182f, 166f, 54f, 54f, paint)
                paint.shader = LinearGradient(
                    78f, 30f, 178f, 160f,
                    intArrayOf(Color.rgb(172, 44, 54), Color.rgb(198, 136, 44), Color.rgb(54, 92, 148)),
                    null, Shader.TileMode.CLAMP
                )
                c.drawRoundRect(82f, 32f, 174f, 158f, 46f, 46f, paint)
                paint.shader = null
                // Window mullions
                paint.color = Color.rgb(28, 22, 20)
                c.drawRect(125f, 32f, 131f, 158f, paint)
                c.drawRect(82f, 92f, 174f, 98f, paint)
                drawHouseWainscotPanels(c, Color.rgb(42, 28, 20), Color.rgb(86, 62, 44))
            }
            CorridorTheme.ABANDONED_HOSPITAL -> {
                // Clinical Blackwood General Hospital ward walls + green tile lower half + quarantine band
                c.drawColor(Color.rgb(130, 144, 146))
                paint.color = Color.rgb(86, 112, 116)
                c.drawRect(0f, TEX_SIZE * 0.50f, 256f, 256f, paint)
                drawTileGrid(c, 32, Color.rgb(52, 68, 72), rng, 12, startY = TEX_SIZE / 2)
                paint.color = Color.rgb(148, 34, 42)
                c.drawRect(0f, TEX_SIZE * 0.47f, 256f, TEX_SIZE * 0.51f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(115, 118, 16, 22), 10)
            }
            CorridorTheme.HAUNTED_MANSION -> {
                // Blackwood Estate crimson damask wallpaper + oak wainscot + haunted portrait frame
                c.drawColor(Color.rgb(112, 54, 62))
                paint.color = Color.argb(72, 152, 80, 88)
                for (x in 0 until TEX_SIZE step 32) {
                    c.drawRect(x.toFloat(), 0f, (x + 12).toFloat(), 158f, paint)
                }
                paint.color = Color.rgb(68, 48, 42)
                c.drawRect(0f, 158f, 256f, 256f, paint)
                drawHouseWainscotPanels(c, Color.rgb(36, 24, 20), Color.rgb(98, 72, 58))
                drawFramedWallPicture(c, Color.rgb(112, 88, 46))
                drawBloodAndGrimeDrips(c, rng, Color.argb(95, 42, 10, 16), 9)
            }
            CorridorTheme.BLACKWOOD_FOREST -> {
                // Dense wet pine tree trunks & dark forest foliage barrier
                c.drawColor(Color.rgb(34, 48, 42))
                for (tx in listOf(12f, 66f, 128f, 186f, 228f)) {
                    val tw = 28f + rng.nextFloat() * 14f
                    paint.shader = LinearGradient(
                        tx, 0f, tx + tw, 0f,
                        Color.rgb(44, 34, 26), Color.rgb(84, 64, 48), Shader.TileMode.CLAMP
                    )
                    c.drawRect(tx, 0f, tx + tw, 256f, paint)
                    paint.shader = null
                    // Bark grooves
                    paint.color = Color.rgb(28, 22, 16)
                    c.drawLine(tx + tw * 0.35f, 0f, tx + tw * 0.35f, 256f, paint)
                    c.drawLine(tx + tw * 0.7f, 0f, tx + tw * 0.7f, 256f, paint)
                }
                // Dark pine branches along top
                paint.color = Color.rgb(24, 46, 34)
                c.drawRect(0f, 0f, 256f, 44f, paint)
            }
            CorridorTheme.UNDERGROUND_CRYPT -> {
                // Ancient damp stone catacombs with crimson ritual trails
                c.drawColor(Color.rgb(96, 66, 68))
                drawBrickPattern(c, 64, 32, Color.rgb(42, 24, 26), rng)
                drawBloodAndGrimeDrips(c, rng, Color.argb(150, 142, 14, 22), 20)
            }
            CorridorTheme.COASTAL_ESTATE_PARTY -> {
                // Dark foggy coastal estate stone wall, tall wet coastal grass & flickering party string bulbs
                c.drawColor(Color.rgb(48, 56, 62))
                drawBrickPattern(c, 64, 32, Color.rgb(24, 28, 34), rng)
                // Tall wet coastal grass silhouettes along base
                paint.color = Color.rgb(24, 42, 34)
                for (gx in 0 until TEX_SIZE step 10) {
                    val gh = 42f + rng.nextFloat() * 44f
                    c.drawRect(gx.toFloat(), 256f - gh, (gx + 5).toFloat(), 256f, paint)
                }
                // Warm eerie coastal party string lights draped across upper wall
                paint.color = Color.rgb(22, 24, 28)
                paint.strokeWidth = 3f
                c.drawLine(0f, 32f, 256f, 44f, paint)
                val bulbColors = intArrayOf(
                    Color.rgb(255, 168, 64), Color.rgb(255, 76, 92),
                    Color.rgb(88, 220, 232), Color.rgb(255, 198, 92)
                )
                for (i in 0 until 5) {
                    val bx = 26f + i * 52f
                    val by = 36f + (i % 2) * 8f
                    paint.color = bulbColors[i % bulbColors.size]
                    c.drawCircle(bx, by, 7f, paint)
                }
                drawBloodAndGrimeDrips(c, rng, Color.argb(105, 118, 16, 22), 8)
            }
            CorridorTheme.FOGGY_LIGHTHOUSE -> {
                // Iconic black-and-white coastal lighthouse masonry + weathered coastal graffiti tags
                c.drawColor(Color.rgb(168, 174, 176))
                paint.color = Color.rgb(34, 40, 46)
                c.drawRect(0f, 64f, 256f, 134f, paint)
                c.drawRect(0f, 196f, 256f, 256f, paint)
                drawBrickPattern(c, 64, 32, Color.rgb(48, 54, 58), rng)
                // Gritty coastal graffiti tags on concrete masonry
                paint.color = Color.argb(185, 52, 232, 224)
                paint.textSize = 26f
                paint.isFakeBoldText = true
                c.drawText("NO EXIT", 22f, 112f, paint)
                paint.color = Color.argb(175, 212, 36, 48)
                paint.textSize = 20f
                c.drawText("STAY OUT", 118f, 178f, paint)
                // Salt spray & moss streaks
                drawBloodAndGrimeDrips(c, rng, Color.argb(95, 36, 86, 84), 14)
            }
            CorridorTheme.COASTAL_DOCKYARD -> {
                // Abandoned coastal boathouse timber + corrugated steel + yellow pier hazard band
                c.drawColor(Color.rgb(58, 64, 72))
                for (x in 0 until TEX_SIZE step 24) {
                    paint.color = if ((x / 24) % 2 == 0) Color.rgb(66, 74, 82) else Color.rgb(46, 52, 60)
                    c.drawRect(x.toFloat(), 0f, (x + 22).toFloat(), 164f, paint)
                }
                paint.color = Color.rgb(62, 48, 38)
                c.drawRect(0f, 164f, 256f, 256f, paint)
                // Yellow/black pier hazard stripes
                paint.color = Color.rgb(212, 162, 34)
                c.drawRect(0f, 152f, 256f, 166f, paint)
                paint.color = Color.rgb(22, 24, 26)
                for (hx in 0 until TEX_SIZE step 32) {
                    c.drawRect(hx.toFloat(), 152f, (hx + 16).toFloat(), 166f, paint)
                }
                drawBloodAndGrimeDrips(c, rng, Color.argb(115, 110, 18, 22), 11)
            }
            CorridorTheme.TERRIFIER_HOUSE -> {
                // Haunted American multi-floor house & cellar: harlequin plaster, stained wood panels & bloody handprints
                c.drawColor(Color.rgb(92, 76, 70))
                drawBrickPattern(c, 64, 32, Color.rgb(48, 34, 34), rng)
                // Harlequin / faded carnival wallpaper trim along upper band
                for (x in 0 until TEX_SIZE step 32) {
                    paint.color = if ((x / 32) % 2 == 0) Color.argb(72, 26, 22, 26) else Color.argb(56, 128, 24, 30)
                    c.drawRect(x.toFloat(), 18f, (x + 28).toFloat(), 134f, paint)
                }
                paint.color = Color.rgb(52, 42, 38)
                c.drawRect(0f, 152f, 256f, 256f, paint)
                drawHouseWainscotPanels(c, Color.rgb(28, 18, 18), Color.rgb(84, 56, 46))
                drawBloodAndGrimeDrips(c, rng, Color.argb(175, 146, 12, 18), 18)
                // Bloody handprint smudge near stairwell banister height
                paint.color = Color.argb(170, 142, 14, 18)
                c.drawCircle(76f, 112f, 13f, paint)
                for (fi in -2..2) {
                    c.drawLine(76f + fi * 5f, 104f, 76f + fi * 6.5f, 84f + kotlin.math.abs(fi) * 4f, paint.apply { strokeWidth = 4.2f })
                }
            }
            CorridorTheme.COSTUME_SHOP -> {
                // Dimly lit USA Halloween Costume Shop: narrow black-and-orange prop shelves + neon OPEN/CLOSED window sign
                c.drawColor(Color.rgb(52, 42, 38))
                drawBrickPattern(c, 64, 32, Color.rgb(28, 22, 20), rng)
                // Dark metal retail costume racks & hanging mask silhouettes
                paint.color = Color.rgb(24, 22, 26)
                c.drawRect(14f, 52f, 242f, 228f, paint)
                paint.color = Color.rgb(44, 36, 32)
                for (sy in listOf(76f, 128f, 180f)) {
                    c.drawRect(14f, sy, 242f, sy + 7f, paint)
                }
                // Creepy hanging Halloween masks & prop skulls on shelves
                for (mx in listOf(44f, 98f, 156f, 208f)) {
                    paint.color = Color.rgb(188, 178, 166)
                    c.drawOval(mx - 12f, 88f, mx + 12f, 118f, paint)
                    paint.color = Color.rgb(24, 18, 20)
                    c.drawCircle(mx - 4f, 99f, 2.5f, paint)
                    c.drawCircle(mx + 4f, 99f, 2.5f, paint)
                }
                // Neon red/amber OPEN / CLOSED storefront sign strip
                paint.color = Color.argb(190, 255, 58, 42)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                c.drawRoundRect(58f, 18f, 198f, 48f, 6f, 6f, paint)
                paint.style = Paint.Style.FILL
                paint.textSize = 18f
                paint.isFakeBoldText = true
                paint.textAlign = Paint.Align.CENTER
                c.drawText("COSTUMES • OPEN", 128f, 39f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(140, 134, 12, 18), 10)
            }
            CorridorTheme.SILENT_NIGHT_MOTEL -> {
                // Snowy USA highway motel & dirty tiled restroom with flickering Christmas string bulbs
                c.drawColor(Color.rgb(86, 94, 96))
                paint.color = Color.rgb(66, 78, 78)
                c.drawRect(0f, 132f, 256f, 256f, paint)
                drawTileGrid(c, 32, Color.rgb(34, 42, 42), rng, 14, startY = 128)
                // Dirty cracked motel wood paneling on top
                for (x in 0 until TEX_SIZE step 24) {
                    paint.color = if ((x / 24) % 2 == 0) Color.rgb(68, 48, 36) else Color.rgb(54, 38, 28)
                    c.drawRect(x.toFloat(), 0f, (x + 22).toFloat(), 132f, paint)
                }
                // Tangled Christmas string lights (red, green, icy white)
                paint.color = Color.rgb(18, 24, 18)
                paint.strokeWidth = 2.5f
                c.drawLine(0f, 28f, 256f, 38f, paint)
                val xmas = intArrayOf(Color.rgb(255, 48, 52), Color.rgb(52, 235, 118), Color.rgb(255, 224, 148))
                for (i in 0 until 6) {
                    paint.color = xmas[i % xmas.size]
                    c.drawCircle(20f + i * 44f, 32f + (i % 2) * 8f, 6.5f, paint)
                }
                drawBloodAndGrimeDrips(c, rng, Color.argb(165, 142, 14, 18), 16)
            }
            CorridorTheme.DERRY_RAINSTORM -> {
                // Rain-soaked dark USA suburban fence, wet brick garden walls & storm-curb concrete
                c.drawColor(Color.rgb(42, 48, 56))
                drawBrickPattern(c, 64, 32, Color.rgb(22, 26, 32), rng)
                // Wet wooden suburban picket shadow trim
                paint.color = Color.rgb(30, 34, 40)
                for (px in 0 until TEX_SIZE step 22) {
                    c.drawRect(px.toFloat(), 96f, (px + 14).toFloat(), 256f, paint)
                }
                // Damp moss & rain runoff streaks
                drawBloodAndGrimeDrips(c, rng, Color.argb(105, 24, 38, 48), 18)
                drawBloodAndGrimeDrips(c, rng, Color.argb(95, 128, 18, 22), 6)
            }
            CorridorTheme.NIGHT_SHIFT_HOSPITAL -> {
                // Grimy abandoned USA Night Shift Hospital: scarred tile, red quarantine band, blood wall writing
                c.drawColor(Color.rgb(92, 108, 104))
                paint.color = Color.rgb(58, 76, 74)
                c.drawRect(0f, 124f, 256f, 256f, paint)
                drawTileGrid(c, 32, Color.rgb(28, 38, 38), rng, 14, startY = 124)
                paint.color = Color.rgb(156, 28, 34)
                c.drawRect(0f, 114f, 256f, 124f, paint)
                // Blood scrawl warning across upper plaster
                paint.color = Color.argb(180, 152, 16, 20)
                paint.textSize = 22f
                paint.isFakeBoldText = true
                paint.textAlign = Paint.Align.CENTER
                c.drawText("DON'T BLINK", 128f, 82f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(145, 124, 12, 18), 14)
            }
            CorridorTheme.USA_CROSSOVER_CORRIDOR -> {
                c.drawColor(Color.rgb(88, 86, 84))
                drawTileGrid(c, 32, Color.rgb(36, 36, 40), rng, 16, startY = 0)
                paint.color = Color.rgb(196, 42, 48)
                c.drawRect(0f, 98f, 256f, 114f, paint)
                paint.color = Color.rgb(44, 148, 212)
                c.drawRect(0f, 114f, 256f, 122f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(155, 134, 14, 20), 15)
            }
            CorridorTheme.SUBURBAN_HADDONFIELD -> {
                // American suburban house striped floral/peeling wallpaper + dark windowframe shadow
                c.drawColor(Color.rgb(74, 68, 62))
                for (x in 0 until TEX_SIZE step 32) {
                    paint.color = Color.argb(40, 46, 52, 60)
                    c.drawRect(x.toFloat(), 0f, (x + 12).toFloat(), 256f, paint)
                }
                paint.color = Color.rgb(38, 32, 28)
                c.drawRect(0f, 144f, 256f, 256f, paint) // wainscoting
                paint.color = Color.rgb(20, 26, 38)
                c.drawRect(84f, 44f, 172f, 122f, paint) // dark suburban window silhouette
                paint.color = Color.rgb(54, 46, 40)
                c.drawRect(126f, 44f, 130f, 122f, paint)
                c.drawRect(84f, 80f, 172f, 84f, paint)
            }
            CorridorTheme.LAKESIDE_CAMP -> {
                // Weathered lakeside camp timber planks + wet pine needles
                c.drawColor(Color.rgb(46, 38, 30))
                for (y in 0 until TEX_SIZE step 32) {
                    val d = rng.nextInt(-8, 10)
                    paint.color = Color.rgb(58 + d, 44 + d, 32 + d)
                    c.drawRect(0f, y.toFloat(), 256f, (y + 29).toFloat(), paint)
                    paint.color = Color.rgb(22, 18, 14)
                    c.drawRect(0f, (y + 29).toFloat(), 256f, (y + 32).toFloat(), paint)
                }
                drawBloodAndGrimeDrips(c, rng, Color.argb(125, 24, 38, 28), 16)
            }
            CorridorTheme.NIGHTMARE_BOILER_SCHOOL -> {
                // Scorched brick & rusted boiler pipes for Freddy's school nightmare
                c.drawColor(Color.rgb(66, 36, 30))
                drawBrickPattern(c, 64, 32, Color.rgb(32, 16, 14), rng)
                paint.color = Color.rgb(92, 46, 26)
                c.drawRect(0f, 34f, 256f, 52f, paint) // rusty boiler pipe
                drawBloodAndGrimeDrips(c, rng, Color.argb(145, 96, 16, 16), 14)
            }
            CorridorTheme.TOY_STORE_HOUSE -> {
                // Faded pastel toy store shelves + dirty striped wall decals
                c.drawColor(Color.rgb(86, 78, 72))
                paint.color = Color.rgb(122, 44, 48)
                c.drawRect(0f, 92f, 256f, 108f, paint)
                paint.color = Color.rgb(44, 78, 126)
                c.drawRect(0f, 108f, 256f, 122f, paint)
                paint.color = Color.rgb(50, 42, 36)
                c.drawRect(18f, 134f, 238f, 224f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(125, 118, 14, 18), 10)
            }
            CorridorTheme.SEWER_NEIGHBORHOOD -> {
                // Slime-stained sewer concrete blockwork & rust drain pipe
                c.drawColor(Color.rgb(48, 56, 50))
                drawBrickPattern(c, 64, 32, Color.rgb(24, 28, 24), rng)
                drawBloodAndGrimeDrips(c, rng, Color.argb(140, 26, 48, 32), 20)
            }
            CorridorTheme.ABANDONED_CIRCUS -> {
                // Faded crimson/cream carnival striped tent canvas with grime & blood
                for (x in 0 until TEX_SIZE step 42) {
                    paint.color = if ((x / 42) % 2 == 0) Color.rgb(104, 26, 30) else Color.rgb(122, 114, 96)
                    c.drawRect(x.toFloat(), 0f, (x + 42).toFloat(), 256f, paint)
                }
                drawBloodAndGrimeDrips(c, rng, Color.argb(150, 96, 12, 18), 16)
            }
            CorridorTheme.BLACKWOOD_FACILITY_MANSION -> {
                // Cold reinforced underground containment panels over dark wood molding
                c.drawColor(Color.rgb(52, 54, 62))
                drawTileGrid(c, 64, Color.rgb(24, 26, 32), rng, 12, startY = 0)
                paint.color = Color.rgb(132, 24, 28)
                c.drawRect(0f, 112f, 256f, 124f, paint)
                drawBloodAndGrimeDrips(c, rng, Color.argb(150, 128, 14, 20), 14)
            }
        }

        if (!theme.isOutdoor) {
            // Crisp interior crown molding & baseboard trim
            paint.color = Color.rgb(44, 34, 28)
            c.drawRect(0f, 0f, 256f, 14f, paint)
            c.drawRect(0f, 238f, 256f, 256f, paint)
            paint.color = Color.rgb(72, 56, 46)
            c.drawRect(0f, 14f, 256f, 18f, paint)
            c.drawRect(0f, 234f, 256f, 238f, paint)
        }

        paint.shader = LinearGradient(0f, 0f, 0f, 28f, Color.argb(80, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 256f, 28f, paint)
        paint.shader = LinearGradient(0f, 224f, 0f, 256f, Color.TRANSPARENT, Color.argb(105, 0, 0, 0), Shader.TileMode.CLAMP)
        c.drawRect(0f, 224f, 256f, 256f, paint)
        paint.shader = null

        addSurfaceNoise(bmp, rng, 11)
        return bmp
    }

    fun createFloorTexture(theme: CorridorTheme): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(theme.ordinal * 4411 + 3)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (theme) {
            CorridorTheme.NIGHTMARE_FARMHOUSE -> {
                // Creaking decayed farmhouse floorboards & stained concrete basement slabs
                c.drawColor(Color.rgb(74, 62, 50))
                for (y in 0 until TEX_SIZE step 28) {
                    val v = rng.nextInt(-10, 11)
                    paint.color = Color.rgb(78 + v, 64 + v, 52 + v)
                    c.drawRect(0f, y.toFloat(), 256f, (y + 25).toFloat(), paint)
                    paint.color = Color.rgb(34, 26, 20)
                    c.drawRect(0f, (y + 25).toFloat(), 256f, (y + 28).toFloat(), paint)
                }
                // Dark moisture & rust stains
                paint.color = Color.argb(95, 32, 30, 28)
                c.drawOval(34f, 62f, 198f, 174f, paint)
            }
            CorridorTheme.HIGH_SCHOOL, CorridorTheme.ABANDONED_HOSPITAL -> {
                val t = 64
                for (y in 0 until TEX_SIZE step t) {
                    for (x in 0 until TEX_SIZE step t) {
                        val dark = ((x / t) + (y / t)) % 2 == 0
                        paint.color = if (theme == CorridorTheme.ABANDONED_HOSPITAL) {
                            if (dark) Color.rgb(76, 86, 92) else Color.rgb(112, 122, 126)
                        } else {
                            if (dark) Color.rgb(72, 68, 60) else Color.rgb(118, 112, 98)
                        }
                        c.drawRect(x.toFloat(), y.toFloat(), (x + t).toFloat(), (y + t).toFloat(), paint)
                    }
                }
            }
            CorridorTheme.ABANDONED_CHURCH, CorridorTheme.HAUNTED_MANSION -> {
                c.drawColor(Color.rgb(92, 68, 48))
                for (y in 0 until TEX_SIZE step 24) {
                    val v = rng.nextInt(-10, 12)
                    paint.color = Color.rgb(96 + v, 70 + v, 50 + v)
                    c.drawRect(0f, y.toFloat(), 256f, (y + 22).toFloat(), paint)
                    paint.color = Color.rgb(44, 30, 20)
                    c.drawRect(0f, (y + 22).toFloat(), 256f, (y + 24).toFloat(), paint)
                }
            }
            CorridorTheme.CEMETERY, CorridorTheme.BLACKWOOD_FOREST -> {
                // Wet graveyard / pine forest earth with mossy grass patches & mud puddles
                c.drawColor(Color.rgb(66, 70, 56))
                repeat(28) {
                    val gx = rng.nextFloat() * 256f
                    val gy = rng.nextFloat() * 256f
                    paint.color = if (rng.nextBoolean()) Color.argb(95, 44, 62, 42) else Color.argb(90, 52, 44, 36)
                    c.drawCircle(gx, gy, 18f + rng.nextFloat() * 34f, paint)
                }
                // Wet reflective rain puddle
                paint.color = Color.argb(85, 34, 46, 58)
                c.drawOval(48f, 70f, 184f, 164f, paint)
            }
            CorridorTheme.UNDERGROUND_CRYPT -> {
                c.drawColor(Color.rgb(82, 80, 86))
                drawTileGrid(c, 64, Color.rgb(42, 40, 44), rng, 14)
            }
            CorridorTheme.COASTAL_ESTATE_PARTY -> {
                // Wet coastal dirt trail, crushed gravel & dark grass patches
                c.drawColor(Color.rgb(58, 56, 50))
                repeat(32) {
                    paint.color = if (rng.nextBoolean()) Color.argb(95, 36, 54, 42) else Color.argb(90, 42, 38, 34)
                    c.drawCircle(rng.nextFloat() * 256f, rng.nextFloat() * 256f, 16f + rng.nextFloat() * 30f, paint)
                }
                paint.color = Color.argb(95, 34, 48, 62)
                c.drawOval(40f, 64f, 198f, 174f, paint)
            }
            CorridorTheme.FOGGY_LIGHTHOUSE -> {
                // Damp coastal sand trail with wooden bollard shadows & tidal sheen
                c.drawColor(Color.rgb(86, 84, 72))
                repeat(24) {
                    paint.color = Color.argb(72, 54, 68, 68)
                    c.drawOval(
                        rng.nextFloat() * 200f, rng.nextFloat() * 200f,
                        rng.nextFloat() * 200f + 56f, rng.nextFloat() * 200f + 36f, paint
                    )
                }
                // Subtle glowing cyan coastal mist sheen on wet stones
                paint.color = Color.argb(60, 48, 134, 146)
                c.drawOval(28f, 52f, 220f, 188f, paint)
            }
            CorridorTheme.COASTAL_DOCKYARD -> {
                // Wet wooden extraction pier planks with shimmering dark ocean water underneath
                c.drawColor(Color.rgb(22, 34, 48))
                for (y in 0 until TEX_SIZE step 26) {
                    val v = rng.nextInt(-10, 11)
                    paint.color = Color.rgb(74 + v, 58 + v, 46 + v)
                    c.drawRect(0f, y.toFloat(), 256f, (y + 21).toFloat(), paint)
                    // Rusty nail heads
                    paint.color = Color.rgb(34, 28, 24)
                    c.drawCircle(24f, (y + 10).toFloat(), 3f, paint)
                    c.drawCircle(232f, (y + 10).toFloat(), 3f, paint)
                }
            }
            CorridorTheme.TERRIFIER_HOUSE -> {
                // Dark creaking oak planks with eerie blood-drag streaks
                c.drawColor(Color.rgb(68, 48, 36))
                for (y in 0 until TEX_SIZE step 26) {
                    val v = rng.nextInt(-10, 10)
                    paint.color = Color.rgb(74 + v, 52 + v, 38 + v)
                    c.drawRect(0f, y.toFloat(), 256f, (y + 23).toFloat(), paint)
                    paint.color = Color.rgb(30, 18, 14)
                    c.drawRect(0f, (y + 23).toFloat(), 256f, (y + 26).toFloat(), paint)
                }
                paint.color = Color.argb(95, 124, 12, 18)
                c.drawRect(42f, 12f, 68f, 240f, paint)
            }
            CorridorTheme.COSTUME_SHOP -> {
                // Scuffed glossy black-and-gray Halloween shop linoleum floor with wet footprints
                val t = 64
                for (y in 0 until TEX_SIZE step t) {
                    for (x in 0 until TEX_SIZE step t) {
                        val dark = ((x / t) + (y / t)) % 2 == 0
                        paint.color = if (dark) Color.rgb(34, 32, 36) else Color.rgb(62, 58, 60)
                        c.drawRect(x.toFloat(), y.toFloat(), (x + t).toFloat(), (y + t).toFloat(), paint)
                    }
                }
            }
            CorridorTheme.SILENT_NIGHT_MOTEL -> {
                // Dirty highway motel restroom & hallway ceramic tiles dusted with slushy snow & crimson tracks
                drawTileGrid(c, 32, Color.rgb(28, 32, 36), rng, 18)
                c.drawColor(Color.argb(72, 46, 54, 62))
                paint.color = Color.argb(85, 206, 222, 236)
                c.drawOval(34f, 44f, 162f, 134f, paint)
            }
            CorridorTheme.DERRY_RAINSTORM -> {
                // Wet reflective rain-soaked suburban asphalt & storm gutter puddle sheen
                c.drawColor(Color.rgb(28, 32, 38))
                paint.color = Color.argb(120, 44, 58, 76)
                c.drawOval(22f, 36f, 220f, 194f, paint)
                paint.color = Color.argb(95, 84, 112, 146)
                c.drawOval(54f, 68f, 184f, 158f, paint)
                // Yellow faded suburban street lane dash
                paint.color = Color.argb(135, 178, 142, 44)
                c.drawRect(118f, 18f, 138f, 92f, paint)
                c.drawRect(118f, 148f, 138f, 228f, paint)
            }
            CorridorTheme.NIGHT_SHIFT_HOSPITAL, CorridorTheme.USA_CROSSOVER_CORRIDOR,
            CorridorTheme.BLACKWOOD_FACILITY_MANSION -> {
                val t = 42
                for (y in 0 until TEX_SIZE step t) {
                    for (x in 0 until TEX_SIZE step t) {
                        val dark = ((x / t) + (y / t)) % 2 == 0
                        paint.color = if (dark) Color.rgb(42, 48, 50) else Color.rgb(74, 80, 82)
                        c.drawRect(x.toFloat(), y.toFloat(), (x + t).toFloat(), (y + t).toFloat(), paint)
                    }
                }
                paint.color = Color.argb(72, 24, 34, 42)
                c.drawOval(44f, 62f, 210f, 190f, paint)
            }
            CorridorTheme.SUBURBAN_HADDONFIELD, CorridorTheme.TOY_STORE_HOUSE -> {
                c.drawColor(Color.rgb(68, 50, 38))
                for (y in 0 until TEX_SIZE step 24) {
                    paint.color = Color.rgb(74, 54, 40)
                    c.drawRect(0f, y.toFloat(), 256f, (y + 21).toFloat(), paint)
                    paint.color = Color.rgb(34, 24, 18)
                    c.drawRect(0f, (y + 21).toFloat(), 256f, (y + 24).toFloat(), paint)
                }
            }
            CorridorTheme.LAKESIDE_CAMP, CorridorTheme.SEWER_NEIGHBORHOOD -> {
                c.drawColor(Color.rgb(26, 32, 30))
                paint.color = Color.argb(115, 36, 52, 48)
                c.drawOval(24f, 34f, 212f, 188f, paint)
            }
            CorridorTheme.NIGHTMARE_BOILER_SCHOOL -> {
                c.drawColor(Color.rgb(52, 42, 38))
                drawTileGrid(c, 32, Color.rgb(28, 22, 20), rng, 14)
            }
            CorridorTheme.ABANDONED_CIRCUS -> {
                c.drawColor(Color.rgb(44, 34, 30))
                for (i in 0 until 24) {
                    paint.color = Color.argb(60, 74, 56, 34)
                    c.drawRect(rng.nextFloat() * 210f, rng.nextFloat() * 220f, rng.nextFloat() * 240f + 16f, rng.nextFloat() * 240f + 16f, paint)
                }
            }
        }

        paint.color = Color.argb(60, 114, 16, 20)
        c.drawCircle(rng.nextFloat() * 170f + 40f, rng.nextFloat() * 170f + 40f, 22f, paint)
        addSurfaceNoise(bmp, rng, 12)
        return bmp
    }

    fun createCeilingTexture(theme: CorridorTheme): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(theme.ordinal * 2999 + 9)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (theme.isCoastal) {
            // Deep foggy American coastal night sky with sweeping Lighthouse beam & distant glowing US city skyline!
            p.shader = LinearGradient(
                0f, 0f, 0f, 256f,
                intArrayOf(Color.rgb(12, 22, 36), Color.rgb(22, 36, 56), Color.rgb(34, 52, 74)),
                null, Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, 256f, 256f, p)
            p.shader = null
            // Coastal storm clouds
            repeat(14) {
                p.color = Color.argb(rng.nextInt(40, 85), 44, 66, 88)
                c.drawCircle(rng.nextFloat() * 256f, rng.nextFloat() * 210f, 28f + rng.nextFloat() * 44f, p)
            }
            // Sweeping volumetric lighthouse searchlight beam glow across clouds
            p.shader = LinearGradient(
                0f, 92f, 256f, 152f,
                intArrayOf(
                    Color.argb(18, 96, 220, 240),
                    Color.argb(128, 185, 246, 255),
                    Color.argb(18, 96, 220, 240)
                ),
                null, Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 96f, 256f, 146f, p)
            p.shader = null
            // Distant glowing American coastal city skyline & twinkling window lights along horizon
            p.color = Color.rgb(10, 16, 26)
            val bldWidths = intArrayOf(20, 14, 24, 16, 22, 18, 26, 14, 20, 18, 22, 16)
            var bx = 4
            for (bw in bldWidths) {
                val bh = 22 + rng.nextInt(32)
                c.drawRect(bx.toFloat(), (256 - bh).toFloat(), (bx + bw - 2).toFloat(), 256f, p)
                p.color = Color.argb(215, 255, 214, 128)
                for (wy in (256 - bh + 5) until 250 step 7) {
                    if (rng.nextFloat() > 0.35f) {
                        c.drawRect((bx + 3).toFloat(), wy.toFloat(), (bx + bw - 5).toFloat(), (wy + 3).toFloat(), p)
                    }
                }
                p.color = Color.rgb(10, 16, 26)
                bx += bw
            }
            // Faint cold coastal stars
            p.color = Color.argb(190, 215, 236, 255)
            repeat(18) {
                c.drawCircle(rng.nextFloat() * 256f, rng.nextFloat() * 140f, 1.4f, p)
            }
        } else if (theme.isOutdoor) {
            // Moonlit stormy night sky canopy for Cemetery & Forest
            c.drawColor(Color.rgb(24, 34, 52))
            repeat(18) {
                p.color = Color.argb(rng.nextInt(45, 95), 52, 68, 92)
                c.drawCircle(rng.nextFloat() * 256f, rng.nextFloat() * 256f, 24f + rng.nextFloat() * 48f, p)
            }
            // Faint cold stars
            p.color = Color.argb(180, 220, 232, 255)
            repeat(22) {
                c.drawCircle(rng.nextFloat() * 256f, rng.nextFloat() * 256f, 1.5f, p)
            }
        } else {
            c.drawColor(Color.rgb(74, 70, 68))
            drawTileGrid(c, 64, Color.rgb(42, 40, 38), rng, 10)
            addSurfaceNoise(bmp, rng, 10)
        }
        return bmp
    }

    /**
     * Physical 3D Interactive Room Door texture with 4 visual states:
     * intact, damaged/cracked under monster siege, barricaded with nailed wood planks, or cracked+barricaded!
     */
    fun createInteractiveDoorTexture(damaged: Boolean, barricaded: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(if (damaged) 991 else 337)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Heavy oak door frame
        c.drawColor(Color.rgb(54, 34, 22))
        // Inner door slab
        p.shader = LinearGradient(14f, 0f, 242f, 0f, Color.rgb(112, 72, 44), Color.rgb(88, 56, 34), Shader.TileMode.CLAMP)
        c.drawRect(14f, 10f, 242f, 250f, p)
        p.shader = null

        // Classic American 4-panel recessed door trim
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = Color.rgb(58, 36, 22)
        c.drawRect(32f, 28f, 118f, 118f, p)
        c.drawRect(138f, 28f, 224f, 118f, p)
        c.drawRect(32f, 138f, 118f, 228f, p)
        c.drawRect(138f, 138f, 224f, 228f, p)
        p.style = Paint.Style.FILL

        // Brass doorknob + deadbolt lock plate on right edge
        p.color = Color.rgb(42, 34, 24)
        c.drawRoundRect(204f, 116f, 232f, 164f, 5f, 5f, p)
        p.color = Color.rgb(228, 186, 76)
        c.drawCircle(218f, 144f, 11f, p)
        p.color = Color.rgb(172, 134, 48)
        c.drawCircle(218f, 126f, 5f, p)

        // Heavy diagonal nailed wood planks when BARRICADED!
        if (barricaded) {
            p.color = Color.rgb(164, 122, 74)
            c.save()
            c.rotate(-14f, 128f, 112f)
            c.drawRect(8f, 94f, 248f, 126f, p)
            p.color = Color.rgb(56, 44, 36)
            c.drawCircle(26f, 110f, 5f, p)
            c.drawCircle(230f, 110f, 5f, p)
            c.restore()

            p.color = Color.rgb(152, 112, 68)
            c.save()
            c.rotate(12f, 128f, 174f)
            c.drawRect(8f, 158f, 248f, 190f, p)
            p.color = Color.rgb(56, 44, 36)
            c.drawCircle(26f, 174f, 5f, p)
            c.drawCircle(230f, 174f, 5f, p)
            c.restore()
        }

        // Violent dark splinter cracks & claw gouges when monster bangs/damages door!
        if (damaged) {
            p.color = Color.rgb(18, 10, 10)
            p.strokeWidth = 6f
            c.drawLine(92f, 44f, 148f, 124f, p)
            c.drawLine(148f, 124f, 116f, 212f, p)
            c.drawLine(148f, 124f, 198f, 168f, p)
            c.drawLine(68f, 146f, 142f, 134f, p)
            // Crimson handprint/claw smear
            p.color = Color.argb(145, 135, 16, 22)
            p.strokeWidth = 5f
            c.drawLine(64f, 64f, 132f, 112f, p)
            c.drawLine(76f, 58f, 144f, 106f, p)
            c.drawLine(88f, 52f, 156f, 100f, p)
        }

        addSurfaceNoise(bmp, rng, 10)
        return bmp
    }

    fun createFurnitureTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(6711)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(98, 66, 42))
        p.color = Color.rgb(62, 40, 24)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        c.drawRect(8f, 8f, 248f, 248f, p)
        c.drawLine(8f, 8f, 248f, 248f, p)
        c.drawLine(248f, 8f, 8f, 248f, p)
        p.style = Paint.Style.FILL
        p.color = Color.rgb(162, 134, 72)
        c.drawCircle(128f, 128f, 10f, p)
        addSurfaceNoise(bmp, rng, 12)
        return bmp
    }

    fun createHideTableTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(7741)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(86, 56, 38))
        for (y in 0 until TEX_SIZE step 32) {
            p.color = Color.rgb(64, 42, 26)
            c.drawRect(0f, (y + 28).toFloat(), 256f, (y + 32).toFloat(), p)
        }
        // Subtle green cloth runner so players spot hideable desks/beds clearly
        p.color = Color.rgb(48, 86, 68)
        c.drawRect(78f, 0f, 178f, 256f, p)
        addSurfaceNoise(bmp, rng, 10)
        return bmp
    }

    fun createLockerTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(5123)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        c.drawColor(Color.rgb(66, 72, 78))
        paint.shader = LinearGradient(34f, 0f, 222f, 0f, Color.rgb(88, 108, 118), Color.rgb(58, 72, 80), Shader.TileMode.CLAMP)
        c.drawRect(34f, 12f, 222f, 250f, paint)
        paint.shader = null

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.color = Color.rgb(28, 34, 38)
        c.drawRect(34f, 12f, 222f, 250f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.rgb(16, 20, 24)
        for (i in 0 until 6) {
            val y = 40f + i * 14f
            c.drawRect(62f, y, 194f, y + 7f, paint)
        }
        for (i in 0 until 4) {
            val y = 186f + i * 13f
            c.drawRect(62f, y, 194f, y + 6f, paint)
        }
        paint.color = Color.rgb(198, 192, 178)
        c.drawRect(194f, 120f, 210f, 158f, paint)
        paint.color = Color.rgb(248, 192, 68)
        paint.textSize = 24f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        c.drawText("HIDE", 128f, 152f, paint)

        addSurfaceNoise(bmp, rng, 8)
        return bmp
    }

    fun createExitDoorTexture(unlocked: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rng = Random(8801)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        c.drawColor(Color.rgb(42, 42, 46))
        paint.color = Color.rgb(82, 86, 92)
        c.drawRect(22f, 16f, 234f, 252f, paint)

        paint.color = Color.rgb(32, 32, 36)
        c.drawRect(125f, 16f, 131f, 252f, paint)
        paint.color = Color.rgb(110, 114, 120)
        c.drawRect(30f, 118f, 226f, 138f, paint)

        paint.color = Color.rgb(212, 156, 36)
        for (i in 0 until 6) {
            c.drawRect(30f + i * 34f, 218f, 48f + i * 34f, 242f, paint)
        }

        val glowColor = if (unlocked) Color.rgb(75, 255, 148) else Color.rgb(255, 56, 68)
        paint.shader = RadialGradient(128f, 52f, 82f, glowColor, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(24f, 16f, 232f, 118f, paint)
        paint.shader = null

        paint.color = glowColor
        c.drawRect(60f, 32f, 196f, 70f, paint)
        paint.color = Color.rgb(10, 14, 12)
        paint.textSize = 28f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        c.drawText(if (unlocked) "OPEN" else "EXIT", 128f, 61f, paint)

        addSurfaceNoise(bmp, rng, 8)
        return bmp
    }

    fun createItemPickupTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(
            64f, 64f, 58f,
            intArrayOf(Color.argb(245, 255, 224, 112), Color.argb(145, 245, 162, 42), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 58f, paint)
        paint.shader = null
        paint.color = Color.rgb(255, 248, 204)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 9f
        c.drawCircle(64f, 38f, 18f, paint)
        paint.style = Paint.Style.FILL
        c.drawRect(59f, 54f, 69f, 104f, paint)
        c.drawRect(69f, 76f, 86f, 84f, paint)
        c.drawRect(69f, 92f, 82f, 100f, paint)
        return bmp
    }

    fun createDocumentTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            64f, 64f, 58f,
            intArrayOf(Color.argb(215, 232, 220, 178), Color.argb(120, 210, 152, 68), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 58f, p)
        p.shader = null
        // Case file parchment sheet
        p.color = Color.rgb(244, 234, 208)
        c.drawRoundRect(30f, 20f, 98f, 108f, 6f, 6f, p)
        p.color = Color.rgb(185, 34, 42)
        c.drawRect(38f, 30f, 90f, 38f, p)
        p.color = Color.rgb(52, 48, 44)
        for (y in 48..94 step 12) {
            c.drawRect(38f, y.toFloat(), 88f, (y + 4).toFloat(), p)
        }
        return bmp
    }

    fun createBreakerTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            64f, 64f, 56f,
            intArrayOf(Color.argb(190, 255, 204, 82), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 56f, p)
        p.shader = null
        p.color = Color.rgb(52, 58, 66)
        c.drawRoundRect(30f, 22f, 98f, 106f, 8f, 8f, p)
        p.color = Color.rgb(245, 194, 52)
        c.drawRect(44f, 36f, 84f, 52f, p)
        p.color = Color.rgb(218, 42, 48)
        c.drawRect(54f, 62f, 74f, 94f, p)
        return bmp
    }

    fun createMedkitTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            64f, 64f, 56f,
            intArrayOf(Color.argb(190, 82, 235, 145), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 56f, p)
        p.shader = null
        p.color = Color.rgb(245, 245, 245)
        c.drawRoundRect(26f, 32f, 102f, 96f, 12f, 12f, p)
        p.color = Color.rgb(218, 28, 44)
        c.drawRect(56f, 44f, 72f, 84f, p)
        c.drawRect(44f, 56f, 84f, 72f, p)
        return bmp
    }

    fun createBatteryTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            64f, 64f, 54f,
            intArrayOf(Color.argb(200, 96, 206, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 54f, p)
        p.shader = null
        p.color = Color.rgb(42, 54, 68)
        c.drawRoundRect(38f, 30f, 90f, 102f, 8f, 8f, p)
        p.color = Color.rgb(220, 224, 232)
        c.drawRect(52f, 20f, 76f, 32f, p)
        p.color = Color.rgb(96, 228, 255)
        c.drawRect(44f, 44f, 84f, 92f, p)
        return bmp
    }

    fun createFlareTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            64f, 56f, 58f,
            intArrayOf(Color.argb(255, 255, 245, 210), Color.argb(220, 255, 62, 52), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 56f, 58f, p)
        p.shader = null
        p.color = Color.rgb(188, 28, 36)
        c.drawRect(54f, 60f, 74f, 114f, p)
        return bmp
    }

    fun createCeilingLampTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(40, 40, 44)
        p.strokeWidth = 6f
        c.drawLine(64f, 0f, 64f, 48f, p)
        p.color = Color.rgb(54, 58, 62)
        c.drawArc(26f, 36f, 102f, 84f, 180f, 180f, true, p)
        p.shader = RadialGradient(
            64f, 72f, 48f,
            intArrayOf(Color.argb(255, 255, 250, 220), Color.argb(170, 255, 214, 125), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 72f, 48f, p)
        return bmp
    }

    fun createParticleTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            32f, 32f, 28f,
            intArrayOf(Color.argb(210, 215, 232, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        c.drawOval(24f, 4f, 40f, 60f, p)
        return bmp
    }

    fun createContactShadowTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            64f, 64f, 58f,
            intArrayOf(Color.argb(215, 0, 0, 0), Color.argb(120, 0, 0, 0), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 64f, 58f, p)
        return bmp
    }

    fun createRedBalloonTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 192, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.argb(200, 225, 215, 210)
        paint.strokeWidth = 3f
        c.drawLine(64f, 98f, 64f, 188f, paint)
        paint.shader = RadialGradient(
            48f, 38f, 52f,
            intArrayOf(Color.rgb(255, 110, 110), Color.rgb(225, 24, 34), Color.rgb(112, 8, 16)),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawOval(22f, 10f, 106f, 102f, paint)
        paint.shader = null
        paint.color = Color.argb(180, 255, 235, 235)
        c.drawOval(38f, 24f, 54f, 44f, paint)
        return bmp
    }

    private fun drawHouseWainscotPanels(c: Canvas, darkBorder: Int, lightHighlight: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = lightHighlight
        c.drawRect(0f, 152f, 256f, 160f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = darkBorder
        c.drawRect(14f, 170f, 118f, 228f, p)
        c.drawRect(138f, 170f, 242f, 228f, p)
        p.strokeWidth = 2f
        p.color = lightHighlight
        c.drawRect(18f, 174f, 114f, 224f, p)
        c.drawRect(142f, 174f, 238f, 224f, p)
    }

    private fun drawFramedWallPicture(c: Canvas, frameColor: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = frameColor
        c.drawRect(88f, 44f, 168f, 128f, p)
        p.color = Color.rgb(28, 24, 24)
        c.drawRect(96f, 52f, 160f, 120f, p)
        p.color = Color.rgb(72, 62, 58)
        c.drawCircle(128f, 78f, 13f, p)
        c.drawOval(108f, 92f, 148f, 120f, p)
        p.color = Color.rgb(195, 36, 44)
        c.drawCircle(123f, 76f, 2.2f, p)
        c.drawCircle(133f, 76f, 2.2f, p)
    }

    private fun drawTileGrid(c: Canvas, tileSize: Int, groutColor: Int, rng: Random, variance: Int, startY: Int = 0) {
        val p = Paint()
        for (y in startY until TEX_SIZE step tileSize) {
            for (x in 0 until TEX_SIZE step tileSize) {
                val dv = rng.nextInt(-variance, variance + 1)
                p.color = Color.argb(38, (150 + dv).coerceIn(0, 255), (144 + dv).coerceIn(0, 255), (138 + dv).coerceIn(0, 255))
                c.drawRect(x.toFloat(), y.toFloat(), (x + tileSize - 2).toFloat(), (y + tileSize - 2).toFloat(), p)
                p.color = groutColor
                c.drawRect(x.toFloat(), (y + tileSize - 2).toFloat(), (x + tileSize).toFloat(), (y + tileSize).toFloat(), p)
                c.drawRect((x + tileSize - 2).toFloat(), y.toFloat(), (x + tileSize).toFloat(), (y + tileSize).toFloat(), p)
            }
        }
    }

    private fun drawBrickPattern(c: Canvas, bw: Int, bh: Int, mortarColor: Int, rng: Random) {
        val p = Paint()
        var row = 0
        for (y in 0 until TEX_SIZE step bh) {
            val offset = if (row % 2 == 0) 0 else bw / 2
            for (x in -bw until TEX_SIZE + bw step bw) {
                val bx = x + offset
                val shade = rng.nextInt(-14, 14)
                p.color = Color.argb(52, (132 + shade).coerceIn(0, 255), (126 + shade).coerceIn(0, 255), (122 + shade).coerceIn(0, 255))
                c.drawRect(bx + 2f, y + 2f, (bx + bw - 2).toFloat(), (y + bh - 2).toFloat(), p)
                p.color = mortarColor
                c.drawRect(bx.toFloat(), y.toFloat(), (bx + bw).toFloat(), (y + 3).toFloat(), p)
                c.drawRect(bx.toFloat(), y.toFloat(), (bx + 3).toFloat(), (y + bh).toFloat(), p)
            }
            row++
        }
    }

    private fun drawBloodAndGrimeDrips(c: Canvas, rng: Random, color: Int, count: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        repeat(count) {
            val x = rng.nextFloat() * TEX_SIZE
            val startY = rng.nextFloat() * (TEX_SIZE * 0.45f)
            val len = 30f + rng.nextFloat() * 130f
            val w = 3f + rng.nextFloat() * 8f
            c.drawRoundRect(x, startY, x + w, (startY + len).coerceAtMost(TEX_SIZE.toFloat()), w, w, p)
        }
    }

    private fun addSurfaceNoise(bmp: Bitmap, rng: Random, amount: Int) {
        val pixels = IntArray(bmp.width * bmp.height)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        for (i in pixels.indices) {
            val col = pixels[i]
            val a = Color.alpha(col)
            if (a < 16) continue
            val n = rng.nextInt(-amount, amount + 1)
            val r = (Color.red(col) + n).coerceIn(0, 255)
            val g = (Color.green(col) + n).coerceIn(0, 255)
            val b = (Color.blue(col) + n).coerceIn(0, 255)
            pixels[i] = Color.argb(a, r, g, b)
        }
        bmp.setPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    }

    /**
     * Generates gritty, high-contrast realistic dark horror portraits & transparent 3D entity sprites
     * for Leatherface, Valak (The Nun), Jason Voorhees, and Annabelle (or fallback for any killer).
     */
    fun createKillerArtwork(killer: com.example.data.KillerType, isPortrait: Boolean): Bitmap {
        val w = 320
        val h = if (isPortrait) 400 else 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(killer.id * 7919 + if (isPortrait) 13 else 29)

        if (isPortrait) {
            c.drawColor(Color.rgb(10, 9, 12))
            p.shader = RadialGradient(
                w * 0.5f, h * 0.34f, w * 0.72f,
                intArrayOf(Color.rgb(52, 20, 24), Color.rgb(16, 14, 18), Color.rgb(5, 5, 7)),
                null, Shader.TileMode.CLAMP
            )
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            p.shader = null
        }

        val cx = w * 0.5f
        val headY = if (isPortrait) h * 0.34f else h * 0.16f
        val headR = if (isPortrait) 64f else 42f
        val bodyTop = headY + headR * 0.85f
        val bodyBot = if (isPortrait) h.toFloat() else h * 0.96f

        when (killer) {
            com.example.data.KillerType.LEATHERFACE -> {
                // Massive butcher frame + stained yellow-brown apron + revving chainsaw
                p.color = Color.rgb(42, 34, 30)
                c.drawRoundRect(cx - 104f, bodyTop, cx + 104f, bodyBot, 38f, 38f, p)
                // Bloodstained leather butcher apron
                p.color = Color.rgb(112, 86, 56)
                c.drawRoundRect(cx - 66f, bodyTop + 14f, cx + 66f, bodyBot - 24f, 16f, 16f, p)
                p.color = Color.argb(185, 118, 12, 16)
                c.drawOval(cx - 48f, bodyTop + 44f, cx + 32f, bodyTop + 130f, p)
                c.drawCircle(cx + 18f, bodyTop + 140f, 24f, p)
                // Stitched pale leather mask head
                p.color = Color.rgb(188, 152, 118)
                c.drawOval(cx - headR * 0.88f, headY - headR, cx + headR * 0.88f, headY + headR, p)
                // Dark tangled hair
                p.color = Color.rgb(28, 20, 16)
                c.drawArc(cx - headR * 0.96f, headY - headR * 1.08f, cx + headR * 0.96f, headY + headR * 0.12f, 180f, 180f, true, p)
                // Hollow sunken eye sockets + glowing amber pupils
                p.color = Color.rgb(18, 12, 10)
                c.drawOval(cx - headR * 0.48f, headY - 12f, cx - headR * 0.12f, headY + 8f, p)
                c.drawOval(cx + headR * 0.12f, headY - 12f, cx + headR * 0.48f, headY + 8f, p)
                p.color = Color.rgb(255, 156, 54)
                c.drawCircle(cx - headR * 0.30f, headY - 2f, 4.5f, p)
                c.drawCircle(cx + headR * 0.30f, headY - 2f, 4.5f, p)
                // Jagged stitched mouth & mask seams
                p.color = Color.rgb(54, 18, 16)
                c.drawRoundRect(cx - headR * 0.36f, headY + headR * 0.36f, cx + headR * 0.36f, headY + headR * 0.62f, 8f, 8f, p)
                p.color = Color.rgb(72, 42, 32)
                p.strokeWidth = 3f
                c.drawLine(cx - 4f, headY - headR * 0.5f, cx + 6f, headY + headR * 0.85f, p)
                // Revving metallic chainsaw bar held across torso
                if (!isPortrait) {
                    p.color = Color.rgb(198, 134, 24)
                    c.drawRoundRect(cx + 12f, bodyTop + 82f, cx + 78f, bodyTop + 128f, 10f, 10f, p)
                    p.color = Color.rgb(148, 154, 162)
                    c.drawRoundRect(cx + 68f, bodyTop + 92f, w - 10f, bodyTop + 114f, 10f, 10f, p)
                    p.color = Color.argb(180, 165, 18, 22)
                    c.drawRect(cx + 96f, bodyTop + 92f, w - 18f, bodyTop + 114f, p)
                }
            }
            com.example.data.KillerType.VALAK -> {
                // Tall flowing black nun habit & veil
                p.color = Color.rgb(14, 14, 18)
                c.drawRoundRect(cx - 94f, bodyTop - 16f, cx + 94f, bodyBot, 34f, 34f, p)
                // Hood / veil silhouette framing ghastly pale face
                p.color = Color.rgb(10, 10, 14)
                c.drawOval(cx - headR * 1.24f, headY - headR * 1.18f, cx + headR * 1.24f, headY + headR * 1.32f, p)
                // White wimple collar
                p.color = Color.rgb(206, 204, 198)
                c.drawOval(cx - headR * 0.96f, headY - headR * 0.92f, cx + headR * 0.96f, headY + headR * 1.05f, p)
                // Deathly chalk-white face
                p.color = Color.rgb(228, 226, 220)
                c.drawOval(cx - headR * 0.74f, headY - headR * 0.82f, cx + headR * 0.74f, headY + headR * 0.84f, p)
                // Deep blackened sockets + blazing demonic yellow-gold eyes
                p.color = Color.rgb(16, 14, 18)
                c.drawOval(cx - headR * 0.50f, headY - 18f, cx - headR * 0.08f, headY + 12f, p)
                c.drawOval(cx + headR * 0.08f, headY - 18f, cx + headR * 0.50f, headY + 12f, p)
                p.color = Color.rgb(255, 224, 68)
                c.drawCircle(cx - headR * 0.29f, headY - 3f, 6.5f, p)
                c.drawCircle(cx + headR * 0.29f, headY - 3f, 6.5f, p)
                // Dark hollow screaming mouth
                p.color = Color.rgb(22, 12, 16)
                c.drawOval(cx - headR * 0.22f, headY + headR * 0.28f, cx + headR * 0.22f, headY + headR * 0.68f, p)
                // Inverted silver cross on chest
                p.color = Color.rgb(172, 176, 184)
                c.drawRect(cx - 4f, bodyTop + 34f, cx + 4f, bodyTop + 114f, p)
                c.drawRect(cx - 24f, bodyTop + 82f, cx + 24f, bodyTop + 90f, p)
            }
            com.example.data.KillerType.JASON_VOORHEES -> {
                // Broad tattered dark camp jacket + bloodied machete
                p.color = Color.rgb(34, 40, 34)
                c.drawRoundRect(cx - 108f, bodyTop, cx + 108f, bodyBot, 32f, 32f, p)
                p.color = Color.rgb(24, 26, 24)
                c.drawRect(cx - 46f, bodyTop + 8f, cx + 46f, bodyBot, p)
                // Iconic weathered bone-white hockey mask
                p.color = Color.rgb(218, 210, 190)
                c.drawOval(cx - headR * 0.84f, headY - headR, cx + headR * 0.84f, headY + headR * 1.04f, p)
                // Crimson chevrons on forehead & cheeks
                p.color = Color.rgb(176, 22, 26)
                p.strokeWidth = 6f
                c.drawLine(cx - 14f, headY - headR * 0.56f, cx, headY - headR * 0.36f, p)
                c.drawLine(cx + 14f, headY - headR * 0.56f, cx, headY - headR * 0.36f, p)
                c.drawLine(cx - headR * 0.56f, headY + 24f, cx - headR * 0.30f, headY + 14f, p)
                c.drawLine(cx + headR * 0.56f, headY + 24f, cx + headR * 0.30f, headY + 14f, p)
                // Pitch-black eyes + faint crimson glint
                p.color = Color.rgb(10, 10, 12)
                c.drawOval(cx - headR * 0.44f, headY - 12f, cx - headR * 0.12f, headY + 10f, p)
                c.drawOval(cx + headR * 0.12f, headY - 12f, cx + headR * 0.44f, headY + 10f, p)
                p.color = Color.rgb(235, 38, 42)
                c.drawCircle(cx - headR * 0.28f, headY - 1f, 3.8f, p)
                c.drawCircle(cx + headR * 0.28f, headY - 1f, 3.8f, p)
                // Air holes across hockey mask
                p.color = Color.rgb(28, 26, 24)
                for (dx in listOf(-16f, 0f, 16f)) {
                    c.drawCircle(cx + dx, headY + 28f, 3.6f, p)
                    c.drawCircle(cx + dx, headY + 42f, 3.6f, p)
                }
                // Bloodied steel machete in right hand
                if (!isPortrait) {
                    p.color = Color.rgb(174, 180, 188)
                    c.drawRect(cx + 88f, bodyTop + 44f, cx + 106f, bodyTop + 216f, p)
                    p.color = Color.argb(190, 168, 16, 22)
                    c.drawRect(cx + 88f, bodyTop + 148f, cx + 106f, bodyTop + 216f, p)
                }
            }
            com.example.data.KillerType.SANTA_MIME -> {
                // BLOODY SANTA ART: Soaked crimson Santa coat + white fur trim + chalk-white mime face + tiny hat + chainsaw
                p.color = Color.rgb(138, 18, 24)
                c.drawRoundRect(cx - 106f, bodyTop, cx + 106f, bodyBot, 38f, 38f, p)
                // Bloodstained white Santa fur center trim & collar
                p.color = Color.rgb(218, 212, 206)
                c.drawRect(cx - 22f, bodyTop + 6f, cx + 22f, bodyBot - 16f, p)
                c.drawRoundRect(cx - 72f, bodyTop - 6f, cx + 72f, bodyTop + 28f, 16f, 16f, p)
                // Heavy black belt & tarnished gold buckle
                p.color = Color.rgb(18, 16, 18)
                c.drawRect(cx - 98f, bodyTop + 108f, cx + 98f, bodyTop + 134f, p)
                p.color = Color.rgb(198, 162, 58)
                c.drawRect(cx - 24f, bodyTop + 104f, cx + 24f, bodyTop + 138f, p)
                // Heavy dark blood splatters across coat & fur
                p.color = Color.argb(190, 88, 6, 10)
                c.drawOval(cx - 64f, bodyTop + 34f, cx + 18f, bodyTop + 98f, p)
                c.drawCircle(cx + 42f, bodyTop + 68f, 24f, p)
                // Chalk-white mime face
                p.color = Color.rgb(232, 228, 224)
                c.drawOval(cx - headR * 0.84f, headY - headR, cx + headR * 0.84f, headY + headR * 0.96f, p)
                // Bloodstained fake Santa beard
                p.color = Color.rgb(220, 216, 212)
                c.drawArc(cx - headR * 0.86f, headY + 4f, cx + headR * 0.86f, headY + headR * 1.32f, 0f, 180f, true, p)
                p.color = Color.argb(165, 146, 12, 18)
                c.drawOval(cx - 28f, headY + 24f, cx + 22f, headY + 66f, p)
                // Classic Art the Clown blackened eyes, sharp black eyebrows, black nose & sadistic grin
                p.color = Color.rgb(16, 14, 18)
                c.drawOval(cx - headR * 0.48f, headY - 16f, cx - headR * 0.14f, headY + 8f, p)
                c.drawOval(cx + headR * 0.14f, headY - 16f, cx + headR * 0.48f, headY + 8f, p)
                p.color = Color.rgb(255, 62, 52)
                c.drawCircle(cx - headR * 0.31f, headY - 4f, 4f, p)
                c.drawCircle(cx + headR * 0.31f, headY - 4f, 4f, p)
                p.color = Color.rgb(18, 16, 20)
                c.drawCircle(cx, headY + 8f, 6.5f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 5f
                c.drawArc(cx - 28f, headY + 8f, cx + 28f, headY + 34f, 10f, 160f, false, p)
                p.style = Paint.Style.FILL
                // Signature tiny red Santa hat perched sideways on top
                p.color = Color.rgb(168, 18, 24)
                c.drawArc(cx - 32f, headY - headR * 1.46f, cx + 24f, headY - headR * 0.72f, 180f, 180f, true, p)
                p.color = Color.rgb(232, 228, 224)
                c.drawRoundRect(cx - 36f, headY - headR * 1.06f, cx + 26f, headY - headR * 0.84f, 8f, 8f, p)
                c.drawCircle(cx + 26f, headY - headR * 1.38f, 9f, p)
                if (!isPortrait) {
                    // Bloodstained chainsaw held low in right hand
                    p.color = Color.rgb(168, 26, 30)
                    c.drawRoundRect(cx + 24f, bodyTop + 86f, cx + 88f, bodyTop + 128f, 10f, 10f, p)
                    p.color = Color.rgb(176, 182, 190)
                    c.drawRoundRect(cx + 76f, bodyTop + 96f, w - 8f, bodyTop + 116f, 8f, 8f, p)
                    p.color = Color.argb(190, 152, 12, 18)
                    c.drawRect(cx + 104f, bodyTop + 96f, w - 14f, bodyTop + 116f, p)
                }
            }
            else -> {
                // ANNABELLE: Victorian cursed porcelain doll with crimson ribbon, pigtails & cracked cheeks
                p.color = Color.rgb(214, 206, 196)
                c.drawRoundRect(cx - 78f, bodyTop, cx + 78f, bodyBot, 38f, 38f, p)
                // Crimson waist sash
                p.color = Color.rgb(156, 18, 26)
                c.drawRect(cx - 72f, bodyTop + 48f, cx + 72f, bodyTop + 74f, p)
                // Auburn braided pigtails
                p.color = Color.rgb(92, 42, 24)
                c.drawOval(cx - headR * 1.24f, headY - headR * 0.5f, cx - headR * 0.65f, headY + headR * 1.25f, p)
                c.drawOval(cx + headR * 0.65f, headY - headR * 0.5f, cx + headR * 1.24f, headY + headR * 1.25f, p)
                c.drawArc(cx - headR * 0.96f, headY - headR * 1.06f, cx + headR * 0.96f, headY + headR * 0.1f, 180f, 180f, true, p)
                // Pale cracked porcelain doll face
                p.color = Color.rgb(236, 228, 220)
                c.drawCircle(cx, headY, headR * 0.88f, p)
                // Rosy painted cheeks + porcelain crack
                p.color = Color.argb(115, 192, 46, 56)
                c.drawCircle(cx - headR * 0.44f, headY + 14f, 14f, p)
                c.drawCircle(cx + headR * 0.44f, headY + 14f, 14f, p)
                // Huge unblinking eerie doll eyes
                p.color = Color.rgb(245, 245, 245)
                c.drawCircle(cx - headR * 0.30f, headY - 6f, 14f, p)
                c.drawCircle(cx + headR * 0.30f, headY - 6f, 14f, p)
                p.color = Color.rgb(14, 16, 24)
                c.drawCircle(cx - headR * 0.30f, headY - 6f, 8.5f, p)
                c.drawCircle(cx + headR * 0.30f, headY - 6f, 8.5f, p)
                p.color = Color.rgb(255, 62, 62)
                c.drawCircle(cx - headR * 0.30f, headY - 6f, 3.2f, p)
                c.drawCircle(cx + headR * 0.30f, headY - 6f, 3.2f, p)
                // Sinister crimson painted smile + hairline porcelain fracture
                p.color = Color.rgb(164, 18, 28)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 5f
                c.drawArc(cx - 24f, headY + 10f, cx + 24f, headY + 40f, 15f, 150f, false, p)
                p.color = Color.rgb(42, 34, 34)
                p.strokeWidth = 2.4f
                c.drawLine(cx + 12f, headY - headR * 0.72f, cx + 22f, headY + 26f, p)
                p.style = Paint.Style.FILL
            }
        }

        addSurfaceNoise(bmp, rng, 14)
        return bmp
    }

    /**
     * Generates a high-detail articulated 3rd-person Over-the-Shoulder Female American Survivor sprite:
     * Twin-bun dark hair, athletic dark cropped jacket, tactical cargo trousers, and handheld flashlight.
     */
    fun createFemaleSurvivorSprite(): Bitmap {
        val w = 320
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = w * 0.5f

        // Athletic legs & dark tactical combat boots (bottom half for articulated stride shader)
        p.color = Color.rgb(28, 34, 44)
        c.drawRoundRect(cx - 46f, 274f, cx - 8f, 466f, 14f, 14f, p)
        c.drawRoundRect(cx + 8f, 274f, cx + 46f, 466f, 14f, 14f, p)
        // Combat boots
        p.color = Color.rgb(18, 20, 24)
        c.drawRoundRect(cx - 48f, 448f, cx - 6f, 496f, 10f, 10f, p)
        c.drawRoundRect(cx + 6f, 448f, cx + 48f, 496f, 10f, 10f, p)
        // Subtle denim/tactical knee highlights
        p.color = Color.rgb(48, 58, 74)
        c.drawRoundRect(cx - 42f, 336f, cx - 14f, 366f, 8f, 8f, p)
        c.drawRoundRect(cx + 14f, 336f, cx + 42f, 366f, 8f, 8f, p)

        // Fitted tactical waist & utility belt (holster for Flare Revolver & Medkit pouch)
        p.color = Color.rgb(22, 24, 28)
        c.drawRoundRect(cx - 48f, 256f, cx + 48f, 286f, 10f, 10f, p)
        p.color = Color.rgb(168, 128, 56)
        c.drawRect(cx - 12f, 264f, cx + 12f, 278f, p)

        // Athletic dark cropped coastal jacket (back/over-the-shoulder view with subtle moonlight rim)
        p.shader = LinearGradient(
            cx - 64f, 132f, cx + 64f, 258f,
            intArrayOf(Color.rgb(34, 42, 54), Color.rgb(52, 64, 78), Color.rgb(24, 30, 40)),
            null, Shader.TileMode.CLAMP
        )
        c.drawRoundRect(cx - 62f, 134f, cx + 62f, 258f, 24f, 24f, p)
        p.shader = null
        // Jacket center seam & cyan reflective coastal safety piping on shoulders
        p.color = Color.rgb(20, 24, 30)
        p.strokeWidth = 3f
        c.drawLine(cx, 138f, cx, 254f, p)
        p.color = Color.argb(185, 86, 212, 228)
        p.strokeWidth = 3.5f
        c.drawLine(cx - 52f, 152f, cx - 18f, 142f, p)
        c.drawLine(cx + 18f, 142f, cx + 52f, 152f, p)

        // Left arm hanging naturally & right arm raised holding high-powered tactical flashlight
        p.color = Color.rgb(32, 40, 50)
        c.drawRoundRect(cx - 86f, 144f, cx - 52f, 276f, 16f, 16f, p)
        c.drawRoundRect(cx + 52f, 144f, cx + 92f, 248f, 16f, 16f, p)
        // Hands (warm skin tone)
        p.color = Color.rgb(198, 156, 132)
        c.drawCircle(cx - 69f, 282f, 13f, p)
        c.drawCircle(cx + 76f, 246f, 13f, p)
        // High-powered handheld flashlight in right hand + warm beam rim
        p.color = Color.rgb(42, 46, 54)
        c.drawRoundRect(cx + 76f, 226f, cx + 114f, 248f, 6f, 6f, p)
        p.shader = RadialGradient(
            cx + 114f, 236f, 24f,
            intArrayOf(Color.argb(240, 255, 248, 210), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        c.drawCircle(cx + 114f, 236f, 24f, p)
        p.shader = null

        // Neck & head with signature dark chestnut TWIN-BUN HAIRSTYLE
        p.color = Color.rgb(196, 154, 130)
        c.drawRect(cx - 14f, 114f, cx + 14f, 140f, p)
        // Main hair crown (back view)
        p.color = Color.rgb(44, 28, 22)
        c.drawCircle(cx, 84f, 40f, p)
        // Twin buns (left & right upper crown)
        c.drawCircle(cx - 38f, 54f, 20f, p)
        c.drawCircle(cx + 38f, 54f, 20f, p)
        // Subtle hair highlights & crimson scrunchies
        p.color = Color.rgb(168, 36, 48)
        c.drawCircle(cx - 34f, 62f, 7f, p)
        c.drawCircle(cx + 34f, 62f, 7f, p)
        p.color = Color.argb(85, 112, 78, 62)
        c.drawArc(cx - 30f, 52f, cx + 30f, 96f, 200f, 140f, false, p)

        return bmp
    }

    /**
     * Generates a sleek moored Coast Guard Extraction Speedboat sprite for Pier 4 in Level 3.
     */
    fun createSpeedboatTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(256, 192, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Glowing teal beacon halo behind boat
        p.shader = RadialGradient(
            128f, 88f, 116f,
            intArrayOf(Color.argb(180, 62, 232, 224), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        c.drawCircle(128f, 88f, 116f, p)
        p.shader = null
        // Boat hull
        p.color = Color.rgb(220, 226, 232)
        c.drawRoundRect(22f, 106f, 234f, 162f, 26f, 26f, p)
        // Racing crimson rescue stripe
        p.color = Color.rgb(206, 38, 46)
        c.drawRect(30f, 124f, 226f, 138f, p)
        // Cabin & tinted windshield
        p.color = Color.rgb(42, 54, 68)
        c.drawRoundRect(68f, 64f, 188f, 112f, 16f, 16f, p)
        p.color = Color.rgb(108, 212, 234)
        c.drawRoundRect(82f, 74f, 174f, 100f, 8f, 8f, p)
        // Flashing rescue beacon on roof
        p.color = Color.rgb(255, 224, 96)
        c.drawCircle(128f, 56f, 10f, p)
        p.color = Color.rgb(16, 22, 30)
        p.textSize = 18f
        p.isFakeBoldText = true
        p.textAlign = Paint.Align.CENTER
        c.drawText("RESCUE 04", 128f, 154f, p)
        return bmp
    }

    /**
     * Generates creaking timber / concrete 3D staircase tread texture with visible nosing strips
     * and dried blood bootprints so Up & Down stairwells stand out clearly in flashlight cones.
     */
    fun createStairTexture(theme: CorridorTheme): Bitmap {
        val bmp = Bitmap.createBitmap(TEX_SIZE, TEX_SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(theme.ordinal * 3137 + 91)

        c.drawColor(Color.rgb(78, 56, 40))
        for (y in 0 until TEX_SIZE step 32) {
            val shade = rng.nextInt(-8, 9)
            p.color = Color.rgb(88 + shade, 64 + shade, 46 + shade)
            c.drawRect(0f, y.toFloat(), 256f, (y + 26).toFloat(), p)
            // High-visibility weathered amber/rust tread nosing line for clear depth cue
            p.color = Color.rgb(186, 138, 62)
            c.drawRect(0f, (y + 22).toFloat(), 256f, (y + 26).toFloat(), p)
            // Deep riser shadow
            p.color = Color.rgb(26, 18, 14)
            c.drawRect(0f, (y + 26).toFloat(), 256f, (y + 32).toFloat(), p)
        }
        // Iron banister trim on edges
        p.color = Color.rgb(34, 36, 40)
        c.drawRect(0f, 0f, 14f, 256f, p)
        c.drawRect(242f, 0f, 256f, 256f, p)

        // Subtle dried blood streaks climbing the steps
        p.color = Color.argb(128, 138, 14, 20)
        c.drawOval(94f, 38f, 122f, 78f, p)
        c.drawOval(132f, 118f, 162f, 160f, p)
        c.drawOval(98f, 188f, 130f, 232f, p)
        addSurfaceNoise(bmp, rng, 10)
        return bmp
    }

    /** Folded S.S. Georgie-style newspaper Paper Boat floating in Derry rainwater. */
    fun createPaperBoatTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            64f, 68f, 56f,
            intArrayOf(Color.argb(190, 168, 224, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        c.drawCircle(64f, 68f, 56f, p)
        p.shader = null
        // Paper boat hull & center sail triangle
        p.color = Color.rgb(236, 232, 220)
        val hull = android.graphics.Path().apply {
            moveTo(16f, 72f)
            lineTo(112f, 72f)
            lineTo(92f, 102f)
            lineTo(36f, 102f)
            close()
        }
        c.drawPath(hull, p)
        p.color = Color.rgb(218, 214, 200)
        val sail = android.graphics.Path().apply {
            moveTo(38f, 72f)
            lineTo(64f, 26f)
            lineTo(90f, 72f)
            close()
        }
        c.drawPath(sail, p)
        p.color = Color.rgb(168, 34, 42)
        p.textSize = 11f
        p.isFakeBoldText = true
        p.textAlign = Paint.Align.CENTER
        c.drawText("GEORGIE", 64f, 92f, p)
        return bmp
    }

    /** Pitch-black Derry curb Storm Drain grate with glowing Pennywise eyes inside! */
    fun createStormDrainTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(34, 38, 44)
        c.drawRoundRect(8f, 24f, 120f, 112f, 8f, 8f, p)
        p.color = Color.rgb(6, 7, 10)
        c.drawRect(18f, 44f, 110f, 100f, p)
        // Iron storm grate bars
        p.color = Color.rgb(48, 54, 60)
        for (x in 28..100 step 16) {
            c.drawRect(x.toFloat(), 44f, (x + 5).toFloat(), 100f, p)
        }
        // Glowing amber-yellow Pennywise eyes inside the pitch-black drain!
        p.shader = RadialGradient(48f, 72f, 16f, Color.rgb(255, 224, 64), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(48f, 72f, 16f, p)
        p.shader = RadialGradient(80f, 72f, 16f, Color.rgb(255, 224, 64), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(80f, 72f, 16f, p)
        p.shader = null
        p.color = Color.rgb(255, 244, 156)
        c.drawCircle(48f, 72f, 4.5f, p)
        c.drawCircle(80f, 72f, 4.5f, p)
        return bmp
    }

    /** Eerie USA Hospital / Mall Mannequin standing stiffly in red-strobe corridors. */
    fun createMannequinTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(192, 384, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = 96f
        p.color = Color.rgb(198, 192, 184)
        c.drawOval(cx - 26f, 18f, cx + 26f, 76f, p)
        c.drawRect(cx - 10f, 74f, cx + 10f, 98f, p)
        c.drawRoundRect(cx - 42f, 96f, cx + 42f, 212f, 18f, 18f, p)
        // Stiff slightly posed mannequin arms & legs
        c.drawRoundRect(cx - 60f, 102f, cx - 40f, 208f, 10f, 10f, p)
        c.drawRoundRect(cx + 40f, 102f, cx + 66f, 196f, 10f, 10f, p)
        c.drawRoundRect(cx - 32f, 212f, cx - 8f, 366f, 10f, 10f, p)
        c.drawRoundRect(cx + 8f, 212f, cx + 32f, 366f, 10f, 10f, p)
        // Blank hollow painted eyes & cracked face shadow
        p.color = Color.rgb(42, 38, 38)
        c.drawCircle(cx - 10f, 44f, 3.5f, p)
        c.drawCircle(cx + 10f, 44f, 3.5f, p)
        p.strokeWidth = 2f
        c.drawLine(cx + 6f, 24f, cx + 14f, 58f, p)
        return bmp
    }

    /** Security Office glowing green/cyan CCTV Console monitor for Episode 4. */
    fun createCctvMonitorTexture(): Bitmap {
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(34, 40, 46)
        c.drawRoundRect(16f, 22f, 112f, 96f, 8f, 8f, p)
        p.color = Color.rgb(12, 34, 30)
        c.drawRect(24f, 30f, 104f, 86f, p)
        p.color = Color.rgb(52, 232, 168)
        p.textSize = 16f
        p.isFakeBoldText = true
        p.textAlign = Paint.Align.CENTER
        c.drawText("CCTV", 64f, 58f, p)
        p.textSize = 11f
        c.drawText("CAM-01", 64f, 76f, p)
        p.color = Color.rgb(220, 44, 54)
        c.drawCircle(94f, 38f, 4f, p)
        return bmp
    }
}
