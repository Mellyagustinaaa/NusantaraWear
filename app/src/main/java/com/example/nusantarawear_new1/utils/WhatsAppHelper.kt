package com.example.nusantarawear_new1.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * Utilitas pembelian langsung via WhatsApp (langsung ke aplikasi WhatsApp / WhatsApp Business).
 */
object WhatsAppHelper {

    private const val PKG_WHATSAPP = "com.whatsapp"
    private const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    /**
     * Normalisasi nomor ke format internasional Indonesia "62..." tanpa "+", spasi, atau tanda hubung.
     * Contoh: "0812-3456 7890" -> "6281234567890", "+62 812..." -> "62812...", "812..." -> "62812...".
     * Mengembalikan null jika nomor kosong atau tidak valid.
     */
    fun normalize(raw: String?): String? {
        var digits = raw.orEmpty().filter { it.isDigit() }
        if (digits.isEmpty()) return null
        digits = when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> return null
        }
        // Nomor seluler Indonesia: 62 + 8xx..., total 10–15 digit
        if (!digits.startsWith("628")) return null
        if (digits.length !in 10..15) return null
        return digits
    }

    fun isValid(raw: String?): Boolean = normalize(raw) != null

    fun buildProductMessage(
        namaProduk: String,
        pulau: String,
        hargaFormatted: String,
        buyerName: String?,
        buyerAddress: String? = null
    ): String {
        val greeting = if (buyerName.isNullOrBlank()) "Halo" else "Halo, saya $buyerName"
        val addressLine = if (!buyerAddress.isNullOrBlank()) {
            "\n• Alamat Pengiriman: ${buyerAddress.trim()}"
        } else {
            ""
        }
        return "$greeting. Saya tertarik membeli produk dari NusantaraWear:\n\n" +
            "• Nama Produk: $namaProduk\n" +
            "• Asal Pulau: $pulau\n" +
            "• Harga: $hargaFormatted$addressLine\n\n" +
            "Apakah produk ini masih tersedia?"
    }

    /**
     * Membuka langsung aplikasi WhatsApp / WhatsApp Business menuju nomor penjual.
     * Hanya fallback ke browser (wa.me) apabila aplikasi WhatsApp tidak terpasang di perangkat.
     */
    fun openChat(context: Context, rawNumber: String?, message: String): Boolean {
        val number = normalize(rawNumber)
        if (number == null) {
            Toast.makeText(
                context,
                "Nomor WhatsApp penjual belum tersedia atau tidak valid. Silakan hubungi penjual melalui kanal lain.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }

        val encodedMsg = Uri.encode(message)
        val deepLinkUri = Uri.parse("whatsapp://send?phone=$number&text=$encodedMsg")
        val waMeUri = Uri.parse("https://wa.me/$number?text=$encodedMsg")

        // 1. Coba buka langsung di aplikasi WhatsApp atau WhatsApp Business (tanpa lewat Chrome)
        val candidatePackages = listOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS)
        for (pkg in candidatePackages) {
            if (isAppInstalled(context, pkg)) {
                try {
                    val waIntent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
                        setPackage(pkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(waIntent)
                    return true
                } catch (_: Exception) {
                    try {
                        val waWebDirect = Intent(Intent.ACTION_VIEW, waMeUri).apply {
                            setPackage(pkg)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(waWebDirect)
                        return true
                    } catch (_: Exception) {
                    }
                }
            }
        }

        // 2. Coba scheme whatsapp:// secara umum (jika ada klon/dual WhatsApp)
        try {
            val genericWaIntent = Intent(Intent.ACTION_VIEW, deepLinkUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(genericWaIntent)
            return true
        } catch (_: ActivityNotFoundException) {
            // WhatsApp tidak terpasang di perangkat ini (mis. Emulator) -> fallback aman ke wa.me
        } catch (_: Exception) {
        }

        // 3. Fallback aman ke browser wa.me disertai informasi ramah
        return try {
            Toast.makeText(
                context,
                "Aplikasi WhatsApp tidak terpasang di perangkat ini. Membuka tautan WhatsApp melalui browser...",
                Toast.LENGTH_LONG
            ).show()
            val fallbackIntent = Intent(Intent.ACTION_VIEW, waMeUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
            true
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "WhatsApp tidak ditemukan di perangkat ini. Silakan pasang WhatsApp terlebih dahulu.",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }

    private fun isAppInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}
