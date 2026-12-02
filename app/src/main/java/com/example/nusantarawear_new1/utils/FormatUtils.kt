package com.example.nusantarawear_new1.utils

import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.LazyHeaders
import com.example.nusantarawear_new1.R
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val indonesiaLocale: Locale = Locale.forLanguageTag("id-ID")

    private val rupiahFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(indonesiaLocale).apply {
            maximumFractionDigits = 0
        }
    }

    fun formatRupiah(amount: Long): String {
        val formatted = rupiahFormat.format(amount)
        return if (formatted.startsWith("Rp") && !formatted.startsWith("Rp ")) {
            formatted.replaceFirst("Rp", "Rp ")
        } else {
            formatted
        }
    }

    fun formatDate(timestamp: Long): String {
        if (timestamp <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMMM yyyy, HH:mm", indonesiaLocale)
        return sdf.format(Date(timestamp))
    }

    fun isRemoteOrLocalUri(imageUrl: String): Boolean {
        val url = imageUrl.trim().lowercase(Locale.ROOT)
        return url.startsWith("http://") ||
            url.startsWith("https://") ||
            url.startsWith("content://") ||
            url.startsWith("file://") ||
            url.startsWith("data:image")
    }

    fun buildGlideModel(imageUrl: String): Any {
        val trimmed = imageUrl.trim()
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            GlideUrl(
                trimmed,
                LazyHeaders.Builder()
                    .addHeader(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36 NusantaraWear/1.0"
                    )
                    .build()
            )
        } else {
            trimmed
        }
    }

    fun getCategoryPlaceholderRes(
        kategori: String,
        imageUrl: String = "",
        namaProduk: String = ""
    ): Int {
        val urlKey = imageUrl.trim().lowercase(Locale.ROOT)
        val nameKey = namaProduk.trim().lowercase(Locale.ROOT)

        when {
            nameKey.contains("ulee balang") || urlKey.contains("linto_baro") ->
                return R.drawable.img_adat_aceh
            nameKey.contains("jawi jangkep") || urlKey.contains("javanese_traditional") ->
                return R.drawable.img_adat_jawa
            nameKey.contains("baju bodo") || urlKey.contains("baju_bodo") ->
                return R.drawable.img_adat_bugis
            nameKey.contains("payas agung") || urlKey.contains("balinese_traditional") ->
                return R.drawable.img_adat_bali
            nameKey.contains("ulos") || nameKey.contains("batak") || urlKey.contains("ulos_batak") ->
                return R.drawable.img_adat_batak
            urlKey.contains("img_batik_sogan") || nameKey.contains("sogan") ->
                return R.drawable.img_batik_sogan
            urlKey.contains("img_batik_megamendung") || nameKey.contains("mega mendung") ->
                return R.drawable.img_batik_megamendung
            urlKey.contains("img_songket_palembang") || nameKey.contains("lepus") || nameKey.contains("palembang") ->
                return R.drawable.img_songket_palembang
            urlKey.contains("img_songket_minang") || nameKey.contains("pandai sikek") || nameKey.contains("minang") ->
                return R.drawable.img_songket_minang
        }

        return when (kategori.trim().lowercase(Locale.ROOT)) {
            "pakaian pengantin" -> R.drawable.img_adat_bali
            "pakaian formal" -> R.drawable.img_adat_jawa
            "pakaian pesta" -> R.drawable.img_adat_bugis
            "pakaian upacara" -> R.drawable.img_adat_batak
            "batik" -> R.drawable.img_fashion_batik
            "tenun" -> R.drawable.img_fashion_tenun
            "songket" -> R.drawable.img_fashion_songket
            "kebaya" -> R.drawable.img_fashion_kebaya
            "fashion etnik" -> R.drawable.img_fashion_etnik
            "aksesoris lokal" -> R.drawable.img_fashion_aksesoris
            else -> R.drawable.img_fashion_batik
        }
    }
}
