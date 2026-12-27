package com.example.data.remote

import com.example.data.local.AppPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Holds optional runtime-configured API base URL and API key.
 * Defaults to public keyless https://api.mail.tm/ with no key required.
 */
object TempMailConfigHolder {
    @Volatile
    var customBaseUrl: String = AppPreferences.DEFAULT_API_BASE_URL

    @Volatile
    var customApiKey: String = ""
}

object NetworkModule {
    private const val DEFAULT_BASE_URL = AppPreferences.DEFAULT_API_BASE_URL

    fun createMailTmApi(): MailTmApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val overrideUrl = TempMailConfigHolder.customBaseUrl.toHttpUrlOrNull()

                val targetUrl = if (overrideUrl != null &&
                    overrideUrl.host != original.url.host &&
                    overrideUrl.scheme == "https"
                ) {
                    val mergedPath = (overrideUrl.encodedPath.trimEnd('/') + "/" +
                        original.url.encodedPath.trimStart('/')).replace("//", "/")
                    original.url.newBuilder()
                        .scheme(overrideUrl.scheme)
                        .host(overrideUrl.host)
                        .port(overrideUrl.port)
                        .encodedPath(mergedPath)
                        .build()
                } else {
                    original.url
                }

                val builder = original.newBuilder()
                    .url(targetUrl)
                    .header("User-Agent", "MaildropAndroid/1.0")

                val key = TempMailConfigHolder.customApiKey.trim()
                if (key.isNotEmpty() && overrideUrl != null &&
                    overrideUrl.scheme == "https" &&
                    !overrideUrl.host.equals("api.mail.tm", ignoreCase = true)
                ) {
                    builder.header("X-API-Key", key)
                }

                chain.proceed(builder.build())
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl(DEFAULT_BASE_URL)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MailTmApi::class.java)
    }

    fun createMeowMailApi(): MeowMailApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "MaildropAndroid/1.0")
                    .build()
                chain.proceed(req)
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.meowmail.in/api/v1/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MeowMailApi::class.java)
    }

    fun createTempMailIoApi(): TempMailIoApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "MaildropAndroid/1.0")
                    .build()
                chain.proceed(req)
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.internal.temp-mail.io/api/v3/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TempMailIoApi::class.java)
    }

    fun createMailGwApi(): MailTmApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "MaildropAndroid/1.0")
                    .build()
                chain.proceed(req)
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.mail.gw/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MailTmApi::class.java)
    }

    fun createGuerrillaMailApi(): GuerrillaMailApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val original = chain.request()
                val sid = original.url.queryParameter("sid_token")
                val builder = original.newBuilder()
                    .header("User-Agent", "MaildropAndroid/1.0")
                if (!sid.isNullOrBlank()) {
                    builder.header("Cookie", "PHPSESSID=$sid")
                }
                chain.proceed(builder.build())
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.guerrillamail.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GuerrillaMailApi::class.java)
    }

    fun createGitHubReleaseApi(): GitHubReleaseApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "MaildropAndroid/1.1")
                    .header("Accept", "application/vnd.github+json")
                    .header("Cache-Control", "no-cache")
                    .build()
                chain.proceed(req)
            }
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubReleaseApi::class.java)
    }
}
