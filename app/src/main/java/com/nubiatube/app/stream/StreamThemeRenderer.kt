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
    private var driftLevel = 0.08f
    @Volatile
    private var driftPausedUntilMs = 0L
    @Volatile
    private var lastWaveMs = 0L

    fun onHandWave(directionSign: Float = 1f) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastWaveMs < 180L) return
        lastWaveMs = now
        if (driftLevel <= 0.01f) {
            // Already clear — keep paused for 10s
            driftPausedUntilMs = now + 10_000L
            return
        }
        driftLevel = (driftLevel - 0.14f).coerceAtLeast(0f)
        if (driftLevel <= 0.01f) {
            driftLevel = 0f
            // Wait 10 seconds before snow starts piling up again
            driftPausedUntilMs = now + 10_000L
        }
        // Spawn swirling snow puff particles from the top of the drift
        val topY = height * (1f - driftLevel.coerceAtLeast(0.08f))
        synchronized(burstParticles) {
            repeat(18) {
                if (burstParticles.size < 60) {
                    burstParticles.add(
                        Particle(
                            x = rnd.nextFloat() * width,
                            y = topY + (rnd.nextFloat() - 0.3f) * 35f,
                            speedY = -(3.5f + rnd.nextFloat() * 6.5f),
                            speedX = directionSign * (3.5f + rnd.nextFloat() * 7.5f) * (if (rnd.nextBoolean()) 1f else -0.6f),
                            size = 3f + rnd.nextFloat() * 6f,
                            phase = rnd.nextFloat() * 6.28f,
                            rotation = 0f,
                            rotSpeed = 0f,
                            alpha = 235,
                            color = Color.WHITE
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
            drawSnowflake(p.x, p.y, p.size, p.rotation, p.alpha, p.color)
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

    // 3b. ⛄ Interactive Snow Drift (piles up to 50% screen, wave hand to sweep away, 10s cycle)
    private fun drawInteractiveSnowDrift() {
        val w = width.toFloat()
        val h = height.toFloat()
        val now = android.os.SystemClock.elapsedRealtime()

        // Slowly pile up snow up to 50% of screen height unless in 10s clear cooldown
        if (now >= driftPausedUntilMs && now - lastWaveMs > 700L) {
            driftLevel = (driftLevel + 0.0042f).coerceAtMost(0.50f)
        }

        // Falling snow flakes from top
        paint.style = Paint.Style.FILL
        for (p in snowParticles) {
            p.y += p.speedY * 1.15f
            p.x += p.speedX + sin(tick * 0.08 + p.phase).toFloat() * 0.9f
            val floorY = h * (1f - driftLevel) + 12f
            if (p.y > floorY) {
                p.y = -6f
                p.x = rnd.nextFloat() * w
            }
            if (p.x < -6f) p.x = w + 6f
            if (p.x > w + 6f) p.x = -6f
            paint.color = Color.argb(p.alpha, 255, 255, 255)
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }

        // Draw snow drift bank at bottom (up to 50% height) with soft wavy crest
        if (driftLevel > 0.005f) {
            val baseTopY = h * (1f - driftLevel)

            // Back blue-tinted snow layer for depth
            val backPath = Path()
            backPath.moveTo(0f, h)
            backPath.lineTo(0f, baseTopY + 10f)
            val segs = 12
            for (i in 0..segs) {
                val x = w * (i / segs.toFloat())
                val wave = sin(i * 0.75 + tick * 0.03).toFloat() * 14f - 8f
                backPath.lineTo(x, baseTopY + wave)
            }
            backPath.lineTo(w, h)
            backPath.close()
            paint.shader = LinearGradient(
                0f, baseTopY - 16f, 0f, h,
                Color.argb(230, 215, 238, 255),
                Color.argb(245, 178, 218, 248),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(backPath, paint)

            // Front bright white snow drift layer
            val frontPath = Path()
            frontPath.moveTo(0f, h)
            frontPath.lineTo(0f, baseTopY + 18f)
            for (i in 0..segs) {
                val x = w * (i / segs.toFloat())
                val wave = cos(i * 0.65 - tick * 0.025).toFloat() * 12f + 10f
                frontPath.lineTo(x, baseTopY + wave)
            }
            frontPath.lineTo(w, h)
            frontPath.close()
            paint.shader = LinearGradient(
                0f, baseTopY, 0f, h,
                Color.argb(245, 255, 255, 255),
                Color.argb(252, 232, 245, 255),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(frontPath, paint)
            paint.shader = null
        }

        // Draw swept-away snow puff particles
        synchronized(burstParticles) {
            val iter = burstParticles.iterator()
            while (iter.hasNext()) {
                val bp = iter.next()
                bp.x += bp.speedX
                bp.y += bp.speedY
                bp.speedY += 0.35f
                bp.alpha -= 14
                if (bp.alpha <= 10 || bp.x < -20f || bp.x > w + 20f || bp.y > h + 20f) {
                    iter.remove()
                } else {
                    paint.color = Color.argb(bp.alpha, 255, 255, 255)
                    canvas.drawCircle(bp.x, bp.y, bp.size, paint)
                }
            }
        }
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
