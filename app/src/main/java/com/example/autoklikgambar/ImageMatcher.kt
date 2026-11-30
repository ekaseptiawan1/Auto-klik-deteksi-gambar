package com.example.autoklikgambar

import android.graphics.Bitmap
import android.graphics.PointF
import kotlin.math.abs
import kotlin.math.max

object ImageMatcher {
    fun find(screen: Bitmap, target: Bitmap, threshold: Float): PointF? {
        if (target.width > screen.width || target.height > screen.height) return null
        val sw = screen.width
        val sh = screen.height
        val tw = target.width
        val th = target.height
        val sp = IntArray(sw * sh)
        val tp = IntArray(tw * th)
        screen.getPixels(sp, 0, sw, 0, 0, sw, sh)
        target.getPixels(tp, 0, tw, 0, 0, tw, th)
        val points = ArrayList<Pair<Int, Int>>()
        val grid = 12
        for (gy in 0 until grid) for (gx in 0 until grid) {
            points.add(gx * (tw - 1) / (grid - 1) to gy * (th - 1) / (grid - 1))
        }
        val stepX = max(4, sw / 240)
        val stepY = max(4, sh / 420)
        var best = 0f
        var bestX = -1
        var bestY = -1
        var y = 0
        while (y <= sh - th) {
            var x = 0
            while (x <= sw - tw) {
                var diff = 0L
                for ((tx, ty) in points) {
                    val a = sp[(y + ty) * sw + x + tx]
                    val b = tp[ty * tw + tx]
                    diff += abs(android.graphics.Color.red(a) - android.graphics.Color.red(b))
                    diff += abs(android.graphics.Color.green(a) - android.graphics.Color.green(b))
                    diff += abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b))
                }
                val score = 1f - diff.toFloat() / (points.size * 3f * 255f)
                if (score > best) { best = score; bestX = x; bestY = y }
                x += stepX
            }
            y += stepY
        }
        return if (best >= threshold && bestX >= 0) PointF(bestX + tw / 2f, bestY + th / 2f) else null
    }
}
