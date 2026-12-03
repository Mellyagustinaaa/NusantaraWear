package com.example.nusantarawear_new1.utils

import java.util.Locale

object Constants {
    // Firestore Collections
    const val COLLECTION_USERS = "users"
    const val COLLECTION_PRODUCTS = "products"

    // Firebase Storage Path
    const val STORAGE_PRODUCTS_PATH = "products"

    // Filter global
    const val CATEGORY_ALL = "Semua"

    // Kategori produk: dibatasi ketat pada 5 pulau besar Indonesia
    const val ISLAND_SUMATRA = "Sumatra"
    const val ISLAND_JAWA = "Jawa"
    const val ISLAND_KALIMANTAN = "Kalimantan"
    const val ISLAND_SULAWESI = "Sulawesi"
    const val ISLAND_PAPUA = "Papua"

    val PRODUCT_CATEGORIES = listOf(
        ISLAND_SUMATRA,
        ISLAND_JAWA,
        ISLAND_KALIMANTAN,
        ISLAND_SULAWESI,
        ISLAND_PAPUA
    )

    fun isValidIsland(value: String?): Boolean {
        val v = value?.trim().orEmpty()
        return PRODUCT_CATEGORIES.any { it.equals(v, ignoreCase = true) }
    }

    /** Mengembalikan nama pulau baku (huruf kapital sesuai daftar) atau null. */
    fun canonicalIsland(value: String?): String? {
        val v = value?.trim().orEmpty()
        return PRODUCT_CATEGORIES.firstOrNull { it.equals(v, ignoreCase = true) }
    }

    /**
     * Memetakan data lama (kategori jenis busana / asal daerah / nama produk) ke salah satu
     * dari 5 pulau. Mengembalikan null jika daerah tidak termasuk 5 pulau (mis. Bali, NTT).
     */
    fun resolveIsland(kategori: String?, asalDaerah: String?, namaProduk: String?): String? {
        canonicalIsland(kategori)?.let { return it }
        val text = listOf(asalDaerah, namaProduk, kategori)
            .joinToString(" ") { it.orEmpty() }
            .lowercase(Locale.ROOT)
        return when {
            listOf("aceh", "sumatera", "sumatra", "batak", "ulos", "minang", "padang",
                "palembang", "lepus", "pandai sikek", "riau", "jambi", "bengkulu", "lampung", "melayu")
                .any { text.contains(it) } -> ISLAND_SUMATRA
            listOf("jawa", "solo", "yogya", "jogja", "cirebon", "mega mendung", "sunda",
                "betawi", "jakarta", "banten", "jawi jangkep", "kebaya", "sogan", "madura")
                .any { text.contains(it) } -> ISLAND_JAWA
            listOf("kalimantan", "dayak", "banjar", "sasirangan", "pontianak", "borneo")
                .any { text.contains(it) } -> ISLAND_KALIMANTAN
            listOf("sulawesi", "bugis", "bodo", "makassar", "toraja", "minahasa", "gorontalo", "buton")
                .any { text.contains(it) } -> ISLAND_SULAWESI
            listOf("papua", "sali", "koteka", "asmat", "cenderawasih", "jayapura")
                .any { text.contains(it) } -> ISLAND_PAPUA
            else -> null
        }
    }

    // Intent Extras
    const val EXTRA_PRODUCT_ID = "extra_product_id"
    const val EXTRA_PRODUCT_NAME = "extra_product_name"
    const val EXTRA_PRODUCT_ASAL_DAERAH = "extra_product_asal_daerah"
    const val EXTRA_PRODUCT_DESC = "extra_product_desc"
    const val EXTRA_PRODUCT_PRICE = "extra_product_price"
    const val EXTRA_PRODUCT_CATEGORY = "extra_product_category"
    const val EXTRA_PRODUCT_STOCK = "extra_product_stock"
    const val EXTRA_PRODUCT_IMAGE_URL = "extra_product_image_url"
    const val EXTRA_PRODUCT_CREATED_AT = "extra_product_created_at"
    const val EXTRA_PRODUCT_UPDATED_AT = "extra_product_updated_at"
    const val EXTRA_PRODUCT_SELLER_ID = "extra_product_seller_id"
    const val EXTRA_PRODUCT_SELLER_NAME = "extra_product_seller_name"
    const val EXTRA_PRODUCT_SELLER_WHATSAPP = "extra_product_seller_whatsapp"
    const val EXTRA_PRODUCT_SELLER_ADDRESS = "extra_product_seller_address"
}
