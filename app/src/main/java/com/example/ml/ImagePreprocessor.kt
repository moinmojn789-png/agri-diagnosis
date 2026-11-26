package com.example.ml

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.example.data.model.LeafTelemetry
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ImagePreprocessor {

    const val MODEL_INPUT_SIZE = 224

    /**
     * Converts CameraX ImageProxy directly into a correctly rotated Bitmap
     * without saving intermediate JPEGs to disk.
     */
    fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val rawBitmap = imageProxy.toBitmap()
        val rotation = imageProxy.imageInfo.rotationDegrees
        if (rotation == 0) return rawBitmap
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        val rotated = Bitmap.createBitmap(
            rawBitmap,
            0,
            0,
            rawBitmap.width,
            rawBitmap.height,
            matrix,
            true
        )
        if (rotated !== rawBitmap) {
            rawBitmap.recycle()
        }
        return rotated
    }

    /**
     * Center-crops the image to a square and scales to 224x224 for MobileNetV2 / MobileNetV3Small.
     */
    fun centerCropAndResize(source: Bitmap, targetSize: Int = MODEL_INPUT_SIZE): Bitmap {
        val side = min(source.width, source.height)
        val xOffset = (source.width - side) / 2
        val yOffset = (source.height - side) / 2
        val cropped = if (source.width != source.height) {
            Bitmap.createBitmap(source, xOffset, yOffset, side, side)
        } else {
            source
        }
        val resized = if (cropped.width != targetSize || cropped.height != targetSize) {
            Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        } else {
            cropped
        }
        if (cropped !== source && cropped !== resized) {
            cropped.recycle()
        }
        return resized
    }

    /**
     * Allocates a direct ByteBuffer formatted for FLOAT32 MobileNetV2/V3 ([0..1] normalized RGB)
     * or UINT8 quantized TFLite models.
     */
    fun bitmapToTensorBuffer(
        bitmap224: Bitmap,
        inputSize: Int,
        isQuantizedUint8: Boolean
    ): ByteBuffer {
        val resized = if (bitmap224.width != inputSize || bitmap224.height != inputSize) {
            Bitmap.createScaledBitmap(bitmap224, inputSize, inputSize, true)
        } else {
            bitmap224
        }
        val bytesPerChannel = if (isQuantizedUint8) 1 else 4
        val buffer = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * bytesPerChannel)
        buffer.order(ByteOrder.nativeOrder())

        val pixels = IntArray(inputSize * inputSize)
        resized.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)

        if (isQuantizedUint8) {
            for (pixel in pixels) {
                buffer.put(((pixel shr 16) and 0xFF).toByte())
                buffer.put(((pixel shr 8) and 0xFF).toByte())
                buffer.put((pixel and 0xFF).toByte())
            }
        } else {
            for (pixel in pixels) {
                val r = ((pixel shr 16) and 0xFF) / 255.0f
                val g = ((pixel shr 8) and 0xFF) / 255.0f
                val b = (pixel and 0xFF) / 255.0f
                buffer.putFloat(r)
                buffer.putFloat(g)
                buffer.putFloat(b)
            }
        }
        if (resized !== bitmap224) {
            resized.recycle()
        }
        buffer.rewind()
        return buffer
    }

    /**
     * Performs HSV leaf segmentation, background suppression, and spectral-morphological
     * symptom analysis directly on the 224x224 leaf crop.
     */
    fun extractLeafTelemetry(bitmap224: Bitmap): LeafTelemetry {
        val width = bitmap224.width
        val height = bitmap224.height
        val pixels = IntArray(width * height)
        bitmap224.getPixels(pixels, 0, width, 0, 0, width, height)

        val hsv = FloatArray(3)
        var totalSampled = 0
        var leafPixels = 0
        var healthyGreenPixels = 0
        var chlorosisYellowPixels = 0
        var rustOrangePixels = 0
        var necrosisDarkPixels = 0
        var mildewWhitePixels = 0

        // Focus slightly more on the central 80% region where the leaf blade lies
        val marginX = (width * 0.08f).toInt()
        val marginY = (height * 0.08f).toInt()

        // First pass: build coarse leaf bounding mask & count spectral signatures
        val isLeafMask = BooleanArray(width * height)
        val lumValues = FloatArray(width * height)

        for (y in marginY until (height - marginY) step 2) {
            for (x in marginX until (width - marginX) step 2) {
                val idx = y * width + x
                val px = pixels[idx]
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                Color.RGBToHSV(r, g, b, hsv)
                val h = hsv[0] // 0..360
                val s = hsv[1] // 0..1
                val v = hsv[2] // 0..1
                lumValues[idx] = v
                totalSampled++

                // Excess Green index (ExG = 2G - R - B) helps isolate foliage from dark soil
                val exG = 2 * g - r - b

                val isHealthyGreen = (h in 68f..162f && s >= 0.18f && v >= 0.14f) || (exG > 24 && g > r)
                val isChlorosisYellow = h in 40f..68f && s >= 0.28f && v >= 0.34f
                val isRustOrange = h in 14f..40f && s >= 0.42f && v >= 0.28f && r > g + 18
                val isPowderyWhite = s <= 0.16f && v >= 0.74f && r > 175 && g > 175 && b > 170

                if (isHealthyGreen) {
                    isLeafMask[idx] = true
                    leafPixels++
                    healthyGreenPixels++
                } else if (isChlorosisYellow) {
                    isLeafMask[idx] = true
                    leafPixels++
                    chlorosisYellowPixels++
                } else if (isRustOrange) {
                    isLeafMask[idx] = true
                    leafPixels++
                    rustOrangePixels++
                } else if (isPowderyWhite) {
                    // Only count white pixels as mildew if surrounded by foliage (checked in pass 2)
                    mildewWhitePixels++
                }
            }
        }

        // Second pass: detect interior dark brown/black necrotic lesions surrounded by green/yellow leaf tissue
        var validMildewPixels = 0
        var luminanceDiffSum = 0f
        var luminanceDiffCount = 0

        for (y in (marginY + 8) until (height - marginY - 8) step 2) {
            for (x in (marginX + 8) until (width - marginX - 8) step 2) {
                val idx = y * width + x
                val px = pixels[idx]
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                Color.RGBToHSV(r, g, b, hsv)
                val h = hsv[0]
                val s = hsv[1]
                val v = hsv[2]

                val hasFoliageContext = hasSurroundingLeaf(isLeafMask, width, height, x, y, radius = 14)

                if (!isLeafMask[idx] && hasFoliageContext) {
                    // Dark brown / blackish necrotic lesion inside the leaf blade
                    val isNecroticBrown = (v in 0.08f..0.46f && r >= g - 8 && (h in 10f..55f || s < 0.45f))
                    val isWhiteSpot = (s <= 0.18f && v >= 0.72f)
                    if (isNecroticBrown) {
                        isLeafMask[idx] = true
                        leafPixels++
                        necrosisDarkPixels++
                    } else if (isWhiteSpot) {
                        isLeafMask[idx] = true
                        leafPixels++
                        validMildewPixels++
                    }
                }

                if (isLeafMask[idx]) {
                    val rightIdx = y * width + (x + 2)
                    if (isLeafMask[rightIdx]) {
                        luminanceDiffSum += abs(lumValues[idx] - lumValues[rightIdx])
                        luminanceDiffCount++
                    }
                }
            }
        }

        val safeTotal = totalSampled.coerceAtLeast(1)
        val safeLeaf = leafPixels.coerceAtLeast(1)

        val leafCoveragePct = ((leafPixels * 100f) / safeTotal).roundToInt().coerceIn(0, 100)
        val greenPct = ((healthyGreenPixels * 100f) / safeLeaf).roundToInt().coerceIn(0, 100)
        val yellowPct = ((chlorosisYellowPixels * 100f) / safeLeaf).roundToInt().coerceIn(0, 100)
        val rustPct = ((rustOrangePixels * 100f) / safeLeaf).roundToInt().coerceIn(0, 100)
        val necrosisPct = ((necrosisDarkPixels * 100f) / safeLeaf).roundToInt().coerceIn(0, 100)
        val mildewPct = ((validMildewPixels * 100f) / safeLeaf).roundToInt().coerceIn(0, 100)

        val affectedPct = (yellowPct + rustPct + necrosisPct + mildewPct).coerceIn(0, 100)
        val variance = if (luminanceDiffCount > 0) {
            sqrt((luminanceDiffSum / luminanceDiffCount).coerceAtLeast(0f))
        } else {
            0f
        }

        return LeafTelemetry(
            leafCoveragePercent = leafCoveragePct,
            chlorophyllGreenPercent = greenPct,
            chlorosisYellowPercent = yellowPct,
            necrosisBrownPercent = necrosisPct,
            rustOrangePercent = rustPct,
            mildewWhitePercent = mildewPct,
            affectedAreaPercent = affectedPct,
            textureVariance = variance
        )
    }

    private fun hasSurroundingLeaf(
        mask: BooleanArray,
        width: Int,
        height: Int,
        cx: Int,
        cy: Int,
        radius: Int
    ): Boolean {
        var hits = 0
        val offsets = arrayOf(
            -radius to 0,
            radius to 0,
            0 to -radius,
            0 to radius,
            -radius to -radius,
            radius to radius,
            -radius to radius,
            radius to -radius
        )
        for ((dx, dy) in offsets) {
            val nx = (cx + dx).coerceIn(0, width - 1)
            val ny = (cy + dy).coerceIn(0, height - 1)
            if (mask[ny * width + nx]) hits++
        }
        return hits >= 3
    }
}
