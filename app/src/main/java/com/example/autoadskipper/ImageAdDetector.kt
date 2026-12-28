package com.example.autoadskipper

import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class ImageAdDetector {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val topCornerTargets = listOf("skip", "reklamı geç", "reklami gec", "geç", "close", "kapat", ">>", "x")

    fun detectAdButton(
        bitmap: Bitmap,
        fullScreenTargets: List<String>,
        onResult: (Point?) -> Unit
    ) {
        val width = bitmap.width
        val height = bitmap.height
        val image = InputImage.fromBitmap(bitmap, 0)

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                var foundPoint: Point? = null

                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        val text = line.text.trim().lowercase()
                        val rect: Rect = line.boundingBox ?: continue

                        // 1) Anywhere on screen: user-editable custom phrases
                        if (fullScreenTargets.isNotEmpty() && fullScreenTargets.any { text.contains(it) }) {
                            foundPoint = Point(rect.centerX(), rect.centerY())
                            break
                        }

                        // 2) Top corners: skip / close buttons
                        val isTopArea = rect.centerY() < (height * 0.22)
                        val isCorner = rect.centerX() < (width * 0.25) || rect.centerX() > (width * 0.75)
                        if (isTopArea && isCorner && isTopCornerMatch(text)) {
                            foundPoint = Point(rect.centerX(), rect.centerY())
                            break
                        }
                    }
                    if (foundPoint != null) break
                }

                onResult(foundPoint)
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    private fun isTopCornerMatch(text: String): Boolean {
        return topCornerTargets.any { target ->
            text == target || (target.length > 2 && text.contains(target))
        }
    }
}
