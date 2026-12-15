package com.astra.assistant

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.sin
import kotlin.math.min

// Астра: анимированная героиня (коса, синие глаза, белое худи с мятными лямками).
// Умеет: покачивается, моргает, следит взглядом за пальцем,
// машет рукой, подпрыгивает от радости, шевелит ртом когда говорит.
class AstraView(context: Context) : View(context) {

    var talking = false
    var mood: AstraModel.Mood = AstraModel.Mood.CALM

    private var waveStart = 0L
    private var jumpStart = 0L
    private var lastBlink = System.currentTimeMillis()
    private var blinkT = 0f            // 0 = глаза открыты, 1 = закрыты
    private var lookX = 0.5f           // куда смотрит (0..1)
    private var lookY = 0.5f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    fun wave() { waveStart = System.currentTimeMillis() }
    fun jump() { jumpStart = System.currentTimeMillis() }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN ||
            e.action == MotionEvent.ACTION_MOVE) {
            lookX = e.x / width
            lookY = e.y / height
        } else if (e.action == MotionEvent.ACTION_UP) {
            // тапнула Амира — радуется
            jump(); wave()
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = System.currentTimeMillis()
        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2f
        val scale = min(w, h) / 900f
        val groundY = h * 0.80f

        // прыжок радости
        var jump = 0f
        val jt = (now - jumpStart) / 700f
        if (jumpStart > 0 && jt < 1f) jump = -(70f * scale) * sin(jt * Math.PI).toFloat()

        // живое покачивание в покое
        val sway = (sin(now / 900.0) * 9.0).toFloat() * scale
        val bob = (sin(now / 1300.0) * 5.0).toFloat() * scale

        // моргание: раз в 3-5 секунд
        if (now - lastBlink > 3000 && now - lastBlink < 3180) {
            blinkT = sin((now - lastBlink - 3000) / 180.0 * Math.PI).toFloat()
        } else if (now - lastBlink >= 3180) {
            blinkT = 0f; lastBlink = now
        }

        canvas.drawColor(Color.rgb(24, 24, 38))

        // мягкое свечение позади героини
        p.shader = null
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 120, 200, 255)
        }
        canvas.drawCircle(cx, groundY - 480f * scale, 360f * scale, glow)

        canvas.save()
        canvas.translate(cx + sway, groundY + jump + bob)
        drawLegs(canvas, scale, now)
        drawBody(canvas, scale)
        drawArms(canvas, scale, now)
        drawHead(canvas, scale, now)
        canvas.restore()

        postInvalidateOnAnimation()
    }

    private fun drawLegs(canvas: Canvas, s: Float, now: Long) {
        val swing = (sin(now / 1100.0) * 6.0).toFloat() * s
        p.style = Paint.Style.FILL
        p.color = Color.rgb(40, 38, 55)
        // две ноги
        canvas.drawRoundRect(RectF(-34f * s, -180f * s, -8f * s, 8f * s + swing), 14f * s, 14f * s, p)
        canvas.drawRoundRect(RectF(8f * s, -180f * s, 34f * s, 8f * s - swing), 14f * s, 14f * s, p)
        // кроссовки
        p.color = Color.rgb(235, 235, 245)
        canvas.drawRoundRect(RectF(-46f * s, 0f * s + swing, 4f * s, 26f * s + swing), 12f * s, 12f * s, p)
        canvas.drawRoundRect(RectF(-4f * s, 0f * s - swing, 46f * s, 26f * s - swing), 12f * s, 12f * s, p)
    }

    private fun drawBody(canvas: Canvas, s: Float) {
        // черная кофта под худи
        p.color = Color.rgb(28, 28, 40)
        canvas.drawRoundRect(RectF(-92f * s, -420f * s, 92f * s, -140f * s), 40f * s, 40f * s, p)
        // белое худи
        p.color = Color.rgb(244, 244, 250)
        canvas.drawRoundRect(RectF(-104f * s, -560f * s, 104f * s, -220f * s), 56f * s, 56f * s, p)
        // мятные лямки (как на сайте)
        p.color = Color.rgb(140, 230, 200)
        canvas.drawRoundRect(RectF(-64f * s, -560f * s, -40f * s, -260f * s), 12f * s, 12f * s, p)
        canvas.drawRoundRect(RectF(40f * s, -560f * s, 64f * s, -260f * s), 12f * s, 12f * s, p)
        // карман худи
        p.color = Color.rgb(225, 225, 238)
        canvas.drawRoundRect(RectF(-58f * s, -300f * s, 58f * s, -230f * s), 24f * s, 24f * s, p)
    }

    private fun drawArms(canvas: Canvas, s: Float, now: Long) {
        val waving = (now - waveStart) < 2200 && waveStart > 0
        val waveAngle = if (waving) (sin(now / 130.0) * 30.0).toFloat() else 0f
        val idle = (sin(now / 1000.0) * 4.0).toFloat()

        // левая рука (спокойно опущена)
        p.color = Color.rgb(244, 244, 250)
        canvas.save()
        canvas.rotate(idle, -100f * s, -520f * s)
        canvas.drawRoundRect(RectF(-140f * s, -520f * s, -96f * s, -220f * s), 24f * s, 24f * s, p)
        p.color = Color.rgb(255, 226, 205) // ладошки
        canvas.drawCircle(-118f * s, -210f * s, 22f * s, p)
        canvas.restore()

        // правая рука: машет при приветствии
        canvas.save()
        canvas.rotate(-waveAngle, 100f * s, -520f * s)
        p.color = Color.rgb(244, 244, 250)
        if (waving) {
            canvas.drawRoundRect(RectF(96f * s, -760f * s, 140f * s, -480f * s), 24f * s, 24f * s, p)
            p.color = Color.rgb(255, 226, 205)
            canvas.drawCircle(118f * s, -770f * s, 22f * s, p)
        } else {
            canvas.drawRoundRect(RectF(96f * s, -520f * s, 140f * s, -220f * s), 24f * s, 24f * s, p)
            p.color = Color.rgb(255, 226, 205)
            canvas.drawCircle(118f * s, -210f * s, 22f * s, p)
        }
        canvas.restore()
    }

    private fun drawHead(canvas: Canvas, s: Float, now: Long) {
        val headY = -640f * s
        val nod = (sin(now / 1400.0) * 4.0).toFloat() * s

        // волосы сзади (светлая коса)
        p.color = Color.rgb(242, 214, 160)
        canvas.drawOval(RectF(-150f * s, headY - 130f * s + nod, 150f * s, headY + 150f * s + nod), p)
        // коса
        canvas.drawRoundRect(RectF(120f * s, headY - 20f * s, 165f * s, headY + 330f * s), 40f * s, 40f * s, p)
        p.color = Color.rgb(232, 200, 144)
        for (i in 0..4) {
            canvas.drawCircle(142f * s, headY + 40f * s + i * 65f * s, 22f * s, p)
        }

        // лицо
        p.color = Color.rgb(255, 226, 205)
        canvas.drawOval(RectF(-108f * s, headY - 90f * s + nod, 108f * s, headY + 110f * s + nod), p)

        // челка
        p.color = Color.rgb(242, 214, 160)
        val bang = Path()
        bang.moveTo(-108f * s, headY + nod)
        bang.quadTo(-40f * s, headY - 110f * s + nod, 60f * s, headY - 60f * s + nod)
        bang.quadTo(110f * s, headY - 40f * s + nod, 108f * s, headY + 10f * s + nod)
        bang.quadTo(60f * s, headY - 20f * s + nod, 0f * s, headY + 14f * s + nod)
        bang.quadTo(-60f * s, headY + 10f * s + nod, -108f * s, headY + nod)
        bang.close()
        canvas.drawPath(bang, p)
        // хвостик-торч сверху
        canvas.drawCircle(30f * s, headY - 118f * s + nod, 26f * s, p)

        // глаза: синие, моргают, следят за пальцем
        val eyeY = headY + 20f * s + nod
        val dx = (lookX - 0.5f) * 14f * s
        val dy = (lookY - 0.5f) * 10f * s
        val open = if (mood == AstraModel.Mood.HAPPY && !talking) 0.25f else (1f - blinkT)

        // если радуется - глазки-дуги (улыбка глазами)
        if (mood == AstraModel.Mood.HAPPY && open < 0.5f) {
            p.color = Color.rgb(64, 110, 200)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 7f * s
            canvas.drawArc(RectF(-84f * s, eyeY - 12f * s, -36f * s, eyeY + 14f * s), 180f, 180f, false, p)
            canvas.drawArc(RectF(36f * s, eyeY - 12f * s, 84f * s, eyeY + 14f * s), 180f, 180f, false, p)
            p.style = Paint.Style.FILL
        } else {
            // белки
            p.color = Color.WHITE
            canvas.drawOval(RectF(-84f * s, eyeY - 24f * s * open, -36f * s, eyeY + 24f * s * open), p)
            canvas.drawOval(RectF(36f * s, eyeY - 24f * s * open, 84f * s, eyeY + 24f * s * open), p)
            // радужка синяя + блик
            p.color = Color.rgb(64, 150, 230)
            canvas.drawCircle(-60f * s + dx, eyeY + dy, 15f * s * open + 0.1f, p)
            canvas.drawCircle(60f * s + dx, eyeY + dy, 15f * s * open + 0.1f, p)
            p.color = Color.rgb(20, 40, 90)
            canvas.drawCircle(-60f * s + dx, eyeY + dy, 7f * s * open + 0.1f, p)
            canvas.drawCircle(60f * s + dx, eyeY + dy, 7f * s * open + 0.1f, p)
            p.color = Color.WHITE
            canvas.drawCircle(-56f * s + dx, eyeY - 6f * s + dy, 5f * s * open + 0.1f, p)
            canvas.drawCircle(64f * s + dx, eyeY - 6f * s + dy, 5f * s * open + 0.1f, p)
        }

        // брови
        p.color = Color.rgb(220, 186, 130)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f * s
        val browUp = if (mood == AstraModel.Mood.SURPRISED) -10f else 0f
        canvas.drawArc(RectF(-88f * s, eyeY - 52f * s + browUp, -32f * s, eyeY - 20f * s + browUp), 190f, 160f, false, p)
        canvas.drawArc(RectF(32f * s, eyeY - 52f * s + browUp, 88f * s, eyeY - 20f * s + browUp), 190f, 160f, false, p)

        // рот: шевелится в такт голосу, улыбается в покое
        p.style = Paint.Style.FILL
        val mouthY = headY + 68f * s + nod
        if (talking) {
            val openAmount = (0.5 + 0.5 * sin(now / 110.0)).toFloat() * 14f * s
            p.color = Color.rgb(210, 80, 90)
            canvas.drawOval(RectF(-26f * s, mouthY - openAmount, 26f * s, mouthY + openAmount + 6f * s), p)
        } else {
            p.color = Color.rgb(210, 80, 90)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 7f * s
            val smile = if (mood == AstraModel.Mood.HAPPY) 26f else 16f
            canvas.drawArc(RectF(-34f * s, mouthY - smile * s, 34f * s, mouthY + smile * s), 20f, 140f, false, p)
        }
        p.style = Paint.Style.FILL

        // румянец
        p.color = Color.argb(70, 255, 130, 130)
        canvas.drawCircle(-82f * s, headY + 52f * s + nod, 16f * s, p)
        canvas.drawCircle(82f * s, headY + 52f * s + nod, 16f * s, p)
    }
}
