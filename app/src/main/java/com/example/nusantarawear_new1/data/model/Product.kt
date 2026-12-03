package com.example.nusantarawear_new1.data.model

import com.example.nusantarawear_new1.utils.Constants
import com.google.firebase.firestore.DocumentSnapshot
import java.io.Serializable

data class Product(
    val id: String = "",
    val namaProduk: String = "",
    val asalDaerah: String = Constants.ISLAND_JAWA,
    val deskripsi: String = "",
    val harga: Long = 0L,
    val kategori: String = Constants.ISLAND_JAWA,
    val stok: Int = 10,
    val imageUrl: String = "",
    val sellerId: String = "",
    val sellerName: String = "NusantaraWear Official",
    val sellerWhatsApp: String = "",
    val sellerAddress: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) : Serializable {

    val resolvedIsland: String
        get() = Constants.resolveIsland(kategori, asalDaerah, namaProduk) ?: Constants.ISLAND_JAWA

    val resolvedAsalDaerah: String
        get() = asalDaerah.takeIf { it.isNotBlank() && !it.equals("Nusantara", ignoreCase = true) }
            ?: resolvedIsland

    fun toMap(): Map<String, Any> {
        val island = resolvedIsland
        return mapOf(
            "id" to id,
            "namaProduk" to namaProduk,
            "nama" to namaProduk,
            "asalDaerah" to resolvedAsalDaerah,
            "deskripsi" to deskripsi,
            "harga" to harga,
            "kategori" to island,
            "stok" to stok,
            "imageUrl" to imageUrl,
            "gambarUrl" to imageUrl,
            "sellerId" to sellerId,
            "sellerName" to sellerName,
            "sellerWhatsApp" to sellerWhatsApp,
            "sellerAddress" to sellerAddress,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt
        )
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): Product? {
            if (!doc.exists()) return null
            val id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: doc.id
            val namaProduk = doc.getString("namaProduk")?.takeIf { it.isNotBlank() }
                ?: doc.getString("nama")
                ?: ""
            val rawAsal = doc.getString("asalDaerah").orEmpty()
            val rawKategori = doc.getString("kategori").orEmpty()
            val island = Constants.resolveIsland(rawKategori, rawAsal, namaProduk) ?: Constants.ISLAND_JAWA
            val deskripsi = doc.getString("deskripsi") ?: ""
            val harga = (doc.get("harga") as? Number)?.toLong() ?: 0L
            val stok = (doc.get("stok") as? Number)?.toInt() ?: 10
            val imageUrl = doc.getString("imageUrl")?.takeIf { it.isNotBlank() }
                ?: doc.getString("gambarUrl")
                ?: ""
            val sellerId = doc.getString("sellerId").orEmpty()
            val sellerName = doc.getString("sellerName")?.takeIf { it.isNotBlank() }
                ?: "NusantaraWear Official"
            val sellerWhatsApp = doc.getString("sellerWhatsApp")
                ?.takeIf { it.isNotBlank() }
                ?: doc.getString("whatsapp")
                ?: ""
            val sellerAddress = doc.getString("sellerAddress")
                ?.takeIf { it.isNotBlank() }
                ?: doc.getString("alamatToko")
                ?: rawAsal.ifBlank { island }
            val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
            val updatedAt = (doc.get("updatedAt") as? Number)?.toLong() ?: createdAt

            return Product(
                id = id,
                namaProduk = namaProduk,
                asalDaerah = rawAsal.ifBlank { island },
                deskripsi = deskripsi,
                harga = harga,
                kategori = island,
                stok = stok,
                imageUrl = imageUrl,
                sellerId = sellerId,
                sellerName = sellerName,
                sellerWhatsApp = sellerWhatsApp,
                sellerAddress = sellerAddress,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
        }
    }
}
