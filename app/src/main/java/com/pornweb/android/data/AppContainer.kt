package com.pornweb.android.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import coil.ImageLoader
import coil.disk.DiskCache
import coil.key.Keyer
import coil.memory.MemoryCache
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val serverStore = ServerStore(context)
    val tokenStore = TokenStore(context)
    val playerPrefs = PlayerPrefs(context)
    val appUpdater = AppUpdater(context)
    val languageStore = LanguageStore(context)
    val gson: Gson = GsonBuilder().create()

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _unauthorized = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val unauthorized = _unauthorized.asSharedFlow()

    private val _accessExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val accessExpired = _accessExpired.asSharedFlow()

    /** Emitted with mediaId whenever playback progress is saved to server. */
    private val _mediaUpdated = MutableSharedFlow<Long>(extraBufferCapacity = 16)
    val mediaUpdated = _mediaUpdated.asSharedFlow()

    /** Emitted when access/membership or library data should be refreshed globally. */
    private val _libraryRefresh = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val libraryRefresh = _libraryRefresh.asSharedFlow()

    fun notifyMediaUpdated(mediaId: Long) {
        if (mediaId > 0L) _mediaUpdated.tryEmit(mediaId)
    }

    fun notifyLibraryRefresh() {
        _libraryRefresh.tryEmit(Unit)
    }

    fun saveProgressAsync(mediaId: Long, positionSec: Double, durationSec: Double, part: Int) {
        if (mediaId <= 0L) return
        if (positionSec < 1.0 && durationSec <= 0.0) return
        appScope.launch {
            try {
                val resp = api.saveProgress(
                    mediaId,
                    ProgressRequest(position = positionSec, duration = durationSec, part = part)
                )
                if (resp.isSuccessful) {
                    notifyMediaUpdated(mediaId)
                }
            } catch (_: Exception) {
            }
        }
    }

    private val baseUrlInterceptor = Interceptor { chain ->
        val orig = chain.request()
        val base = serverStore.normalizedBase().toHttpUrlOrNull()
            ?: return@Interceptor chain.proceed(orig)
        val joinedPath = (base.encodedPath.trimEnd('/') + orig.url.encodedPath).let {
            if (it.startsWith("/")) it else "/$it"
        }.replace("//", "/")
        val newUrl = orig.url.newBuilder()
            .scheme(base.scheme)
            .host(base.host)
            .port(base.port)
            .encodedPath(if (joinedPath.startsWith("/")) joinedPath else "/$joinedPath")
            .build()
        chain.proceed(orig.newBuilder().url(newUrl).build())
    }

    private val authInterceptor = Interceptor { chain ->
        val orig = chain.request()
        val token = tokenStore.token
        val builder = orig.newBuilder()
            .header("Accept", "application/json")
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        val resp = chain.proceed(builder.build())
        if (resp.code == 401) {
            val path = orig.url.encodedPath
            if (!path.contains("/auth/login") && !path.contains("/auth/register")) {
                tokenStore.clear()
                _unauthorized.tryEmit(Unit)
            }
        } else if (resp.code == 403 && isAccessExpiredBody(peekErrorBody(resp))) {
            _accessExpired.tryEmit(Unit)
        }
        resp
    }

    private fun logging(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor { msg -> Log.d("PornWebHttp", msg) }.apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(baseUrlInterceptor)
        .addInterceptor(authInterceptor)
        .addInterceptor(logging())
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(210, TimeUnit.SECONDS)
        .build()

    val streamClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(baseUrlInterceptor)
        .addInterceptor(authInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.SECONDS)
        .build()

    val api: ApiService = Retrofit.Builder()
        .baseUrl("http://127.0.0.1/")
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(ApiService::class.java)

    // Images must not inherit Accept: application/json from the API client.
    private val imageHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = tokenStore.token
            val b = chain.request().newBuilder()
                .header("Accept", "image/*,*/*;q=0.8")
            if (!token.isNullOrBlank()) {
                b.header("Authorization", "Bearer $token")
            }
            chain.proceed(b.build())
        }
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    val imageLoader: ImageLoader = ImageLoader.Builder(context)
        .okHttpClient(imageHttpClient)
        .components {
            // Strip rotating ?token=... from cache keys so Coil cache survives re-login.
            add(Keyer<String> { data, _ ->
                if (data.contains("/api/") && data.contains("token=")) {
                    data.replace(Regex("([?&])token=[^&]*(&?)")) { m ->
                        val prefix = m.groupValues[1]
                        val suffix = m.groupValues[2]
                        when {
                            prefix == "?" && suffix == "&" -> "?"
                            prefix == "&" && suffix == "&" -> "&"
                            else -> ""
                        }
                    }
                } else {
                    null
                }
            })
        }
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(0.20)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(context.cacheDir, "image_cache"))
                .maxSizeBytes(256L * 1024L * 1024L)
                .build()
        }
        .crossfade(true)
        .respectCacheHeaders(false)
        .build()

    fun posterUrl(id: Long?): String {
        if (id == null || id <= 0) return ""
        return mediaAssetUrl("poster", id)
    }

    fun fanartUrl(id: Long?): String {
        if (id == null || id <= 0) return ""
        return mediaAssetUrl("fanart", id)
    }

    fun streamUrl(id: Long, part: Int): String {
        val token = Uri.encode(tokenStore.token.orEmpty())
        val base = serverStore.normalizedBase()
        return "$base/api/media/stream/$id?token=$token&part=$part"
    }

    fun subtitleUrl(id: Long, trackId: String, part: Int, async: Boolean = false): String {
        val token = Uri.encode(tokenStore.token.orEmpty())
        val base = serverStore.normalizedBase()
        val tid = Uri.encode(trackId)
        val asyncQ = if (async) "&async=1" else ""
        return "$base/api/media/subtitles/$id/$tid?token=$token&part=$part$asyncQ"
    }

    fun subtitleStatusUrl(id: Long, trackId: String, part: Int): String {
        val token = Uri.encode(tokenStore.token.orEmpty())
        val base = serverStore.normalizedBase()
        val tid = Uri.encode(trackId)
        return "$base/api/media/subtitles/$id/$tid/status?token=$token&part=$part"
    }

    fun resolveImage(item: MediaItem?, kind: String = "poster"): String {
        if (item == null) return ""
        val id = item.mediaId()
        if (id <= 0L) return ""
        // Always use same-origin /api/media/{poster|fanart}/{id} (server proxies
        // Douban/TMDB). Loading external scrape URLs directly fails hotlink checks.
        return if (kind == "fanart") {
            val raw = item.fanartUrl
            if (raw.isNullOrBlank()) posterUrl(id) else fanartUrl(id)
        } else {
            posterUrl(id)
        }
    }


    fun resolveAssetPath(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        if (raw.startsWith("http://") || raw.startsWith("https://")) return appendToken(raw)
        val path = if (raw.startsWith("/")) raw else "/$raw"
        val base = serverStore.normalizedBase()
        val token = Uri.encode(tokenStore.token.orEmpty())
        val joiner = if (path.contains("?")) "&" else "?"
        return "$base$path${joiner}token=$token"
    }

    /** Actor face only — never fall back to a media work poster. */
    fun resolveActorPhoto(posterUrl: String?): String {
        if (posterUrl.isNullOrBlank()) return ""
        if (posterUrl.contains("/api/media/poster")) return ""
        return resolveAssetPath(posterUrl)
    }

    fun actorPhotoUrl(name: String?): String {
        val n = name?.trim().orEmpty()
        if (n.isEmpty()) return ""
        val base = serverStore.normalizedBase()
        val token = Uri.encode(tokenStore.token.orEmpty())
        return "$base/api/actors/photo?name=${Uri.encode(n)}&token=$token"
    }

    fun openExternalPlayer(context: Context, mediaId: Long, part: Int = 0, title: String? = null) {
        val url = streamUrl(mediaId, part)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(url), "video/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra("title", title)
            putExtra(Intent.EXTRA_TITLE, title)
        }
        context.startActivity(Intent.createChooser(intent, "选择外部播放器"))
    }

    private fun mediaAssetUrl(kind: String, id: Long): String {
        val token = Uri.encode(tokenStore.token.orEmpty())
        val base = serverStore.normalizedBase()
        return "$base/api/media/$kind/$id?token=$token"
    }

    private fun appendToken(url: String): String {
        val token = tokenStore.token.orEmpty()
        if (token.isBlank()) return url
        val sep = if (url.contains("?")) "&" else "?"
        return if (url.contains("token=")) url else "$url${sep}token=${Uri.encode(token)}"
    }

    companion object {
        const val ACCESS_EXPIRED_DETAIL = "授权已过期，请使用新的授权码续期"
    }

    fun normalizeInviteCode(raw: String): String =
        raw.trim().replace("-", "").replace(" ", "")

    fun isAccessExpiredDetail(detail: String?): Boolean {
        val d = detail?.trim().orEmpty()
        if (d.isEmpty()) return false
        return d == ACCESS_EXPIRED_DETAIL || d.contains("授权已过期")
    }

    fun isAccessExpiredError(e: Throwable): Boolean {
        if (e !is HttpException || e.code() != 403) return false
        return isAccessExpiredDetail(parseError(e))
    }

    private fun peekErrorBody(resp: okhttp3.Response): String? {
        return try {
            resp.peekBody(4096).string()
        } catch (_: Exception) {
            null
        }
    }

    private fun isAccessExpiredBody(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        if (raw.contains(ACCESS_EXPIRED_DETAIL) || raw.contains("授权已过期")) return true
        return try {
            val body = gson.fromJson(raw, ApiErrorBody::class.java)
            val d = body.detail
            if (d != null && d.isJsonPrimitive) isAccessExpiredDetail(d.asString) else false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun refreshCurrentUser(): User? {
        if (!tokenStore.hasToken()) return null
        val prevActive = tokenStore.user?.accessActive
        return try {
            val u = api.me()
            tokenStore.user = u
            if (prevActive == false && u.accessActive == true) {
                notifyLibraryRefresh()
            }
            u
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchPaymentPlans(): PaymentPlansResponse = api.paymentPlans()

    suspend fun createPaymentOrder(planId: String, method: String? = null): CreatePaymentOrderResponse =
        api.createPaymentOrder(CreatePaymentOrderRequest(planId = planId, method = method))

    suspend fun paymentOrderStatus(orderId: String): PaymentOrderStatusResponse =
        api.paymentOrderStatus(orderId)

    suspend fun myPayments(): MyPaymentsResponse = api.myPayments()

    suspend fun activateAccess(inviteCode: String): ActivateResponse {
        val resp = api.activate(ActivateRequest(inviteCode = normalizeInviteCode(inviteCode)))
        resp.user?.let { tokenStore.user = it }
        notifyLibraryRefresh()
        return resp
    }

    suspend fun deleteAccount(password: String): DeleteAccountResponse {
        return api.deleteAccount(DeleteAccountRequest(password = password))
    }

    fun notifyAccessExpired() {
        _accessExpired.tryEmit(Unit)
    }

    fun parseError(e: Throwable): String {
        if (e is HttpException) {
            val raw = try {
                e.response()?.errorBody()?.string()
            } catch (_: Exception) {
                null
            }
            if (!raw.isNullOrBlank()) {
                try {
                    val body = gson.fromJson(raw, ApiErrorBody::class.java)
                    val d = body.detail
                    if (d != null && !d.isJsonNull) {
                        if (d.isJsonPrimitive) {
                            val s = d.asString.trim()
                            if (s.isNotEmpty()) {
                                if (e.code() == 403 && isAccessExpiredDetail(s)) {
                                    _accessExpired.tryEmit(Unit)
                                }
                                return s
                            }
                        }
                        if (d.isJsonArray && d.asJsonArray.size() > 0) {
                            val msgs = d.asJsonArray.mapNotNull { item ->
                                when {
                                    item.isJsonPrimitive -> item.asString.trim().takeIf { it.isNotEmpty() }
                                    item.isJsonObject -> {
                                        val o = item.asJsonObject
                                        (o.get("msg") ?: o.get("message") ?: o.get("detail"))
                                            ?.takeIf { it.isJsonPrimitive }
                                            ?.asString
                                            ?.trim()
                                            ?.takeIf { it.isNotEmpty() }
                                    }
                                    else -> null
                                }
                            }
                            if (msgs.isNotEmpty()) return msgs.joinToString("；")
                        }
                        if (d.isJsonObject) {
                            val o = d.asJsonObject
                            val msg = (o.get("msg") ?: o.get("message"))
                                ?.takeIf { it.isJsonPrimitive }
                                ?.asString
                                ?.trim()
                            if (!msg.isNullOrEmpty()) return msg
                        }
                    }
                } catch (_: Exception) {
                    return raw.take(200)
                }
            }
            if (e.code() == 401) return "登录已过期，请重新登录"
            if (e.code() == 400) return "请求无效"
            return "请求失败 (${e.code()})"
        }
        return e.message?.ifBlank { "网络错误" } ?: "网络错误"
    }

    fun parseStringList(el: JsonElement?): List<String> {
        if (el == null || el.isJsonNull) return emptyList()
        if (el.isJsonArray) {
            return el.asJsonArray.mapNotNull { item ->
                when {
                    item.isJsonPrimitive -> item.asString
                    item.isJsonObject -> item.asJsonObject.get("name")?.asString
                        ?: item.asJsonObject.get("genre")?.asString
                    else -> null
                }
            }.filter { it.isNotBlank() }
        }
        return emptyList()
    }

    fun parseLibraries(el: JsonElement?): List<LibraryItem> {
        if (el == null || el.isJsonNull) return emptyList()
        val arr = when {
            el.isJsonArray -> el.asJsonArray
            el.isJsonObject && el.asJsonObject.has("items") ->
                el.asJsonObject.get("items").asJsonArray
            else -> return emptyList()
        }
        return arr.mapNotNull {
            try {
                gson.fromJson(it, LibraryItem::class.java)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun parseFolders(el: JsonElement?): List<FolderItem> {
        if (el == null || el.isJsonNull) return emptyList()
        if (!el.isJsonArray) return emptyList()
        return el.asJsonArray.mapNotNull { item ->
            try {
                if (item.isJsonPrimitive) {
                    FolderItem(path = item.asString, name = item.asString)
                } else {
                    gson.fromJson(item, FolderItem::class.java)
                }
            } catch (_: Exception) {
                null
            }
        }.filter { it.folderPath().isNotBlank() }
    }
}
