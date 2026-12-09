package dev.aaa1115910.biliapi.http.util

object BiliWebConf {
    var webViewVersion = 144
    const val FIXED_WEB_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    @Volatile
    var useFixedUserAgent = true
}