package com.example.autoklikgambar

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject

class WebSearchActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var addressInput: EditText
    private lateinit var searchInput: EditText
    private lateinit var status: TextView
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var targetText: String = ""

    private val autoClickTask = object : Runnable {
        override fun run() {
            if (::webView.isInitialized && targetText.isNotBlank() &&
                AutoTapAccessibilityService.autoTapEnabled) {
                val query = JSONObject.quote(targetText)
                webView.evaluateJavascript(
                    """
                    (function() {
                      const q = $query.toLocaleLowerCase().trim();
                      const visible = el => {
                        const r = el.getBoundingClientRect();
                        const s = getComputedStyle(el);
                        return r.width > 0 && r.height > 0 &&
                          s.visibility !== 'hidden' && s.display !== 'none' &&
                          !el.disabled && el.getAttribute('aria-disabled') !== 'true';
                      };
                      const nodes = Array.from(document.querySelectorAll(
                        'button,a,[role="button"],input[type="button"],input[type="submit"]'
                      ));
                      const el = nodes.find(node => {
                        if (!visible(node)) return false;
                        const label = (node.innerText || node.value || '') + ' ' +
                          (node.getAttribute('aria-label') || '') + ' ' +
                          (node.getAttribute('title') || '');
                        return label.toLocaleLowerCase().includes(q);
                      });
                      if (el) {
                        const now = Date.now();
                        if (!window.__autoClickLast || now - window.__autoClickLast > 1800) {
                          window.__autoClickLast = now;
                          el.click();
                          return 'clicked';
                        }
                        return 'waiting';
                      }
                      return 'not-found';
                    })();
                    """.trimIndent(), null
                )
            }
            handler.postDelayed(this, 500)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 18, 16, 12)
        }
        root.addView(TextView(this).apply {
            text = "PENCARIAN ELEMEN WEBSITE"
            textSize = 20f
        }, params(WRAP))
        addressInput = EditText(this).apply {
            hint = "Alamat website, contoh: https://example.com"
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        root.addView(addressInput, params(WRAP))
        root.addView(Button(this).apply {
            text = "BUKA WEBSITE"
            setOnClickListener { openWebsite() }
        }, params(WRAP))
        searchInput = EditText(this).apply {
            hint = "Teks tombol, contoh: Login atau Lanjutkan"
            setSingleLine(true)
        }
        root.addView(searchInput, params(WRAP))
        root.addView(Button(this).apply {
            text = "CARI ELEMEN"
            setOnClickListener { searchElement() }
        }, params(WRAP))
        status = TextView(this).apply {
            text = "Buka website, lalu cari teks tombol atau tautan yang ingin dipilih."
            textSize = 14f
        }
        root.addView(status, params(WRAP))
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    status.text = "Website siap. Masukkan teks elemen yang ingin dicari."
                }
            }
            addJavascriptInterface(SearchBridge(), "AutoKlikBridge")
        }
        root.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        handler.post(autoClickTask)
    }

    private fun openWebsite() {
        var url = addressInput.text.toString().trim()
        if (url.isBlank()) {
            Toast.makeText(this, "Masukkan alamat website.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!url.startsWith("https://", true) && !url.startsWith("http://", true)) {
            url = "https://$url"
        }
        if (!url.startsWith("https://", true) && !url.startsWith("http://", true)) {
            Toast.makeText(this, "Alamat website tidak valid.", Toast.LENGTH_SHORT).show()
            return
        }
        webView.loadUrl(url)
        status.text = "Memuat website..."
    }

    private fun searchElement() {
        val query = searchInput.text.toString().trim()
        if (query.isBlank()) {
            Toast.makeText(this, "Masukkan teks yang ingin dicari.", Toast.LENGTH_SHORT).show()
            return
        }
        targetText = query
        val safeQuery = JSONObject.quote(query)
        webView.evaluateJavascript(
            """
            (function() {
              const q = $safeQuery.toLocaleLowerCase();
              const visible = el => {
                const r = el.getBoundingClientRect();
                const s = getComputedStyle(el);
                return r.width > 0 && r.height > 0 &&
                  s.visibility !== 'hidden' && s.display !== 'none';
              };
              const nodes = Array.from(document.querySelectorAll(
                'button,a,[role="button"],input[type="button"],input[type="submit"]'
              ));
              const found = nodes.filter(el => {
                const label = (el.innerText || el.value || '') + ' ' +
                  (el.getAttribute('aria-label') || '') + ' ' +
                  (el.getAttribute('title') || '');
                return visible(el) && label.toLocaleLowerCase().includes(q);
              });
              window.AutoKlikBridge.onSearchResult(found.length,
                found.slice(0, 5).map(el => (el.innerText || el.value || el.getAttribute('aria-label') || el.tagName).trim()));
              return found.length;
            })();
            """.trimIndent(), null
        )
        status.text = "Mencari elemen: $query"
    }

    inner class SearchBridge {
        @JavascriptInterface
        fun onSearchResult(count: Int, labels: String) {
            runOnUiThread {
                status.text = if (count > 0) {
                    "Ditemukan $count elemen yang cocok. Contoh: $labels. Tekan tombol melayang MULAI AUTO KLIK untuk mengaktifkan klik otomatis."
                } else {
                    "Elemen '$targetText' tidak ditemukan. Periksa teks atau pastikan halaman sudah selesai dimuat."
                }
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (::webView.isInitialized) {
            webView.removeJavascriptInterface("AutoKlikBridge")
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun params(height: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, height
    ).apply { topMargin = 6 }

    companion object { private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT }
}
