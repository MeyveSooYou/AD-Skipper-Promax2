package com.example.autoadskipper

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

object RegionMatcher {

    fun calculateSimilarityPercent(template: Bitmap, current: Bitmap): Double {
        if (template.width != current.width || template.height != current.height) {
            val scaled = Bitmap.createScaledBitmap(current, template.width, template.height, false)
            val score = comparePixels(template, scaled)
            scaled.recycle()
            return score
        }
        return comparePixels(template, current)
    }

    private fun comparePixels(a: Bitmap, b: Bitmap): Double {
        val width = a.width
        val height = a.height
        if (width == 0 || height == 0) return 0.0

        val stepX = (width / 40).coerceAtLeast(1)
        val stepY = (height / 40).coerceAtLeast(1)

        var totalSamples = 0
        var totalSimilarity = 0.0

        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val p1 = a.getPixel(x, y)
                val p2 = b.getPixel(x, y)

                val l1 = 0.299 * Color.red(p1) + 0.587 * Color.green(p1) + 0.114 * Color.blue(p1)
                val l2 = 0.299 * Color.red(p2) + 0.587 * Color.green(p2) + 0.114 * Color.blue(p2)
                val lumDiff = abs(l1 - l2) / 255.0

                val colorDiff = (abs(Color.red(p1) - Color.red(p2)) +
                        abs(Color.green(p1) - Color.green(p2)) +
                        abs(Color.blue(p1) - Color.blue(p2))) / 765.0

                val combinedDiff = (lumDiff * 0.65) + (colorDiff * 0.35)
                totalSimilarity += (1.0 - combinedDiff)
                totalSamples++
                x += stepX
            }
            y += stepY
        }

        return if (totalSamples == 0) 0.0 else (totalSimilarity / totalSamples) * 100.0
    }
}
