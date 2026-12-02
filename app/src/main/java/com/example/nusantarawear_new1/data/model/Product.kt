package com.example.nusantarawear_new1.data.model

import com.google.firebase.firestore.DocumentSnapshot
import java.io.Serializable

data class Product(
    val id: String = "",
    val namaProduk: String = "",
    val asalDaerah: String = "Nusantara",
    val deskripsi: String = "",
    val harga: Long = 0L,
    val kategori: String = "",
    val stok: Int = 10,
    val imageUrl: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) : Serializable {

    val resolvedAsalDaerah: String
        get() = inferAsalDaerah(id, namaProduk, asalDaerah)

    fun toMap(): Map<String, Any> {
        val origin = resolvedAsalDaerah
        return mapOf(
            "id" to id,
            "namaProduk" to namaProduk,
            "nama" to namaProduk,
            "asalDaerah" to origin,
            "deskripsi" to deskripsi,
            "harga" to harga,
            "kategori" to kategori,
            "stok" to stok,
            "imageUrl" to imageUrl,
            "gambarUrl" to imageUrl,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt
        )
    }

    companion object {
        fun inferAsalDaerah(id: String, namaProduk: String, rawAsal: String): String {
            if (rawAsal.isNotBlank() && !rawAsal.equals("Nusantara", ignoreCase = true)) {
                return rawAsal
            }
            val combined = "$id $namaProduk".lowercase()
            return when {
                combined.contains("adat-001") || combined.contains("ulee balang") || combined.contains("aceh") -> "Aceh"
                combined.contains("adat-002") || combined.contains("jawi jangkep") || combined.contains("solo") -> "Jawa Tengah"
                combined.contains("adat-003") || combined.contains("baju bodo") || combined.contains("bugis") -> "Sulawesi Selatan"
                combined.contains("adat-004") || combined.contains("payas agung") || combined.contains("bali") -> "Bali"
                combined.contains("adat-005") || combined.contains("ulos") || combined.contains("batak") -> "Sumatera Utara"
                combined.contains("megamendung") || combined.contains("cirebon") -> "Jawa Barat"
                combined.contains("palembang") || combined.contains("lepus") -> "Sumatera Selatan"
                combined.contains("pandai sikek") || combined.contains("minang") -> "Sumatera Barat"
                else -> rawAsal.ifBlank { "Nusantara" }
            }
        }

        fun fromDocument(doc: DocumentSnapshot): Product? {
            if (!doc.exists()) return null
            val id = doc.getString("id")?.takeIf { it.isNotBlank() } ?: doc.id
            val namaProduk = doc.getString("namaProduk")?.takeIf { it.isNotBlank() }
                ?: doc.getString("nama")
                ?: ""
            val rawAsal = doc.getString("asalDaerah").orEmpty()
            val asalDaerah = inferAsalDaerah(id, namaProduk, rawAsal)
            val deskripsi = doc.getString("deskripsi") ?: ""
            val harga = (doc.get("harga") as? Number)?.toLong() ?: 0L
            val kategori = doc.getString("kategori") ?: ""
            val stok = (doc.get("stok") as? Number)?.toInt() ?: 10
            val imageUrl = doc.getString("imageUrl")?.takeIf { it.isNotBlank() }
                ?: doc.getString("gambarUrl")
                ?: ""
            val createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
            val updatedAt = (doc.get("updatedAt") as? Number)?.toLong() ?: createdAt

            return Product(
                id = id,
                namaProduk = namaProduk,
                asalDaerah = asalDaerah,
                deskripsi = deskripsi,
                harga = harga,
                kategori = kategori,
                stok = stok,
                imageUrl = imageUrl,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
        }
    }
}
