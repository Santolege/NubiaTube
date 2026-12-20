package com.nubiatube.app.stream

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class StreamOverlayTheme(
    val id: String,
    val titleRu: String,
    val isAnimated: Boolean
) {
    NONE("none", "Без оформления (Выкл)", false),
    NEW_YEAR_SPRUCE_SNOW("ny_spruce_snow", "🎄 Еловые ветки, игрушки и мелкий снег", true),
    NEW_YEAR_SNOWFLAKES("ny_snowflakes", "❄️ Снежная метель (летящие снежинки)", true),
    NEW_YEAR_GARLAND("ny_garland", "✨ Новогодняя гирлянда и золотые искры", true),
    NEW_YEAR_INTERACTIVE_DRIFT("ny_interactive_drift", "⛄ Интерактивный сугроб (смахивай рукой!)", true),
    NEON_CYBER("neon_cyber", "🎮 Неон / Киберпанк (пульсация)", true),
    FIRE_LIVE("fire_live", "🔥 Огненный эфир (искры снизу)", true),
    CINEMA_FRAME("cinema_frame", "🎬 Студийная рамка (видоискатель)", false);

    companion object {
        fun fromId(id: String?): StreamOverlayTheme =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

class StreamThemeRenderer(
    private val width: Int,
    private val height: Int
) {
    private data class Particle(
        var x: Float,
        var y: Float,
        var speedY: Float,
        var speedX: Float,
        var size: Float,
        var phase: Float,
        var rotation: Float,
        var rotSpeed: Float,
        var alpha: Int,
        var color: Int
    )

    private val workBitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(workBitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rnd = Random(2026)

    private val snowParticles = ArrayList<Particle>(68)
    private val flakeParticles = ArrayList<Particle>(32)
    private val sparkParticles = ArrayList<Particle>(40)
    private val burstParticles = ArrayList<Particle>(48)
    private var tick = 0

    // Interactive snow-drift state (0f = clear, 0.50f = half screen)
    @Volatile
    private var driftLevel = 0.02f
    @Volatile
    private var targetDriftLevel = 0.02f
    @Volatile
    private var driftPausedUntilMs = 0L
    @Volatile
    private var lastWaveMs = 0L

    fun onHandWave(directionSign: Float = 1f) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastWaveMs < 280L) return
        lastWaveMs = now
        if (targetDriftLevel <= 0.01f && driftLevel <= 0.01f) {
            driftPausedUntilMs = now + 10_000L
            return
        }
        // Gradual, smooth clearing (~8-10 waves to fully clear half screen)
        targetDriftLevel = (targetDriftLevel - 0.05f).coerceAtLeast(0f)
        if (targetDriftLevel <= 0.01f) {
            targetDriftLevel = 0f
            // 10 seconds clear cooldown before snow starts piling up again
            driftPausedUntilMs = now + 10_000L
        }
        // Spawn swirling carved snowflakes + fluffy puffs from the crest
        val topY = height * (1f - driftLevel.coerceAtLeast(0.06f))
        synchronized(burstParticles) {
            repeat(14) { idx ->
                if (burstParticles.size < 55) {
                    burstParticles.add(
                        Particle(
                            x = rnd.nextFloat() * width,
                            y = topY + (rnd.nextFloat() - 0.35f) * 32f,
                            speedY = -(2.4f + rnd.nextFloat() * 4.5f),
                            speedX = directionSign * (2.5f + rnd.nextFloat() * 5.5f) * (if (rnd.nextBoolean()) 1f else -0.7f),
                            size = if (idx % 2 == 0) 6f + rnd.nextFloat() * 6f else 2.5f + rnd.nextFloat() * 4f,
                            phase = rnd.nextFloat() * 6.28f,
                            rotation = rnd.nextFloat() * 360f,
                            rotSpeed = (rnd.nextFloat() - 0.5f) * 9f,
                            alpha = 230,
                            color = if (idx % 3 == 0) Color.parseColor("#D8F3FF") else Color.WHITE
                        )
                    )
                }
            }
        }
    }

    init {
        initParticles()
    }

    private fun initParticles() {
        snowParticles.clear()
        repeat(68) {
            snowParticles.add(
                Particle(
                    x = rnd.nextFloat() * width,
                    y = rnd.nextFloat() * height,
                    speedY = 1.6f + rnd.nextFloat() * 3.2f,
                    speedX = (rnd.nextFloat() - 0.5f) * 0.9f,
                    size = 1.8f + rnd.nextFloat() * 3.2f,
                    phase = rnd.nextFloat() * 6.28f,
                    rotation = 0f,
                    rotSpeed = 0f,
                    alpha = 155 + rnd.nextInt(100),
                    color = Color.WHITE
                )
            )
        }

        flakeParticles.clear()
        repeat(30) {
            flakeParticles.add(
                Particle(
                    x = rnd.nextFloat() * width,
                    y = rnd.nextFloat() * height,
                    speedY = 1.4f + rnd.nextFloat() * 2.6f,
                    speedX = (rnd.nextFloat() - 0.5f) * 1.4f,
                    size = 6f + rnd.nextFloat() * 11f,
                    phase = rnd.nextFloat() * 6.28f,
                    rotation = rnd.nextFloat() * 360f,
                    rotSpeed = (rnd.nextFloat() - 0.5f) * 5.5f,
                    alpha = 170 + rnd.nextInt(85),
                    color = if (it % 3 == 0) Color.parseColor("#CCF0FF") else Color.WHITE
                )
            )
        }

        sparkParticles.clear()
        val goldColors = intArrayOf(
            Color.parseColor("#FFD54F"),
            Color.parseColor("#FFAB00"),
            Color.parseColor("#FF5252"),
            Color.parseColor("#FFF59D")
        )
        repeat(40) {
            sparkParticles.add(
                Particle(
                    x = rnd.nextFloat() * width,
                    y = rnd.nextFloat() * height,
                    speedY = 1.8f + rnd.nextFloat() * 3.5f,
                    speedX = (rnd.nextFloat() - 0.5f) * 1.5f,
                    size = 2.0f + rnd.nextFloat() * 3.8f,
                    phase = rnd.nextFloat() * 6.28f,
                    rotation = 0f,
                    rotSpeed = 0f,
                    alpha = 170 + rnd.nextInt(85),
                    color = goldColors[it % goldColors.size]
                )
            )
        }
    }

    fun renderFrame(theme: StreamOverlayTheme): Bitmap {
        tick++
        workBitmap.eraseColor(Color.TRANSPARENT)
        when (theme) {
            StreamOverlayTheme.NONE -> Unit
            StreamOverlayTheme.NEW_YEAR_SPRUCE_SNOW -> drawSpruceAndSnow()
            StreamOverlayTheme.NEW_YEAR_SNOWFLAKES -> drawSnowflakesBlizzard()
            StreamOverlayTheme.NEW_YEAR_GARLAND -> drawGarlandAndGold()
            StreamOverlayTheme.NEW_YEAR_INTERACTIVE_DRIFT -> drawInteractiveSnowDrift()
            StreamOverlayTheme.NEON_CYBER -> drawNeonCyber()
            StreamOverlayTheme.FIRE_LIVE -> drawFireLive()
            StreamOverlayTheme.CINEMA_FRAME -> drawCinemaFrame()
        }
        return workBitmap.copy(Bitmap.Config.ARGB_8888, false)
    }

    // 1. 🎄 Spruce branches with ornaments + fine falling snow
    private fun drawSpruceAndSnow() {
        val w = width.toFloat()
        val h = height.toFloat()

        // Falling fine snow across the whole screen
        paint.style = Paint.Style.FILL
        for (p in snowParticles) {
            p.y += p.speedY
            p.x += p.speedX + sin(tick * 0.08 + p.phase).toFloat() * 0.7f
            if (p.y > h + 6f) {
                p.y = -6f
                p.x = rnd.nextFloat() * w
            }
            if (p.x < -6f) p.x = w + 6f
            if (p.x > w + 6f) p.x = -6f
            paint.color = Color.argb(p.alpha, 255, 255, 255)
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }

        // Top-left & Top-right spruce branches
        drawSpruceCorner(0f, 0f, 1f, 1f)
        drawSpruceCorner(w, 0f, -1f, 1f)
        // Bottom-left & Bottom-right spruce branches
        drawSpruceCorner(0f, h, 1f, -1f)
        drawSpruceCorner(w, h, -1f, -1f)

        // Subtle frosty border glow
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = Color.argb(120, 210, 245, 255)
        canvas.drawRect(2f, 2f, w - 2f, h - 2f, paint)
    }

    private fun drawSpruceCorner(cx: Float, cy: Float, dirX: Float, dirY: Float) {
        val armLen = minOf(width, height) * 0.34f
        // Draw 3 layered boughs radiating from corner
        val angles = floatArrayOf(12f, 38f, 68f)
        val greens = intArrayOf(
            Color.parseColor("#0B4F24"),
            Color.parseColor("#146B33"),
            Color.parseColor("#1E8742")
        )
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND

        for (b in angles.indices) {
            val rad = Math.toRadians(angles[b].toDouble())
            val ex = cx + dirX * (cos(rad) * armLen).toFloat()
            val ey = cy + dirY * (sin(rad) * armLen).toFloat()

            // Main twig
            paint.color = Color.parseColor("#3E2723")
            paint.strokeWidth = 4f
            canvas.drawLine(cx, cy, ex, ey, paint)

            // Needles along twig
            paint.color = greens[b % greens.size]
            paint.strokeWidth = 3f
            val steps = 11
            for (s in 1..steps) {
                val t = s / steps.toFloat()
                val bx = cx + (ex - cx) * t
                val by = cy + (ey - cy) * t
                val needleLen = (14f + (1f - t) * 12f)
                val perp1 = rad + 0.85
                val perp2 = rad - 0.85
                canvas.drawLine(
                    bx, by,
                    bx + dirX * (cos(perp1) * needleLen).toFloat(),
                    by + dirY * (sin(perp1) * needleLen).toFloat(),
                    paint
                )
                canvas.drawLine(
                    bx, by,
                    bx + dirX * (cos(perp2) * needleLen).toFloat(),
                    by + dirY * (sin(perp2) * needleLen).toFloat(),
                    paint
                )
            }
        }

        // Christmas baubles (ornaments)
        val ornamentColors = intArrayOf(
            Color.parseColor("#E53935"),
            Color.parseColor("#FFB300"),
            Color.parseColor("#29B6F6")
        )
        val offsets = arrayOf(
            Pair(0.24f, 0.08f),
            Pair(0.11f, 0.22f),
            Pair(0.21f, 0.19f)
        )
        paint.style = Paint.Style.FILL
        for (i in offsets.indices) {
            val ox = cx + dirX * armLen * offsets[i].first * 3.2f
            val oy = cy + dirY * armLen * offsets[i].second * 3.2f
            val r = 9.5f - i * 1.2f
            paint.color = ornamentColors[i]
            canvas.drawCircle(ox, oy, r, paint)
            // Gloss highlight
            paint.color = Color.argb(180, 255, 255, 255)
            canvas.drawCircle(ox - r * 0.3f, oy - r * 0.3f, r * 0.28f, paint)
        }

        // Twinkling fairy light dots
        val blink = (sin(tick * 0.35 + cx + cy) * 0.5 + 0.5).toFloat()
        val glowAlpha = (120 + blink * 135).toInt().coerceIn(0, 255)
        paint.color = Color.argb(glowAlpha, 255, 241, 118)
        canvas.drawCircle(cx + dirX * armLen * 0.45f, cy + dirY * armLen * 0.28f, 4.5f, paint)
        paint.color = Color.argb(255 - glowAlpha / 2, 255, 82, 82)
        canvas.drawCircle(cx + dirX * armLen * 0.22f, cy + dirY * armLen * 0.52f, 4.2f, paint)
    }

    // 2. ❄️ Flying carved snowflakes + icy frost edges
    private fun drawSnowflakesBlizzard() {
        val w = width.toFloat()
        val h = height.toFloat()

        // Frosty translucent vignette edges
        val borderThick = minOf(w, h) * 0.055f
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, 0f, 0f, borderThick, Color.argb(135, 179, 229, 252), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, borderThick, paint)
        paint.shader = LinearGradient(0f, h, 0f, h - borderThick, Color.argb(135, 179, 229, 252), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h - borderThick, w, h, paint)
        paint.shader = LinearGradient(0f, 0f, borderThick, 0f, Color.argb(115, 179, 229, 252), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, borderThick, h, paint)
        paint.shader = LinearGradient(w, 0f, w - borderThick, 0f, Color.argb(115, 179, 229, 252), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawRect(w - borderThick, 0f, w, h, paint)
        paint.shader = null

        // Rotating 6-arm snowflakes
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (p in flakeParticles) {
            p.y += p.speedY
            p.x += p.speedX + sin(tick * 0.06 + p.phase).toFloat() * 1.4f
            p.rotation += p.rotSpeed
            if (p.y > h + p.size) {
                p.y = -p.size
                p.x = rnd.nextFloat() * w
            }
            if (p.x < -p.size) p.x = w + p.size
            if (p.x > w + p.size) p.x = -p.size
            drawDetailedSnowflake(p.x, p.y, p.size, p.rotation, p.alpha, p.color)
        }
    }

    private fun drawSnowflake(cx: Float, cy: Float, radius: Float, angleDeg: Float, alpha: Int, color: Int) {
        paint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        paint.strokeWidth = (radius * 0.14f).coerceAtLeast(1.3f)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(angleDeg)
        for (i in 0 until 6) {
            val a = i * (PI / 3.0)
            val ex = (cos(a) * radius).toFloat()
            val ey = (sin(a) * radius).toFloat()
            canvas.drawLine(0f, 0f, ex, ey, paint)
            // Small side branches on each arm
            val bx = ex * 0.6f
            val by = ey * 0.6f
            val branchLen = radius * 0.32f
            canvas.drawLine(bx, by, bx + (cos(a + 0.65) * branchLen).toFloat(), by + (sin(a + 0.65) * branchLen).toFloat(), paint)
            canvas.drawLine(bx, by, bx + (cos(a - 0.65) * branchLen).toFloat(), by + (sin(a - 0.65) * branchLen).toFloat(), paint)
        }
        canvas.restore()
    }

    // 3. ✨ Festive glowing garland around top/sides + falling gold sparkles
    private fun drawGarlandAndGold() {
        val w = width.toFloat()
        val h = height.toFloat()

        // Falling gold confetti sparkles
        paint.style = Paint.Style.FILL
        for (p in sparkParticles) {
            p.y += p.speedY * 0.85f
            p.x += sin(tick * 0.09 + p.phase).toFloat() * 1.1f
            if (p.y > h + 6f) {
                p.y = -6f
                p.x = rnd.nextFloat() * w
            }
            val shimmer = (0.55f + 0.45f * sin(tick * 0.35 + p.phase).toFloat())
            val a = (p.alpha * shimmer).toInt().coerceIn(40, 255)
            paint.color = Color.argb(a, Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }

        // Top draped garland wire
        val wirePath = Path()
        val sag = 26f
        wirePath.moveTo(0f, 8f)
        wirePath.quadTo(w * 0.25f, sag + 14f, w * 0.5f, 10f)
        wirePath.quadTo(w * 0.75f, sag + 14f, w, 8f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.argb(210, 35, 35, 35)
        canvas.drawPath(wirePath, paint)

        // Glowing colorful bulbs along top & bottom
        val bulbColors = intArrayOf(
            Color.parseColor("#FF1744"),
            Color.parseColor("#FFD600"),
            Color.parseColor("#00E676"),
            Color.parseColor("#2979FF"),
            Color.parseColor("#FF9100")
        )
        val count = 13
        paint.style = Paint.Style.FILL
        for (i in 0 until count) {
            val t = (i + 0.5f) / count.toFloat()
            val bx = w * t
            val wave = sin(t * PI * 2.0).toFloat()
            val by = 12f + kotlin.math.abs(wave) * sag
            val c = bulbColors[i % bulbColors.size]
            val pulse = (0.55f + 0.45f * sin(tick * 0.32 + i * 1.1).toFloat())

            // Outer halo
            paint.shader = RadialGradient(
                bx, by, 18f * pulse,
                Color.argb((150 * pulse).toInt(), Color.red(c), Color.green(c), Color.blue(c)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx, by, 18f * pulse, paint)
            paint.shader = null

            // Bulb core
            paint.color = c
            canvas.drawCircle(bx, by, 5.5f, paint)
            paint.color = Color.argb(210, 255, 255, 255)
            canvas.drawCircle(bx - 1.5f, by - 1.5f, 1.8f, paint)
        }
    }

    // 3b. ⛄ Interactive Snow Drift (slowly piles up to 50% screen, wave hand to sweep away gradually, 10s cycle)
    private fun drawInteractiveSnowDrift() {
        val w = width.toFloat()
        val h = height.toFloat()
        val now = android.os.SystemClock.elapsedRealtime()

        // Gentle, natural accumulation (~45s to reach 50% height) unless in 10s clear cooldown
        if (now >= driftPausedUntilMs && now - lastWaveMs > 900L) {
            targetDriftLevel = (targetDriftLevel + 0.00095f).coerceAtMost(0.50f)
        }
        // Smooth interpolation so both growing and sweeping look silky-smooth
        driftLevel += (targetDriftLevel - driftLevel) * 0.16f
        if (driftLevel < 0.002f && targetDriftLevel == 0f) driftLevel = 0f

        // Soft frosty mist at very top edge
        val topMist = h * 0.055f
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, topMist,
            Color.argb(95, 200, 236, 255),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, topMist, paint)
        paint.shader = null

        val floorY = h * (1f - driftLevel) + 14f

        // 1) Fine glowing snow dust (background depth layer)
        paint.style = Paint.Style.FILL
        for (i in 0 until snowParticles.size / 2) {
            val p = snowParticles[i]
            p.y += p.speedY * 0.7f
            p.x += p.speedX * 0.6f + sin(tick * 0.05 + p.phase).toFloat() * 0.7f
            if (p.y > floorY) {
                p.y = -6f
                p.x = rnd.nextFloat() * w
            }
            if (p.x < -6f) p.x = w + 6f
            if (p.x > w + 6f) p.x = -6f
            paint.color = Color.argb((p.alpha * 0.75f).toInt(), 235, 248, 255)
            canvas.drawCircle(p.x, p.y, p.size * 0.85f, paint)
        }

        // 2) Beautiful carved rotating 6-arm snowflakes with soft halo
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (p in flakeParticles) {
            p.y += p.speedY * 0.8f
            p.x += p.speedX * 0.7f + sin(tick * 0.055 + p.phase).toFloat() * 1.3f
            p.rotation += p.rotSpeed * 0.85f
            if (p.y > floorY) {
                p.y = -p.size
                p.x = rnd.nextFloat() * w
            }
            if (p.x < -p.size) p.x = w + p.size
            if (p.x > w + p.size) p.x = -p.size
            drawDetailedSnowflake(p.x, p.y, p.size, p.rotation, p.alpha, p.color)
        }

        // 3) 3-layer fluffy sculpted snow drift at bottom (up to 50% screen height)
        if (driftLevel > 0.004f) {
            val baseTopY = h * (1f - driftLevel)
            paint.style = Paint.Style.FILL

            // Layer A (far back icy-blue ridge)
            drawSmoothSnowWave(
                baseY = baseTopY - 6f,
                amp1 = 15f, freq1 = 2.1f, phase1 = 0.4f,
                amp2 = 7f, freq2 = 4.3f, phase2 = tick * 0.012f,
                topColor = Color.argb(200, 195, 228, 252),
                bottomColor = Color.argb(235, 155, 204, 240)
            )

            // Layer B (mid soft powder ridge)
            drawSmoothSnowWave(
                baseY = baseTopY + 8f,
                amp1 = 13f, freq1 = 2.6f, phase1 = 2.1f,
                amp2 = 6f, freq2 = 5.1f, phase2 = -tick * 0.015f,
                topColor = Color.argb(235, 232, 245, 255),
                bottomColor = Color.argb(248, 200, 228, 248)
            )

            // Layer C (front bright fluffy snow bank)
            val frontPath = drawSmoothSnowWave(
                baseY = baseTopY + 20f,
                amp1 = 11f, freq1 = 1.9f, phase1 = 4.0f,
                amp2 = 5f, freq2 = 3.8f, phase2 = tick * 0.01f,
                topColor = Color.argb(252, 255, 255, 255),
                bottomColor = Color.argb(255, 232, 244, 255)
            )

            // Bright crisp highlight rim along the front crest
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            paint.color = Color.argb(235, 255, 255, 255)
            canvas.drawPath(frontPath, paint)

            // Twinkling ice crystal sparkles on the snow bank
            paint.style = Paint.Style.FILL
            val sparkleCount = (driftLevel * 44).toInt().coerceIn(4, 24)
            for (s in 0 until sparkleCount) {
                val sx = ((s * 97 + 23) % 100) / 100f * w
                val sy = baseTopY + 26f + (((s * 53 + 17) % 100) / 100f) * (h - baseTopY - 30f).coerceAtLeast(10f)
                val twinkle = (sin(tick * 0.28 + s * 1.7) * 0.5 + 0.5).toFloat()
                if (twinkle > 0.55f) {
                    val sa = ((twinkle - 0.55f) / 0.45f * 240f).toInt().coerceIn(0, 240)
                    val sr = 1.6f + twinkle * 2.2f
                    paint.color = Color.argb(sa, 255, 255, 255)
                    canvas.drawCircle(sx, sy, sr, paint)
                    paint.color = Color.argb(sa / 2, 180, 235, 255)
                    canvas.drawCircle(sx, sy, sr * 2.0f, paint)
                }
            }
        }

        // 4) Swept-away swirling snowflakes & snow puffs
        synchronized(burstParticles) {
            val iter = burstParticles.iterator()
            while (iter.hasNext()) {
                val bp = iter.next()
                bp.x += bp.speedX
                bp.y += bp.speedY
                bp.speedY += 0.22f
                bp.speedX *= 0.97f
                bp.rotation += bp.rotSpeed
                bp.alpha -= 9
                if (bp.alpha <= 10 || bp.x < -24f || bp.x > w + 24f || bp.y > h + 24f) {
                    iter.remove()
                } else if (bp.size >= 5.5f) {
                    paint.style = Paint.Style.STROKE
                    drawDetailedSnowflake(bp.x, bp.y, bp.size, bp.rotation, bp.alpha, bp.color)
                } else {
                    paint.style = Paint.Style.FILL
                    paint.color = Color.argb(bp.alpha, 255, 255, 255)
                    canvas.drawCircle(bp.x, bp.y, bp.size, paint)
                }
            }
        }
    }

    private fun drawSmoothSnowWave(
        baseY: Float,
        amp1: Float, freq1: Float, phase1: Float,
        amp2: Float, freq2: Float, phase2: Float,
        topColor: Int,
        bottomColor: Int
    ): Path {
        val w = width.toFloat()
        val h = height.toFloat()
        val path = Path()
        val segs = 28
        path.moveTo(0f, h)
        var prevX = 0f
        var prevY = baseY + sin(phase1.toDouble()).toFloat() * amp1 + cos(phase2.toDouble()).toFloat() * amp2
        path.lineTo(prevX, prevY)
        for (i in 1..segs) {
            val t = i / segs.toFloat()
            val x = w * t
            val y = baseY +
                sin((t * PI * freq1 + phase1)).toFloat() * amp1 +
                cos((t * PI * freq2 + phase2)).toFloat() * amp2
            val midX = (prevX + x) * 0.5f
            val midY = (prevY + y) * 0.5f
            path.quadTo(prevX, prevY, midX, midY)
            prevX = x
            prevY = y
        }
        path.lineTo(w, prevY)
        path.lineTo(w, h)
        path.close()
        paint.shader = LinearGradient(0f, baseY - amp1, 0f, h, topColor, bottomColor, Shader.TileMode.CLAMP)
        canvas.drawPath(path, paint)
        paint.shader = null
        return path
    }

    private fun drawDetailedSnowflake(cx: Float, cy: Float, radius: Float, angleDeg: Float, alpha: Int, color: Int) {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        // Soft icy glow behind snowflake
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((alpha * 0.22f).toInt(), r, g, b)
        canvas.drawCircle(cx, cy, radius * 1.15f, paint)

        // Delicate 6-arm crystal with dual chevron branches + center crystal
        paint.style = Paint.Style.STROKE
        paint.color = Color.argb(alpha, r, g, b)
        paint.strokeWidth = (radius * 0.13f).coerceAtLeast(1.2f)
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(angleDeg)
        for (i in 0 until 6) {
            val a = i * (PI / 3.0)
            val cosA = cos(a).toFloat()
            val sinA = sin(a).toFloat()
            val ex = cosA * radius
            val ey = sinA * radius
            canvas.drawLine(0f, 0f, ex, ey, paint)

            // Outer chevron branches
            val bx1 = ex * 0.68f
            val by1 = ey * 0.68f
            val len1 = radius * 0.30f
            canvas.drawLine(bx1, by1, bx1 + (cos(a + 0.72) * len1).toFloat(), by1 + (sin(a + 0.72) * len1).toFloat(), paint)
            canvas.drawLine(bx1, by1, bx1 + (cos(a - 0.72) * len1).toFloat(), by1 + (sin(a - 0.72) * len1).toFloat(), paint)

            // Inner smaller chevron branches (for larger flakes)
            if (radius >= 8f) {
                val bx2 = ex * 0.38f
                val by2 = ey * 0.38f
                val len2 = radius * 0.22f
                canvas.drawLine(bx2, by2, bx2 + (cos(a + 0.72) * len2).toFloat(), by2 + (sin(a + 0.72) * len2).toFloat(), paint)
                canvas.drawLine(bx2, by2, bx2 + (cos(a - 0.72) * len2).toFloat(), by2 + (sin(a - 0.72) * len2).toFloat(), paint)
            }
        }
        paint.style = Paint.Style.FILL
        canvas.drawCircle(0f, 0f, radius * 0.16f, paint)
        canvas.restore()
    }

    // 4. 🎮 Cyberpunk / Neon pulsing frame
    private fun drawNeonCyber() {
        val w = width.toFloat()
        val h = height.toFloat()
        val pulse = (0.65f + 0.35f * sin(tick * 0.22).toFloat())
        val pink = Color.argb((220 * pulse).toInt(), 255, 0, 128)
        val cyan = Color.argb((220 * pulse).toInt(), 0, 229, 255)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.shader = LinearGradient(0f, 0f, w, h, pink, cyan, Shader.TileMode.CLAMP)
        canvas.drawRect(6f, 6f, w - 6f, h - 6f, paint)
        paint.shader = null

        // Glowing tech corners
        val cLen = minOf(w, h) * 0.14f
        paint.strokeWidth = 10f
        paint.color = cyan
        canvas.drawLine(10f, 10f, 10f + cLen, 10f, paint)
        canvas.drawLine(10f, 10f, 10f, 10f + cLen, paint)
        canvas.drawLine(w - 10f, h - 10f, w - 10f - cLen, h - 10f, paint)
        canvas.drawLine(w - 10f, h - 10f, w - 10f, h - 10f - cLen, paint)

        paint.color = pink
        canvas.drawLine(w - 10f, 10f, w - 10f - cLen, 10f, paint)
        canvas.drawLine(w - 10f, 10f, w - 10f, 10f + cLen, paint)
        canvas.drawLine(10f, h - 10f, 10f + cLen, h - 10f, paint)
        canvas.drawLine(10f, h - 10f, 10f, h - 10f - cLen, paint)
    }

    // 5. 🔥 Fiery Live Stream (red glow border + rising sparks)
    private fun drawFireLive() {
        val w = width.toFloat()
        val h = height.toFloat()
        val pulse = (0.65f + 0.35f * sin(tick * 0.25).toFloat())

        // Bottom warm ember glow
        val glowH = h * 0.14f
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, h, 0f, h - glowH,
            Color.argb((130 * pulse).toInt(), 255, 61, 0),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, h - glowH, w, h, paint)
        paint.shader = null

        // Rising embers
        for (p in sparkParticles) {
            p.y -= p.speedY * 1.15f
            p.x += sin(tick * 0.1 + p.phase).toFloat() * 1.3f
            if (p.y < h * 0.35f) {
                p.y = h + 4f
                p.x = rnd.nextFloat() * w
            }
            val fade = ((p.y - h * 0.35f) / (h * 0.65f)).coerceIn(0f, 1f)
            val a = (240 * fade).toInt()
            paint.color = Color.argb(a, Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }

        // Crisp crimson edge frame
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.color = Color.argb((210 * pulse).toInt(), 255, 23, 68)
        canvas.drawRect(4f, 4f, w - 4f, h - 4f, paint)
    }

    // 6. 🎬 Cinema / Studio viewfinder corners
    private fun drawCinemaFrame() {
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = 16f
        val cLen = minOf(w, h) * 0.11f

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = Color.argb(215, 255, 255, 255)

        // 4 viewfinder brackets
        canvas.drawLine(pad, pad, pad + cLen, pad, paint)
        canvas.drawLine(pad, pad, pad, pad + cLen, paint)
        canvas.drawLine(w - pad, pad, w - pad - cLen, pad, paint)
        canvas.drawLine(w - pad, pad, w - pad, pad + cLen, paint)
        canvas.drawLine(pad, h - pad, pad + cLen, h - pad, paint)
        canvas.drawLine(pad, h - pad, pad, h - pad - cLen, paint)
        canvas.drawLine(w - pad, h - pad, w - pad - cLen, h - pad, paint)
        canvas.drawLine(w - pad, h - pad, w - pad, h - pad - cLen, paint)

        // Subtle outer hairline
        paint.strokeWidth = 1.5f
        paint.color = Color.argb(90, 255, 255, 255)
        canvas.drawRect(pad * 0.5f, pad * 0.5f, w - pad * 0.5f, h - pad * 0.5f, paint)
    }

    fun release() {
        if (!workBitmap.isRecycled) workBitmap.recycle()
    }
}
