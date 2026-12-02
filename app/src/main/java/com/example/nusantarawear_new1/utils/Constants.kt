package com.example.nusantarawear_new1.utils

object Constants {
    // Firestore Collections
    const val COLLECTION_USERS = "users"
    const val COLLECTION_PRODUCTS = "products"

    // Firebase Storage Path
    const val STORAGE_PRODUCTS_PATH = "products"

    // Categories
    const val CATEGORY_ALL = "Semua"
    const val CATEGORY_PAKAIAN_PENGANTIN = "Pakaian Pengantin"
    const val CATEGORY_PAKAIAN_FORMAL = "Pakaian Formal"
    const val CATEGORY_PAKAIAN_PESTA = "Pakaian Pesta"
    const val CATEGORY_PAKAIAN_UPACARA = "Pakaian Upacara"
    const val CATEGORY_BATIK = "Batik"
    const val CATEGORY_SONGKET = "Songket"
    const val CATEGORY_TENUN = "Tenun"
    const val CATEGORY_KEBAYA = "Kebaya"
    const val CATEGORY_FASHION_ETNIK = "Fashion Etnik"
    const val CATEGORY_AKSESORIS = "Aksesoris Lokal"

    val PRODUCT_CATEGORIES = listOf(
        CATEGORY_PAKAIAN_PENGANTIN,
        CATEGORY_PAKAIAN_FORMAL,
        CATEGORY_PAKAIAN_PESTA,
        CATEGORY_PAKAIAN_UPACARA,
        CATEGORY_BATIK,
        CATEGORY_SONGKET,
        CATEGORY_TENUN,
        CATEGORY_KEBAYA,
        CATEGORY_FASHION_ETNIK,
        CATEGORY_AKSESORIS
    )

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
}
