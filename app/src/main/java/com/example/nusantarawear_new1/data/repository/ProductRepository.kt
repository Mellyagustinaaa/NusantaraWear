package com.example.nusantarawear_new1.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.utils.Constants
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

class ProductRepository {

    private val firestore: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }

    private val storage: FirebaseStorage?
        get() = try {
            FirebaseStorage.getInstance()
        } catch (e: Exception) {
            null
        }

    suspend fun getAllProducts(): Result<List<Product>> {
        val db = firestore ?: return Result.success(
            demoProducts.sortedByDescending { if (it.updatedAt > 0L) it.updatedAt else it.createdAt }
        )

        return try {
            val snapshot = db.collection(Constants.COLLECTION_PRODUCTS)
                .get()
                .await()

            var products = snapshot.documents
                .mapNotNull { Product.fromDocument(it) }

            val requiredAdatIds = setOf("ADAT-001", "ADAT-002", "ADAT-003", "ADAT-004", "ADAT-005")
            val existingIds = products.map { it.id }.toSet()
            val hasAllAdat = requiredAdatIds.all { it in existingIds }
            val hasBatik = products.any { it.kategori.equals(Constants.CATEGORY_BATIK, ignoreCase = true) }
            val hasSongket = products.any { it.kategori.equals(Constants.CATEGORY_SONGKET, ignoreCase = true) }

            if (!hasSeededInitialCatalog && (!hasAllAdat || !hasBatik || !hasSongket)) {
                hasSeededInitialCatalog = true
                val seeded = seedInitialCatalog(db, products)
                products = seeded
            }

            val sortedProducts = products
                .sortedByDescending { if (it.updatedAt > 0L) it.updatedAt else it.createdAt }

            Result.success(sortedProducts)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirestoreError(e)))
        }
    }

    suspend fun getProductById(productId: String): Result<Product> {
        val db = firestore ?: run {
            val found = demoProducts.find { it.id == productId }
                ?: demoProducts.firstOrNull()
                ?: Product(
                    id = "demo_default",
                    namaProduk = "Batik Solo Premium",
                    deskripsi = "Deskripsi busana etnik Nusantara",
                    harga = 250000L,
                    kategori = Constants.CATEGORY_BATIK,
                    stok = 10,
                    imageUrl = "",
                    createdAt = System.currentTimeMillis()
                )
            return Result.success(found)
        }

        return try {
            val doc = db.collection(Constants.COLLECTION_PRODUCTS)
                .document(productId)
                .get()
                .await()

            val product = Product.fromDocument(doc)
                ?: return Result.failure(IllegalArgumentException("Data produk tidak ditemukan di Cloud Firestore."))

            Result.success(product)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirestoreError(e)))
        }
    }

    suspend fun uploadProductImage(imageUri: Uri): Result<String> {
        val uriString = imageUri.toString()
        if (uriString.startsWith("http://") ||
            uriString.startsWith("https://") ||
            uriString.startsWith("data:image") ||
            uriString.startsWith("drawable://")
        ) {
            return Result.success(uriString)
        }

        val firebaseStorage = storage ?: return Result.success(
            encodeUriToDataUrl(imageUri) ?: uriString
        )

        return try {
            val fileName = "product_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
            val imageRef = firebaseStorage.reference
                .child(Constants.STORAGE_PRODUCTS_PATH)
                .child(fileName)

            imageRef.putFile(imageUri).await()
            val downloadUrl = imageRef.downloadUrl.await().toString()
            Result.success(downloadUrl)
        } catch (e: Exception) {
            val fallbackDataUrl = encodeUriToDataUrl(imageUri)
            if (fallbackDataUrl != null) {
                Result.success(fallbackDataUrl)
            } else {
                Result.failure(Exception(mapStorageError(e)))
            }
        }
    }

    private suspend fun encodeUriToDataUrl(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val context = FirebaseApp.getInstance().applicationContext
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (originalBitmap == null) return@withContext null

            val maxDimension = 600
            val ratio = minOf(
                maxDimension.toFloat() / originalBitmap.width.toFloat(),
                maxDimension.toFloat() / originalBitmap.height.toFloat(),
                1.0f
            )
            val width = (originalBitmap.width * ratio).toInt().coerceAtLeast(1)
            val height = (originalBitmap.height * ratio).toInt().coerceAtLeast(1)
            val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, width, height, true)

            val outputStream = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
            val bytes = outputStream.toByteArray()
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:image/jpeg;base64,$base64"
        } catch (_: Exception) {
            null
        }
    }

    suspend fun createProduct(
        namaProduk: String,
        deskripsi: String,
        harga: Long,
        kategori: String,
        stok: Int,
        imageUri: Uri?
    ): Result<Product> {
        val db = firestore ?: run {
            val now = System.currentTimeMillis()
            val newProduct = Product(
                id = "demo_${now}",
                namaProduk = namaProduk.trim(),
                deskripsi = deskripsi.trim(),
                harga = harga,
                kategori = kategori.trim(),
                stok = stok,
                imageUrl = imageUri?.toString().orEmpty(),
                createdAt = now,
                updatedAt = now
            )
            demoProducts.add(0, newProduct)
            return Result.success(newProduct)
        }

        return try {
            var uploadedImageUrl = ""
            if (imageUri != null) {
                val uploadResult = uploadProductImage(imageUri)
                if (uploadResult.isFailure) {
                    return Result.failure(
                        uploadResult.exceptionOrNull()
                            ?: Exception("Gagal mengunggah gambar produk ke Firebase Storage.")
                    )
                }
                uploadedImageUrl = uploadResult.getOrDefault("")
            }

            val docRef = db.collection(Constants.COLLECTION_PRODUCTS).document()
            val now = System.currentTimeMillis()
            val newProduct = Product(
                id = docRef.id,
                namaProduk = namaProduk.trim(),
                deskripsi = deskripsi.trim(),
                harga = harga,
                kategori = kategori.trim(),
                stok = stok,
                imageUrl = uploadedImageUrl,
                createdAt = now,
                updatedAt = now
            )

            docRef.set(newProduct.toMap()).await()
            Result.success(newProduct)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirestoreError(e)))
        }
    }

    suspend fun updateProduct(
        productId: String,
        namaProduk: String,
        deskripsi: String,
        harga: Long,
        kategori: String,
        stok: Int,
        currentImageUrl: String,
        newImageUri: Uri?,
        createdAt: Long
    ): Result<Product> {
        val db = firestore ?: run {
            val now = System.currentTimeMillis()
            val finalImage = newImageUri?.toString() ?: currentImageUrl
            val updated = Product(
                id = productId,
                namaProduk = namaProduk.trim(),
                deskripsi = deskripsi.trim(),
                harga = harga,
                kategori = kategori.trim(),
                stok = stok,
                imageUrl = finalImage,
                createdAt = if (createdAt > 0L) createdAt else now,
                updatedAt = now
            )
            val index = demoProducts.indexOfFirst { it.id == productId }
            if (index != -1) {
                demoProducts[index] = updated
            } else {
                demoProducts.add(0, updated)
            }
            return Result.success(updated)
        }

        return try {
            var finalImageUrl = currentImageUrl
            if (newImageUri != null) {
                val uploadResult = uploadProductImage(newImageUri)
                if (uploadResult.isFailure) {
                    return Result.failure(
                        uploadResult.exceptionOrNull()
                            ?: Exception("Gagal mengunggah gambar produk baru ke Firebase Storage.")
                    )
                }
                finalImageUrl = uploadResult.getOrDefault(currentImageUrl)

                if (currentImageUrl.isNotBlank() && isFirebaseStorageUrl(currentImageUrl)) {
                    deleteImageFromStorageSafely(currentImageUrl)
                }
            }

            val now = System.currentTimeMillis()
            val updatedProduct = Product(
                id = productId,
                namaProduk = namaProduk.trim(),
                deskripsi = deskripsi.trim(),
                harga = harga,
                kategori = kategori.trim(),
                stok = stok,
                imageUrl = finalImageUrl,
                createdAt = if (createdAt > 0L) createdAt else now,
                updatedAt = now
            )

            db.collection(Constants.COLLECTION_PRODUCTS)
                .document(productId)
                .set(updatedProduct.toMap())
                .await()

            Result.success(updatedProduct)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirestoreError(e)))
        }
    }

    suspend fun deleteProduct(product: Product): Result<Unit> {
        val db = firestore ?: run {
            demoProducts.removeAll { it.id == product.id }
            return Result.success(Unit)
        }

        return try {
            db.collection(Constants.COLLECTION_PRODUCTS)
                .document(product.id)
                .delete()
                .await()

            if (product.imageUrl.isNotBlank() && isFirebaseStorageUrl(product.imageUrl)) {
                deleteImageFromStorageSafely(product.imageUrl)
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(mapFirestoreError(e)))
        }
    }

    private suspend fun deleteImageFromStorageSafely(imageUrl: String) {
        try {
            val firebaseStorage = storage ?: return
            val imageRef = firebaseStorage.getReferenceFromUrl(imageUrl)
            imageRef.delete().await()
        } catch (_: Exception) {
            // Abaikan jika file sudah terhapus atau tidak ditemukan di Storage
        }
    }

    private fun isFirebaseStorageUrl(url: String): Boolean {
        return url.startsWith("https://firebasestorage.googleapis.com") ||
            url.startsWith("gs://")
    }

    private suspend fun seedInitialCatalog(
        db: FirebaseFirestore,
        existingProducts: List<Product>
    ): List<Product> {
        val now = System.currentTimeMillis()
        val initialItems = buildDefaultCatalogProducts(now)

        val existingIds = existingProducts.map { it.id }.toSet()
        val resultList = existingProducts.toMutableList()

        for (item in initialItems) {
            if (item.id !in existingIds) {
                try {
                    db.collection(Constants.COLLECTION_PRODUCTS)
                        .document(item.id)
                        .set(item.toMap())
                        .await()
                    resultList.add(item)
                } catch (_: Exception) {
                }
            }
        }

        return resultList
    }

    private fun mapFirestoreError(e: Exception): String {
        return when (e) {
            is FirebaseNetworkException ->
                "Koneksi internet terputus. Periksa jaringan Anda dan coba lagi."
            is FirebaseFirestoreException -> {
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Akses ditolak oleh Cloud Firestore. Pastikan Anda sudah masuk dan aturan keamanan Firestore mengizinkan akses."
                    FirebaseFirestoreException.Code.UNAVAILABLE ->
                        "Layanan Cloud Firestore sedang tidak terjangkau. Periksa koneksi internet Anda."
                    else -> e.localizedMessage ?: "Terjadi kesalahan pada Cloud Firestore."
                }
            }
            else -> e.localizedMessage ?: "Terjadi kesalahan saat memproses data produk."
        }
    }

    private fun mapStorageError(e: Exception): String {
        return when (e) {
            is StorageException -> {
                when (e.errorCode) {
                    StorageException.ERROR_NOT_AUTHENTICATED,
                    StorageException.ERROR_NOT_AUTHORIZED ->
                        "Tidak memiliki izin unggah ke Firebase Storage. Pastikan Anda sudah masuk dan aturan Storage aktif."
                    StorageException.ERROR_OBJECT_NOT_FOUND ->
                        "File gambar tidak ditemukan di penyimpanan."
                    StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                        "Waktu unggah gambar habis karena koneksi lambat. Silakan coba lagi."
                    else -> "Gagal mengunggah gambar ke Firebase Storage (${e.localizedMessage ?: "Error"})."
                }
            }
            else -> e.localizedMessage ?: "Gagal mengunggah gambar produk. Periksa koneksi internet Anda."
        }
    }

    companion object {
        @Volatile
        private var hasSeededInitialCatalog: Boolean = false

        private fun buildDefaultCatalogProducts(baseTime: Long = System.currentTimeMillis()): List<Product> = listOf(
            Product(
                id = "ADAT-001",
                namaProduk = "Set Pakaian Adat Ulee Balang",
                asalDaerah = "Aceh",
                kategori = Constants.CATEGORY_PAKAIAN_PENGANTIN,
                harga = 2500000L,
                deskripsi = "Pakaian tradisional Aceh yang melambangkan keberanian dan keanggunan. Untuk pria disebut Linto Baro, sedangkan untuk wanita disebut Dara Baro. Dihiasi sulaman emas yang mencerminkan budaya Melayu dan Islam.",
                stok = 10,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/4/4e/Linto_Baro_and_Dara_Baro.jpg",
                createdAt = baseTime,
                updatedAt = baseTime
            ),
            Product(
                id = "ADAT-002",
                namaProduk = "Jawi Jangkep dan Kebaya",
                asalDaerah = "Jawa Tengah",
                kategori = Constants.CATEGORY_PAKAIAN_FORMAL,
                harga = 1800000L,
                deskripsi = "Pakaian adat khas Jawa Tengah. Pria mengenakan Jawi Jangkep (beskap, keris, blangkon), sedangkan wanita mengenakan Kebaya yang anggun dengan paduan kain batik klasik.",
                stok = 12,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/2/23/Javanese_traditional_clothes.jpg",
                createdAt = baseTime - 1000L,
                updatedAt = baseTime - 1000L
            ),
            Product(
                id = "ADAT-003",
                namaProduk = "Baju Bodo",
                asalDaerah = "Sulawesi Selatan",
                kategori = Constants.CATEGORY_PAKAIAN_PESTA,
                harga = 1200000L,
                deskripsi = "Pakaian adat suku Bugis berbentuk segi empat dan berlengan pendek. Dikenal sebagai salah satu busana tertua di dunia dengan warna cerah yang melambangkan usia pemakainya.",
                stok = 15,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/b/b3/Baju_Bodo.jpg",
                createdAt = baseTime - 2000L,
                updatedAt = baseTime - 2000L
            ),
            Product(
                id = "ADAT-004",
                namaProduk = "Payas Agung",
                asalDaerah = "Bali",
                kategori = Constants.CATEGORY_PAKAIAN_PENGANTIN,
                harga = 3000000L,
                deskripsi = "Busana adat Bali yang mewah. Identik dengan warna cerah, kain prada emas, serta penggunaan mahkota emas yang menjulang tinggi untuk pria maupun wanita.",
                stok = 8,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/9/90/Balinese_traditional_clothing.jpg",
                createdAt = baseTime - 3000L,
                updatedAt = baseTime - 3000L
            ),
            Product(
                id = "ADAT-005",
                namaProduk = "Pakaian Adat Batak Toba (Ulos)",
                asalDaerah = "Sumatera Utara",
                kategori = Constants.CATEGORY_PAKAIAN_UPACARA,
                harga = 1500000L,
                deskripsi = "Menggunakan kain tenun Ulos sebagai material utama. Ulos memiliki makna sakral yang digunakan dalam berbagai perayaan penting masyarakat Batak.",
                stok = 14,
                imageUrl = "https://upload.wikimedia.org/wikipedia/commons/7/7b/Ulos_Batak.jpg",
                createdAt = baseTime - 4000L,
                updatedAt = baseTime - 4000L
            ),
            Product(
                id = "nw_batik_sogan_solo",
                namaProduk = "Kemeja Batik Tulis Sogan Kraton Solo",
                asalDaerah = "Jawa Tengah",
                deskripsi = "Kemeja batik tulis klasik bermotif Parang Sogan khas Kraton Surakarta. Dibuat menggunakan kain katun primisima halus dengan pewarnaan soga alami yang memberikan kesan berwibawa, nyaman, dan elegan untuk acara resmi maupun kasual.",
                harga = 485000L,
                kategori = Constants.CATEGORY_BATIK,
                stok = 15,
                imageUrl = "drawable://img_batik_sogan",
                createdAt = baseTime - 86400000L * 4,
                updatedAt = baseTime - 86400000L * 4
            ),
            Product(
                id = "nw_batik_megamendung_cirebon",
                namaProduk = "Outer Batik Cap Mega Mendung Cirebon",
                asalDaerah = "Jawa Barat",
                deskripsi = "Outer modern unisex dengan motif legendaris Mega Mendung khas Cirebon dalam perpaduan warna coklat perunggu dan emas. Potongan santai dan rapi, cocok dipadukan dengan busana kerja maupun harian.",
                harga = 365000L,
                kategori = Constants.CATEGORY_BATIK,
                stok = 20,
                imageUrl = "drawable://img_batik_megamendung",
                createdAt = baseTime - 86400000L * 3,
                updatedAt = baseTime - 86400000L * 3
            ),
            Product(
                id = "nw_songket_lepus_palembang",
                namaProduk = "Kain & Selendang Songket Lepus Emas Palembang",
                asalDaerah = "Sumatera Selatan",
                deskripsi = "Set kain dan selendang Songket Lepus tenun tangan asli Palembang dengan benang emas berkualitas tinggi bermotif Pucuk Rebung. Menghadirkan kemewahan warisan Sriwijaya untuk acara adat, pernikahan, dan resepsi formal.",
                harga = 1250000L,
                kategori = Constants.CATEGORY_SONGKET,
                stok = 8,
                imageUrl = "drawable://img_songket_palembang",
                createdAt = baseTime - 86400000L * 2,
                updatedAt = baseTime - 86400000L * 2
            ),
            Product(
                id = "nw_songket_pandai_sikek",
                namaProduk = "Tunik Songket Pandai Sikek Minangkabau",
                asalDaerah = "Sumatera Barat",
                deskripsi = "Tunik baju kurung modern berbahan tenun Songket Pandai Sikek khas Sumatera Barat. Dihiasi sulaman benang emas motif geometris tradisional yang anggun dan nyaman dikenakan sepanjang hari.",
                harga = 790000L,
                kategori = Constants.CATEGORY_SONGKET,
                stok = 12,
                imageUrl = "drawable://img_songket_minang",
                createdAt = baseTime - 86400000L,
                updatedAt = baseTime - 86400000L
            )
        )

        private val demoProducts = buildDefaultCatalogProducts().toMutableList()
    }
}
