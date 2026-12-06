package com.pureflip.siddur;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/**
 * A solid reserved band and a small arrow at the edge of a list when there is
 * more to scroll to. No label. Content is clipped out of the band so the arrow
 * never sits on text. Drawn in the same coordinates as a ScrollView
 * {@code dispatchDraw} (content coordinates, already offset by scroll).
 */
final class ScrollCue {
    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
    private LinearGradient topShade;
    private LinearGradient bottomShade;
    private int lastBg;
    private int lastTop;
    private int lastBottom;
    private int lastFade;
    private int lastLeft;
    private int lastRight;

    ScrollCue() {
        this.arrowPaint.setStyle(Paint.Style.STROKE);
        this.arrowPaint.setStrokeCap(Paint.Cap.ROUND);
        this.arrowPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    void drawBands(Canvas c, int left, int right, int viewTop, int contentTop,
            int contentBottom, int viewBottom, boolean moreAbove, boolean moreBelow,
            int bg, int arrowColor, float fadePx, float strokePx) {
        if (bg == 0) {
            return;
        }
        this.bandPaint.setColor(bg);
        if (moreAbove && contentTop > viewTop) {
            c.drawRect(left, viewTop, right, contentTop, this.bandPaint);
            int fade = fadeHeight(fadePx, contentBottom - contentTop);
            ensure(bg, left, contentTop, right, contentBottom, fade, true);
            this.fadePaint.setShader(this.topShade);
            c.drawRect(left, contentTop, right, contentTop + fade, this.fadePaint);
            drawArrow(c, left, right, viewTop, contentTop, true, arrowColor, strokePx);
        }
        if (moreBelow && viewBottom > contentBottom) {
            c.drawRect(left, contentBottom, right, viewBottom, this.bandPaint);
            int fade = fadeHeight(fadePx, contentBottom - contentTop);
            ensure(bg, left, contentTop, right, contentBottom, fade, false);
            this.fadePaint.setShader(this.bottomShade);
            c.drawRect(left, contentBottom - fade, right, contentBottom, this.fadePaint);
            drawArrow(c, left, right, contentBottom, viewBottom, false, arrowColor, strokePx);
        }
        this.fadePaint.setShader(null);
    }

    private static int fadeHeight(float fadePx, int contentH) {
        int cap = Math.max(1, contentH / 6);
        return Math.max(1, Math.min(Math.round(fadePx), cap));
    }

    private void ensure(int bg, int left, int top, int right, int bottom, int fade, boolean above) {
        boolean same = this.lastBg == bg && this.lastLeft == left && this.lastRight == right
                && this.lastTop == top && this.lastBottom == bottom && this.lastFade == fade;
        if (same && (above ? this.topShade != null : this.bottomShade != null)) {
            return;
        }
        if (!same) {
            this.topShade = null;
            this.bottomShade = null;
            this.lastBg = bg;
            this.lastLeft = left;
            this.lastRight = right;
            this.lastTop = top;
            this.lastBottom = bottom;
            this.lastFade = fade;
        }
        int clear = bg & 0x00FFFFFF;
        if (above) {
            this.topShade = new LinearGradient(0, top, 0, top + fade, bg, clear, Shader.TileMode.CLAMP);
        } else {
            this.bottomShade = new LinearGradient(0, bottom - fade, 0, bottom, clear, bg, Shader.TileMode.CLAMP);
        }
    }

    private void drawArrow(Canvas c, int left, int right, int bandTop, int bandBottom,
            boolean up, int color, float stroke) {
        float cx = (left + right) / 2.0f;
        float mid = (bandTop + bandBottom) / 2.0f;
        float h = Math.max(3.0f, (bandBottom - bandTop) * 0.28f);
        float w = h * 1.2f;
        this.arrow.rewind();
        if (up) {
            this.arrow.moveTo(cx - w, mid + h / 2.0f);
            this.arrow.lineTo(cx, mid - h / 2.0f);
            this.arrow.lineTo(cx + w, mid + h / 2.0f);
        } else {
            this.arrow.moveTo(cx - w, mid - h / 2.0f);
            this.arrow.lineTo(cx, mid + h / 2.0f);
            this.arrow.lineTo(cx + w, mid - h / 2.0f);
        }
        this.arrowPaint.setStrokeWidth(stroke);
        this.arrowPaint.setColor(color);
        c.drawPath(this.arrow, this.arrowPaint);
    }
}
