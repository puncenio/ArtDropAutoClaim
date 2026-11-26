package com.example.artdrop

import android.app.Activity
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import android.webkit.*
import android.widget.*
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean
import java.util.regex.Pattern

class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var status: TextView
    private lateinit var copyButton: Button
    private var detectedCode: String? = null
    private var fullAutoMode: Boolean = false
    private val scanning = AtomicBoolean(false)
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val codePattern = Pattern.compile("(?i)\\bAD[\\s-]*([A-Z0-9]{4})[\\s-]*([A-Z0-9]{4})\\b")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(20, 10, 28))
        }
        status = TextView(this).apply {
            text = "Membuka AdBidCoin…"
            setTextColor(Color.WHITE); textSize = 14f; setPadding(16, 12, 16, 12)
        }
        copyButton = Button(this).apply {
            text = "SALIN KODE"; isEnabled = false
            setOnClickListener {
                detectedCode?.let {
                    val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Art Drop code", it))
                    Toast.makeText(this@MainActivity, "Kode disalin: $it", Toast.LENGTH_SHORT).show()
                }
            }
        }
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val host = request?.url?.host?.lowercase() ?: return true
                    return !(host == "adbidcoin.com" || host.endsWith(".adbidcoin.com"))
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    status.text = "Memindai gambar/banner untuk kode Art Drop…"
                }
            }
        }
        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 0, 8, 0)
        }
        val semiButton = Button(this).apply {
            text = "SEMI AUTO"
            setOnClickListener {
                fullAutoMode = false
                status.text = "Mode SEMI AUTO: deteksi dan isi kode; langkah klaim manual."
            }
        }
        val fullButton = Button(this).apply {
            text = "FULL AUTO"
            setOnClickListener {
                fullAutoMode = true
                status.text = "Mode FULL AUTO: monitor dan isi kode otomatis; Cloudflare, Phantom, dan Claim tetap perlu tindakanmu."
            }
        }
        modeRow.addView(semiButton, LinearLayout.LayoutParams(0, -2, 1f))
        modeRow.addView(fullButton, LinearLayout.LayoutParams(0, -2, 1f))
        layout.addView(status, LinearLayout.LayoutParams(-1, -2))
        layout.addView(modeRow, LinearLayout.LayoutParams(-1, -2))
        layout.addView(copyButton, LinearLayout.LayoutParams(-1, -2))
        layout.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(layout)
        web.loadUrl("https://adbidcoin.com/")
        handler.postDelayed(scanRunnable, 1800)
    }

    private val scanRunnable = object : Runnable {
        override fun run() {
            if (::web.isInitialized && web.width > 0 && web.height > 0 && scanning.compareAndSet(false, true)) {
                try {
                    val bitmap = Bitmap.createBitmap(web.width, web.height, Bitmap.Config.ARGB_8888)
                    web.draw(Canvas(bitmap))
                    recognizer.process(InputImage.fromBitmap(bitmap, 0))
                        .addOnSuccessListener { result ->
                            val matcher = codePattern.matcher(result.text)
                            if (matcher.find()) {
                                val code = "AD-${matcher.group(1)!!.uppercase()}-${matcher.group(2)!!.uppercase()}"
                                if (code != detectedCode) {
                                    detectedCode = code
                                    runOnUiThread {
                                        status.text = "Kode terdeteksi: $code"
                                        copyButton.isEnabled = true
                                        if (fullAutoMode) {
                                            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Art Drop code", code))
                                        }
                                        fillClaimDesk(code)
                                    }
                                }
                            }
                        }
                        .addOnCompleteListener { bitmap.recycle(); scanning.set(false) }
                } catch (_: Exception) { scanning.set(false) }
            }
            handler.postDelayed(this, 2500)
        }
    }

    private fun fillClaimDesk(code: String) {
        val safe = code.replace("\\\\", "\\\\\\\\").replace("'", "\\\\'")
        val js = """
            (function() {
              const fields = Array.from(document.querySelectorAll('input, textarea'));
              const el = fields.find(e =>
                ((e.placeholder || '').toUpperCase().includes('AD-XXXX')) ||
                ((e.getAttribute('aria-label') || '').toLowerCase().includes('art drop')) ||
                ((e.name || '').toLowerCase().includes('code'))
              ) || fields.find(e => e.type !== 'hidden' && e.type !== 'password' && e.offsetParent !== null);
              if (!el) return 'Kolom kode belum ditemukan';
              el.focus();
              const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value')?.set;
              if (setter && el instanceof HTMLInputElement) setter.call(el, '$safe');
              else el.value = '$safe';
              el.dispatchEvent(new Event('input', { bubbles: true }));
              el.dispatchEvent(new Event('change', { bubbles: true }));
              return 'Kode otomatis diisi';
            })();
        """.trimIndent()
        web.evaluateJavascript(js) { result ->
            status.text = "Kode $code — " + (result?.trim('"') ?: "terdeteksi")
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(scanRunnable)
        if (::web.isInitialized) web.destroy()
        recognizer.close()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
