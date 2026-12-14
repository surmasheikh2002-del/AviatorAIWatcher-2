package com.example.aviatorwatcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.Locale
import java.util.regex.Pattern

class MainActivity : Activity() {
    private val requestCapture = 4102
    private lateinit var status: TextView
    private lateinit var result: TextView
    private lateinit var history: TextView
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private val handler = Handler(Looper.getMainLooper())
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val rounds = mutableListOf<Double>()
    private var lastSeen: String = ""
    private var processing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 24)
        }
        status = TextView(this).apply { textSize = 16f; text = "স্ক্রিন পর্যবেক্ষণ বন্ধ" }
        result = TextView(this).apply { textSize = 28f; text = "Multiplier: —" }
        history = TextView(this).apply { textSize = 14f; text = "রাউন্ড হিস্ট্রি: এখনো নেই" }
        val start = Button(this).apply {
            text = "লাইভ স্ক্রিন পর্যবেক্ষণ শুরু"
            setOnClickListener { startCapturePermission() }
        }
        val stop = Button(this).apply {
            text = "পর্যবেক্ষণ বন্ধ"
            setOnClickListener { stopCapture() }
        }
        val clear = Button(this).apply {
            text = "হিস্ট্রি মুছুন"
            setOnClickListener { rounds.clear(); lastSeen = ""; updateHistory() }
        }
        layout.addView(status); layout.addView(result)
        layout.addView(start); layout.addView(stop); layout.addView(clear); layout.addView(history)
        val note = TextView(this).apply {
            textSize = 13f
            text = "\nগুরুত্বপূর্ণ: এটি শুধু স্ক্রিনে দৃশ্যমান লেখা পড়ার পরীক্ষামূলক OCR টুল। পরবর্তী Crash Point বা জয়ের সংকেত দিতে পারে না। OCR ভুলও হতে পারে।"
        }
        layout.addView(note)
        setContentView(layout)
    }

    private fun startCapturePermission() {
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mgr.createScreenCaptureIntent(), requestCapture)
    }

    @Deprecated("Deprecated in Android API; retained for simple starter project")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestCapture && resultCode == Activity.RESULT_OK && data != null) {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mgr.getMediaProjection(resultCode, data)
            beginCapture()
        }
    }

    private fun beginCapture() {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        display = projection?.createVirtualDisplay(
            "AviatorWatcher", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, handler
        )
        reader?.setOnImageAvailableListener({ imageReader ->
            val image = imageReader.acquireLatestImage() ?: return@setOnImageAvailableListener
            if (!processing) {
                processing = true
                recognize(image)
            } else image.close()
        }, handler)
        status.text = "স্ক্রিন পর্যবেক্ষণ চলছে — গেমে ফিরে যান"
    }

    private fun recognize(image: Image) {
        try {
            val bitmap = imageToBitmap(image)
            image.close()
            val input = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(input)
                .addOnSuccessListener { visionText ->
                    val text = visionText.text.replace(',', '.')
                    val multiplier = extractMultiplier(text)
                    if (multiplier != null) {
                        result.text = String.format(Locale.US, "পড়া Multiplier: %.2fx", multiplier)
                        // Store a newly detected visible value once until a different value appears.
                        val key = String.format(Locale.US, "%.2f", multiplier)
                        if (key != lastSeen) {
                            rounds.add(multiplier)
                            if (rounds.size > 100) rounds.removeAt(0)
                            lastSeen = key
                            updateHistory()
                        }
                    }
                }
                .addOnFailureListener { status.text = "OCR পড়তে সমস্যা হয়েছে" }
                .addOnCompleteListener { processing = false; bitmap.recycle() }
        } catch (e: Exception) {
            try { image.close() } catch (_: Exception) {}
            processing = false
        }
    }

    private fun extractMultiplier(text: String): Double? {
        // Basic OCR heuristic; may read unrelated numbers or miss the game multiplier.
        val regex = Pattern.compile("""(?i)(\d{1,4}(?:\.\d{1,2})?)\s*x""")
        val matcher = regex.matcher(text)
        var best: Double? = null
        while (matcher.find()) {
            val value = matcher.group(1)?.toDoubleOrNull() ?: continue
            if (value >= 1.0 && value <= 10000.0) best = value
        }
        return best
    }

    private fun updateHistory() {
        if (rounds.isEmpty()) {
            history.text = "রাউন্ড হিস্ট্রি: এখনো নেই"
            return
        }
        val avg = rounds.average()
        val sorted = rounds.sorted()
        val median = if (sorted.size % 2 == 0)
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2
        else sorted[sorted.size / 2]
        val low = rounds.count { it < 2.0 }
        val mid = rounds.count { it >= 2.0 && it < 5.0 }
        val high = rounds.count { it >= 5.0 }
        history.text = "সংরক্ষিত রাউন্ড: ${rounds.size}\n" +
            String.format(Locale.US, "গড়: %.2fx | Median: %.2fx\n", avg, median) +
            "Low (<2x): $low | Medium (2–5x): $mid | High (5x+): $high\n" +
            "সর্বশেষ: " + rounds.takeLast(12).joinToString(", ") { String.format(Locale.US, "%.2fx", it) }
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val full = Bitmap.createBitmap(
            image.width + rowPadding / pixelStride, image.height, Bitmap.Config.ARGB_8888
        )
        full.copyPixelsFromBuffer(buffer)
        val cropped = Bitmap.createBitmap(full, 0, 0, image.width, image.height)
        full.recycle()
        return cropped
    }

    private fun stopCapture() {
        reader?.setOnImageAvailableListener(null, null)
        display?.release(); display = null
        reader?.close(); reader = null
        projection?.stop(); projection = null
        status.text = "স্ক্রিন পর্যবেক্ষণ বন্ধ"
    }

    override fun onDestroy() {
        stopCapture()
        recognizer.close()
        super.onDestroy()
    }
}
