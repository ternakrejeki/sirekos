package com.ternakrejeki.sirekos.data

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

class ApiException(
    val statusCode: Int,
    override val message: String,
    val payload: JSONObject? = null
) : IOException(message)

data class MetaAndListResult(
    val items: List<KosItem>,
    val access: AccessState,
    val user: UserInfo?,
    val isAdmin: Boolean,
    val adminWa: String,
    val fromCache: Boolean = false
)

data class DetailResult(
    val item: KosItem,
    val access: AccessState
)

class SiRekosApi(private val context: Context) {
    companion object {
        const val SITE = "https://ternakrejeki.com"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        fun imageUrl(path: String?): String {
            val clean = path?.trim().orEmpty()
            if (clean.isEmpty() || clean == "null") return ""
            if (clean.startsWith("https://") || clean.startsWith("http://")) return clean
            return if (clean.startsWith("/")) "$SITE$clean" else "$SITE/sirekos/$clean"
        }

        fun normalizeWa(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            if (digits.isEmpty()) return ""
            return when {
                digits.startsWith("0") -> "62" + digits.substring(1)
                digits.startsWith("8") -> "62$digits"
                else -> digits
            }
        }

        fun formatRupiah(amount: Long): String {
            if (amount <= 0L) return "—"
            val fmt = NumberFormat.getIntegerInstance(Locale("id", "ID"))
            return "Rp${fmt.format(amount)}"
        }

        fun encodeUrl(value: String): String = URLEncoder.encode(value, "UTF-8")
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences("sirekos_v3", Context.MODE_PRIVATE)

    val deviceId: String = prefs.getString("device_id", null) ?: run {
        val id = "dev_" + UUID.randomUUID().toString().replace("-", "")
        prefs.edit().putString("device_id", id).apply()
        id
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getSavedIds(): Set<String> =
        prefs.getStringSet("saved_ids", emptySet())?.toSet() ?: emptySet()

    fun saveIds(ids: Set<String>) {
        prefs.edit().putStringSet("saved_ids", ids.toSet()).apply()
    }

    fun saveSession(trsid: String) {
        if (trsid.isNotBlank()) {
            prefs.edit().putString("session_trsid", trsid).apply()
        }
    }

    fun clearSession() {
        prefs.edit().remove("session_trsid").apply()
    }

    suspend fun verifySession(trsid: String): UserInfo? = withContext(Dispatchers.IO) {
        if (trsid.isBlank()) return@withContext null
        val urls = listOf("$SITE/sirekos/api.php?a=app_auth_sid", "$SITE/api.php?a=me")
        for (url in urls) {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("X-SR-Device", deviceId)
                .header("Cookie", "trsid=$trsid")
                .get()
                .build()
            val found = runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val json = JSONObject(resp.body?.string().orEmpty())
                    parseUser(json.optJSONObject("user"))
                }
            }.getOrNull()
            if (found != null) return@withContext found
        }
        null
    }

    fun loadCachedCatalog(): List<KosItem> {
        val raw = prefs.getString("cache_catalog", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let(::parseKos)
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCachedCatalog(itemsJson: JSONArray) {
        prefs.edit().putString("cache_catalog", itemsJson.toString()).apply()
    }

    suspend fun fetchCatalog(): MetaAndListResult = withContext(Dispatchers.IO) {
        val meta = requestJson("/sirekos/api.php?a=meta", null)
        val list = requestJson("/sirekos/api.php?a=list", null)
        val itemsArr = list.optJSONArray("items") ?: JSONArray()
        saveCachedCatalog(itemsArr)
        val items = (0 until itemsArr.length()).mapNotNull { i ->
            itemsArr.optJSONObject(i)?.let(::parseKos)
        }
        val access = parseAccess(list.optJSONObject("access") ?: meta.optJSONObject("access"))
        val user = parseUser(meta.optJSONObject("user"))
        val isAdmin = meta.optBoolean("is_admin", false)
        val adminWa = meta.optString("wa_admin", "6288989669670").ifBlank { "6288989669670" }
        MetaAndListResult(items, access, user, isAdmin, adminWa, fromCache = false)
    }

    suspend fun fetchDetail(id: String): DetailResult = withContext(Dispatchers.IO) {
        val res = requestJson("/sirekos/api.php?a=detail&id=${encodeUrl(id)}", null)
        val itemObj = res.optJSONObject("item")
            ?: throw ApiException(404, "Data kos tidak ditemukan.", res)
        val access = parseAccess(res.optJSONObject("access"))
        DetailResult(parseKos(itemObj), access)
    }

    suspend fun setRole(role: String): AccessState = withContext(Dispatchers.IO) {
        val res = requestJson("/sirekos/api.php?a=set_role", JSONObject().put("role", role))
        parseAccess(res.optJSONObject("access"))
    }

    suspend fun track(id: String, aksi: String) = withContext(Dispatchers.IO) {
        runCatching {
            requestJson(
                "/sirekos/api.php?a=track",
                JSONObject().put("id", id).put("aksi", aksi)
            )
        }
    }

    suspend fun loginWa(wa: String, pw: String): UserInfo? = withContext(Dispatchers.IO) {
        val res = requestJson(
            "/api.php?a=login",
            JSONObject().put("wa", wa).put("pw", pw)
        )
        parseUser(res.optJSONObject("user"))
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching { requestJson("/api.php?a=logout", JSONObject()) }
        clearSession()
    }

    suspend fun subscribeSaldo(): Pair<String, AccessState> = withContext(Dispatchers.IO) {
        val res = requestJson("/sirekos/api.php?a=subscribe_saldo", JSONObject())
        val msg = res.optString("msg", "Akses Pro aktif!")
        msg to parseAccess(res.optJSONObject("access"))
    }

    suspend fun subscribeQris(
        nama: String,
        noWa: String,
        buktiUri: Uri?
    ): Pair<String, AccessState> = withContext(Dispatchers.IO) {
        val encodedProof = if (buktiUri != null) encodePhotoBase64(buktiUri) else ""
        val body = JSONObject()
            .put("nama", nama)
            .put("no_wa", noWa)
            .put("bukti_foto", encodedProof)
        val res = requestJson("/sirekos/api.php?a=subscribe_qris", body)
        val msg = res.optString("msg", "Konfirmasi QRIS terkirim!")
        msg to parseAccess(res.optJSONObject("access"))
    }

    suspend fun redeemCode(kode: String): Pair<String, AccessState> = withContext(Dispatchers.IO) {
        val res = requestJson("/sirekos/api.php?a=redeem_code", JSONObject().put("kode", kode))
        val msg = res.optString("msg", "Akses berhasil dipulihkan!")
        msg to parseAccess(res.optJSONObject("access"))
    }

    suspend fun submitKos(form: OwnerFormState): String = withContext(Dispatchers.IO) {
        val fotos = JSONArray()
        for (uri in form.photos.take(6)) {
            fotos.put(encodePhotoBase64(uri))
        }
        val fasilitas = JSONArray()
        form.fasilitas.forEach { fasilitas.put(it) }
        val body = JSONObject()
            .put("nama_kos", form.namaKos.trim())
            .put("pengirim", form.pengirim.trim())
            .put("wa", form.wa.trim())
            .put("kota", form.kota.trim())
            .put("kecamatan", form.kecamatan.trim())
            .put("lokasi", form.lokasi.trim())
            .put("tipe_penghuni", form.tipePenghuni.lowercase(Locale.ROOT))
            .put("kamar_tersedia", form.kamarTersedia.trim().ifBlank { "1" })
            .put("harga_harian", form.hargaHarian.trim())
            .put("harga_mingguan", form.hargaMingguan.trim())
            .put("harga_bulanan", form.hargaBulanan.trim())
            .put("deskripsi", form.deskripsi.trim())
            .put("fasilitas", fasilitas)
            .put("fotos", fotos)
        val res = requestJson("/sirekos/api.php?a=submit", body)
        res.optString("msg", "Data kos berhasil dikirim!")
    }

    suspend fun saveImageToGallery(url: String, fileName: String): Boolean =
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val bytes = resp.body?.bytes() ?: return@withContext false
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            Environment.DIRECTORY_PICTURES + "/SiRekos"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                } ?: return@withContext false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            }
        }

    private fun encodePhotoBase64(uri: Uri): String {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sample > 1600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IOException("Foto tidak bisa dibaca.")
        try {
            val out = ByteArrayOutputStream()
            if (!bmp.compress(Bitmap.CompressFormat.JPEG, 84, out)) {
                throw IOException("Foto gagal dikompres.")
            }
            return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } finally {
            bmp.recycle()
        }
    }

    private fun requestJson(path: String, body: JSONObject?): JSONObject {
        val builder = Request.Builder()
            .url(SITE + path)
            .header("Accept", "application/json")
            .header("X-SR-Device", deviceId)

        val session = prefs.getString("session_trsid", "").orEmpty()
        if (session.isNotBlank()) {
            builder.header("Cookie", "trsid=$session")
        }

        if (body != null) {
            builder.post(body.toString().toRequestBody(JSON_MEDIA))
        } else {
            builder.get()
        }

        client.newCall(builder.build()).execute().use { resp ->
            for (cookie in resp.headers("Set-Cookie")) {
                val pair = cookie.substringBefore(";").trim()
                if (pair.startsWith("trsid=")) {
                    val value = pair.removePrefix("trsid=")
                    if (value.isBlank() || value.equals("deleted", ignoreCase = true)) {
                        prefs.edit().remove("session_trsid").apply()
                    } else {
                        prefs.edit().putString("session_trsid", value).apply()
                    }
                }
            }
            val raw = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrNull()
                ?: throw ApiException(
                    resp.code,
                    "Server merespons tidak sesuai (HTTP ${resp.code}). Coba lagi sebentar."
                )
            if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                val msg = json.optString("msg", "Permintaan gagal (HTTP ${resp.code}).")
                throw ApiException(resp.code, msg, json)
            }
            return json
        }
    }

    fun parseAccess(obj: JSONObject?): AccessState {
        if (obj == null) return AccessState(deviceId = deviceId)
        val pricing = obj.optJSONObject("pricing")
        val subObj = obj.optJSONObject("subscription")
        val pendObj = obj.optJSONObject("pending_order")
        return AccessState(
            deviceId = obj.optString("device_id", deviceId),
            role = obj.optString("role", "penyewa"),
            roleSelected = obj.optBoolean("role_selected", false),
            trialStarted = obj.optBoolean("trial_started", false),
            trialRemaining = obj.optInt("trial_remaining", 120),
            locked = obj.optBoolean("locked", false),
            reason = obj.optString("reason", "not_started"),
            qrisImage = pricing?.optString("qris_image", "/assets/qris_k1pnet.jpg")
                ?.ifBlank { "/assets/qris_k1pnet.jpg" } ?: "/assets/qris_k1pnet.jpg",
            subPrice = pricing?.optLong("sub_price", 5000L) ?: 5000L,
            subscription = subObj?.let {
                SubscriptionInfo(
                    kodeAkses = it.optString("kode_akses"),
                    aktifMulai = it.optString("aktif_mulai"),
                    aktifSampai = it.optString("aktif_sampai"),
                    status = it.optString("status")
                )
            },
            pendingOrder = pendObj?.let {
                PendingOrder(
                    id = it.optString("id"),
                    kodeAkses = it.optString("kode_akses"),
                    status = it.optString("status"),
                    dibuatPada = it.optString("dibuat_pada")
                )
            }
        )
    }

    private fun parseUser(obj: JSONObject?): UserInfo? {
        if (obj == null) return null
        val id = obj.optString("id")
        if (id.isBlank()) return null
        return UserInfo(
            id = id,
            nama = obj.optString("nama", "Akun TernakRejeki"),
            wa = obj.optString("wa", ""),
            email = obj.optString("email", ""),
            role = obj.optString("role", ""),
            saldo = obj.optLong("saldo", 0L)
        )
    }

    private fun parseKos(obj: JSONObject): KosItem {
        fun strList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length())
                .mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() && it != "null" } }
        }
        val siklusRaw = obj.opt("siklus")
        val siklus = when (siklusRaw) {
            is JSONArray -> strList("siklus")
            is String -> siklusRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            else -> emptyList()
        }
        return KosItem(
            id = obj.optString("id"),
            kode = obj.optString("kode"),
            namaKos = obj.optString("nama_kos", "Kos"),
            pengirim = obj.optString("pengirim"),
            kota = obj.optString("kota"),
            kecamatan = obj.optString("kecamatan"),
            lokasi = obj.optString("lokasi"),
            tipePenghuni = obj.optString("tipe_penghuni", "campur"),
            hargaLabel = obj.optString("harga_label", "Hubungi pemilik"),
            hargaHarian = obj.optLong("harga_harian", 0L),
            hargaMingguan = obj.optLong("harga_mingguan", 0L),
            hargaBulanan = obj.optLong("harga_bulanan", 0L),
            siklus = siklus,
            fasilitas = strList("fasilitas"),
            wa = strList("wa"),
            waCount = obj.optInt("wa_count", strList("wa").size),
            foto = strList("foto"),
            deskripsi = obj.optString("deskripsi"),
            sumber = obj.optString("sumber"),
            terverifikasi = obj.optBoolean("terverifikasi", false) || obj.optInt("terverifikasi", 0) == 1,
            kamarTersedia = obj.optInt("kamar_tersedia", 1),
            views = obj.optLong("views", 0L),
            waClicks = obj.optLong("wa_clicks", 0L),
            dibuatPada = obj.optString("dibuat_pada"),
            locked = obj.optBoolean("locked", false)
        )
    }
}
