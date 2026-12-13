package com.ternakrejeki.sirekos.data

import android.net.Uri

data class KosItem(
    val id: String,
    val kode: String,
    val namaKos: String,
    val pengirim: String,
    val kota: String,
    val kecamatan: String,
    val lokasi: String,
    val tipePenghuni: String,
    val hargaLabel: String,
    val hargaHarian: Long,
    val hargaMingguan: Long,
    val hargaBulanan: Long,
    val siklus: List<String>,
    val fasilitas: List<String>,
    val wa: List<String>,
    val waCount: Int,
    val foto: List<String>,
    val deskripsi: String,
    val sumber: String,
    val terverifikasi: Boolean,
    val kamarTersedia: Int,
    val views: Long,
    val waClicks: Long,
    val dibuatPada: String,
    val locked: Boolean
) {
    val locationShort: String
        get() = when {
            kecamatan.isNotBlank() && kota.isNotBlank() -> "$kecamatan, $kota"
            kota.isNotBlank() -> kota
            kecamatan.isNotBlank() -> kecamatan
            else -> lokasi.ifBlank { "Indonesia" }
        }

    val minPrice: Long
        get() = listOf(hargaHarian, hargaMingguan, hargaBulanan)
            .filter { it > 0L }
            .minOrNull() ?: Long.MAX_VALUE

    val popularityScore: Long
        get() = waClicks * 3L + views
}

data class UserInfo(
    val id: String,
    val nama: String,
    val wa: String,
    val email: String,
    val role: String,
    val saldo: Long
)

data class SubscriptionInfo(
    val kodeAkses: String,
    val aktifMulai: String,
    val aktifSampai: String,
    val status: String
)

data class PendingOrder(
    val id: String,
    val kodeAkses: String,
    val status: String,
    val dibuatPada: String
)

data class AccessState(
    val deviceId: String = "",
    val role: String = "penyewa",
    val roleSelected: Boolean = false,
    val trialStarted: Boolean = false,
    val trialRemaining: Int = 120,
    val locked: Boolean = false,
    val reason: String = "not_started",
    val qrisImage: String = "/assets/qris_k1pnet.jpg",
    val subPrice: Long = 5000L,
    val subscription: SubscriptionInfo? = null,
    val pendingOrder: PendingOrder? = null
)

data class OwnerFormState(
    val namaKos: String = "",
    val pengirim: String = "",
    val wa: String = "",
    val kota: String = "",
    val kecamatan: String = "",
    val lokasi: String = "",
    val tipePenghuni: String = "campur",
    val kamarTersedia: String = "1",
    val hargaHarian: String = "",
    val hargaMingguan: String = "",
    val hargaBulanan: String = "",
    val deskripsi: String = "",
    val fasilitas: Set<String> = emptySet(),
    val photos: List<Uri> = emptyList()
)

enum class KosFilter(val label: String) {
    SEMUA("Semua"),
    ADA_FOTO("Ada Foto"),
    ADA_WA("Ada WA"),
    HARIAN("Harian"),
    MINGGUAN("Mingguan"),
    BULANAN("Bulanan"),
    PUTRA("Putra"),
    PUTRI("Putri"),
    CAMPUR("Campur"),
    HEMAT("Hemat")
}

enum class KosSort(val label: String) {
    REKOMENDASI("Rekomendasi"),
    TERMURAH("Termurah"),
    TERPOPULER("Terpopuler"),
    TERBARU("Terbaru")
}

val DEFAULT_FACILITIES = listOf(
    "Free WiFi", "Listrik", "Air", "Kasur", "Lemari", "Kipas Angin", "AC",
    "KM Dalam", "KM Luar", "Dapur Umum", "Parkir Motor", "Bebas Jam Malam", "Bukan LV"
)
