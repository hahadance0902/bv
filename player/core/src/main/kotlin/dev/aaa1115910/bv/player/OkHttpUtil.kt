package dev.aaa1115910.bv.player

import android.content.Context
import okhttp3.OkHttpClient
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

object OkHttpUtil {
    @Volatile
    var httpRetryCount: Int = 2

    @Volatile
    var fixedUserAgent: String? = null

    @Volatile
    var last403Host: String? = null

    fun generateCustomSslOkHttpClient(context: Context): OkHttpClient {
        val certificateFactory = CertificateFactory.getInstance("X.509")
        val customCaMap = mapOf(
            "custom:r5" to "GlobalSign ECC Root CA R5.crt"
        )

        val keyStoreType = KeyStore.getDefaultType()
        val systemKeyStore = KeyStore.getInstance("AndroidCAStore").apply {
            load(null, null)
        }
        val customKeyStore = KeyStore.getInstance(keyStoreType).apply {
            load(null, null)

            systemKeyStore.aliases().toList().forEach {
                setCertificateEntry(it, systemKeyStore.getCertificate(it))
            }
            customCaMap.forEach { (alias, caFilename) ->
                val certificateInputStream = context.assets.open(caFilename)
                val certificate = certificateFactory.generateCertificate(certificateInputStream)
                setCertificateEntry(alias, certificate)
            }
        }

        val tmfAlgorithm: String = TrustManagerFactory.getDefaultAlgorithm()
        val trustManagerFactory: TrustManagerFactory =
            TrustManagerFactory.getInstance(tmfAlgorithm).apply {
                init(customKeyStore)
            }

        val sslContext: SSLContext = SSLContext.getInstance("TLS").apply {
            init(null, trustManagerFactory.trustManagers, null)
        }

        return OkHttpClient.Builder()
            .sslSocketFactory(
                sslContext.socketFactory,
                trustManagerFactory.trustManagers[0] as X509TrustManager
            )
            .addInterceptor { chain ->
                val original = chain.request()
                val needsRange = original.header("Range") == null &&
                    original.url.host.contains("bilivideo.com")
                val request = if (needsRange) {
                    original.newBuilder()
                        .header("Range", "bytes=0-")
                        .build()
                } else {
                    original
                }
                var response = chain.proceed(request)
                if (response.code == 567 && request.header("Range") == null) {
                    response.close()
                    val retryRequest = request.newBuilder()
                        .header("Range", "bytes=0-")
                        .build()
                    response = chain.proceed(retryRequest)
                } else if (response.code == 403) {
                    android.util.Log.w(
                        "OkHttp403",
                        "HTTP 403 on ${request.url.host}${request.url.encodedPath} ua=${request.header("User-Agent")} referer=${request.header("Referer")} range=${request.header("Range")}"
                    )
                    val browserUa = fixedUserAgent
                        ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                    val attempts = listOf(
                        request.newBuilder().apply {
                            header("Referer", "https://www.bilibili.com/")
                            header("Origin", "https://www.bilibili.com")
                            if (request.url.host.contains("akamaized.net") && request.header("Range") != null) {
                                removeHeader("Range")
                            } else if (request.header("Range") == null) {
                                header("Range", "bytes=0-")
                            }
                        }.build(),
                        request.newBuilder().apply {
                            header("User-Agent", browserUa)
                            header("Referer", "https://www.bilibili.com/")
                            header("Origin", "https://www.bilibili.com")
                            if (request.header("Range") != null) {
                                removeHeader("Range")
                            } else {
                                header("Range", "bytes=0-")
                            }
                        }.build(),
                        request.newBuilder().apply {
                            header("User-Agent", browserUa)
                            header("Referer", "https://www.bilibili.com/")
                            header("Origin", "https://www.bilibili.com")
                            header("Range", "bytes=0-")
                        }.build()
                    )
                    val maxAttempts = httpRetryCount.coerceAtLeast(0)
                    for (idx in 0 until maxAttempts) {
                        val retryReq = attempts[idx % attempts.size]
                        response.close()
                        response = chain.proceed(retryReq)
                        android.util.Log.w(
                            "OkHttp403",
                            "Retry #${idx + 1} on ${retryReq.url.host} -> code=${response.code}"
                        )
                        if (response.code != 403) break
                    }
                    if (response.code == 403) {
                        last403Host = request.url.host
                    }
                }
                response
            }
            .build()
    }
}