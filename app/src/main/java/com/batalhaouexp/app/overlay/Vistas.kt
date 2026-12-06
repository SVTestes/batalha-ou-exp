package com.batalhaouexp.app.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.FrameLayout
import android.view.View

private fun Context.dp(v: Float) = v * resources.displayMetrics.density

/** A bolinha: Pokébola estilizada própria, desenhada à mão. */
class BolinhaView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()

    init {
        elevation = context.dp(6f)
        contentDescription = "Batalha ou Exp: toque para buscar"
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = minOf(w, h) / 2f - context.dp(2f)
        val cx = w / 2f
        val cy = h / 2f
        val borda = context.dp(3f)
        oval.set(cx - r, cy - r, cx + r, cy + r)
        p.style = Paint.Style.FILL
        p.color = if (isPressed) Color.parseColor("#B8270A") else Color.parseColor("#E3350D")
        canvas.drawArc(oval, 180f, 180f, true, p)
        p.color = Color.WHITE
        canvas.drawArc(oval, 0f, 180f, true, p)
        p.color = Color.parseColor("#1A1A1A")
        canvas.drawRect(cx - r, cy - borda / 2f - context.dp(1f), cx + r, cy + borda / 2f + context.dp(1f), p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = borda
        canvas.drawCircle(cx, cy, r - borda / 2f, p)
        p.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, r * 0.36f, p)
        p.color = Color.parseColor("#9FF2B8")
        canvas.drawCircle(cx, cy, r * 0.23f, p)
        p.color = Color.WHITE
        canvas.drawCircle(cx - r * 0.07f, cy - r * 0.07f, r * 0.06f, p)
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        invalidate()
    }
}

/** O "X" que aparece embaixo enquanto arrasta a bolinha. Soltar em cima fecha o serviço. */
class LixeiraView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    var ativa = false
        set(v) {
            if (field != v) {
                field = v
                scaleX = if (v) 1.25f else 1f
                scaleY = if (v) 1.25f else 1f
                invalidate()
            }
        }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f - context.dp(4f)
        p.style = Paint.Style.FILL
        p.color = if (ativa) Color.parseColor("#E3350D") else Color.parseColor("#CC1A1A1A")
        canvas.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = context.dp(2f)
        p.color = Color.WHITE
        canvas.drawCircle(cx, cy, r, p)
        p.strokeWidth = context.dp(3f)
        p.strokeCap = Paint.Cap.ROUND
        val a = r * 0.38f
        canvas.drawLine(cx - a, cy - a, cx + a, cy + a, p)
        canvas.drawLine(cx + a, cy - a, cx - a, cy + a, p)
    }
}

/** Raiz da janela do painel: captura o botão Voltar e toques fora da janela (modo compacto). */
class RaizPainel(
    context: Context,
    private val onVoltar: () -> Unit,
    private val onToqueFora: () -> Unit,
) : FrameLayout(context) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onToqueFora()
            return true
        }
        return super.dispatchTouchEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onVoltar()
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
