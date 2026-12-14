package com.nubiatube.app.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nubiatube.app.data.AuthManager
import com.nubiatube.app.databinding.ActivityGoogleLoginBinding

class GoogleLoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityGoogleLoginBinding

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityGoogleLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        val startUrl = intent.getStringExtra("url")
            ?: "https://accounts.google.com/ServiceLogin?service=youtube&continue=https://m.youtube.com/"
        val customTitle = intent.getStringExtra("title")
        if (!customTitle.isNullOrBlank()) {
            b.tvLoginTitle.text = customTitle
        }

        b.btnLoginBack.setOnClickListener { finish() }
        b.btnLoginDone.setOnClickListener {
            captureCookiesAndFinish(showToast = true)
        }

        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(b.webViewLogin, true)

        b.webViewLogin.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            // Use standard Android Chrome UA so Google login allows sign-in cleanly
            userAgentString =
                "Mozilla/5.0 (Linux; Android 10; Pixel 4) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }

        b.webViewLogin.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                b.pbLogin.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }
        }

        b.webViewLogin.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url != null && (url.contains("youtube.com") && !url.contains("accounts.google.com"))) {
                    val cookie = CookieManager.getInstance().getCookie("https://www.youtube.com") ?: ""
                    if (cookie.contains("SAPISID=") || cookie.contains("__Secure-3PAPISID=")) {
                        AuthManager.saveCookie(this@GoogleLoginActivity, cookie)
                        if (intent.getStringExtra("url") == null) {
                            Toast.makeText(
                                this@GoogleLoginActivity,
                                "Вход в YouTube выполнен! Персональная лента активна.",
                                Toast.LENGTH_LONG
                            ).show()
                            setResult(RESULT_OK)
                            finish()
                        }
                    }
                }
            }
        }

        b.webViewLogin.loadUrl(startUrl)
    }

    private fun captureCookiesAndFinish(showToast: Boolean) {
        val cookie = CookieManager.getInstance().getCookie("https://www.youtube.com")
            ?: CookieManager.getInstance().getCookie("https://m.youtube.com")
            ?: ""
        if (cookie.isNotBlank()) {
            AuthManager.saveCookie(this, cookie)
            if (showToast) {
                val msg = if (AuthManager.isLoggedIn(this)) {
                    "Аккаунт YouTube подключён!"
                } else {
                    "Сессия сохранена (войдите в Google для полной авторизации)"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
            setResult(RESULT_OK)
        }
        finish()
    }

    override fun onDestroy() {
        b.webViewLogin.destroy()
        super.onDestroy()
    }
}
