package com.example.nusantarawear_new1.ui.product

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.databinding.ActivityProductDetailBinding
import com.example.nusantarawear_new1.utils.Constants
import com.example.nusantarawear_new1.utils.FormatUtils
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.SessionManager
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.ProductViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProductDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailBinding
    private val productViewModel: ProductViewModel by viewModels()

    private var currentProduct: Product? = null
    private val isSeller: Boolean
        get() = SessionManager.isSeller()

    private val editProductLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            currentProduct?.id?.takeIf { it.isNotBlank() }?.let { id ->
                productViewModel.fetchProductById(id)
            }
            setResult(RESULT_OK)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyRoleBasedActionBar()
        loadInitialProduct()
        setupClickListeners()
        setupMicroInteractions()
        observeViewModel()
    }

    private fun applyRoleBasedActionBar() {
        if (isSeller) {
            binding.btnDetailEdit.visibility = View.VISIBLE
            binding.btnDetailDelete.visibility = View.VISIBLE
            binding.btnDetailFavorite.visibility = View.GONE
            binding.btnDetailBuy.visibility = View.GONE
        } else {
            binding.btnDetailEdit.visibility = View.GONE
            binding.btnDetailDelete.visibility = View.GONE
            binding.btnDetailFavorite.visibility = View.VISIBLE
            binding.btnDetailBuy.visibility = View.VISIBLE
        }
    }

    private fun setupMicroInteractions() {
        MicroInteractions.applyButtonPressAnimation(
            binding.btnDetailBack,
            binding.btnDetailEdit,
            binding.btnDetailDelete,
            binding.btnDetailFavorite,
            binding.btnDetailBuy
        )
    }

    private fun loadInitialProduct() {
        val productId = intent.getStringExtra(Constants.EXTRA_PRODUCT_ID).orEmpty()
        val nama = intent.getStringExtra(Constants.EXTRA_PRODUCT_NAME).orEmpty()
        val asalDaerah = intent.getStringExtra(Constants.EXTRA_PRODUCT_ASAL_DAERAH).orEmpty().ifBlank { "Nusantara" }
        val deskripsi = intent.getStringExtra(Constants.EXTRA_PRODUCT_DESC).orEmpty()
        val harga = intent.getLongExtra(Constants.EXTRA_PRODUCT_PRICE, 0L)
        val kategori = intent.getStringExtra(Constants.EXTRA_PRODUCT_CATEGORY).orEmpty()
        val stok = intent.getIntExtra(Constants.EXTRA_PRODUCT_STOCK, 0)
        val imageUrl = intent.getStringExtra(Constants.EXTRA_PRODUCT_IMAGE_URL).orEmpty()
        val sellerId = intent.getStringExtra(Constants.EXTRA_PRODUCT_SELLER_ID).orEmpty()
        val sellerName = intent.getStringExtra(Constants.EXTRA_PRODUCT_SELLER_NAME).orEmpty().ifBlank { "NusantaraWear Official" }
        val sellerWhatsApp = intent.getStringExtra(Constants.EXTRA_PRODUCT_SELLER_WHATSAPP).orEmpty()
        val sellerAddress = intent.getStringExtra(Constants.EXTRA_PRODUCT_SELLER_ADDRESS).orEmpty()
        val createdAt = intent.getLongExtra(Constants.EXTRA_PRODUCT_CREATED_AT, 0L)
        val updatedAt = intent.getLongExtra(Constants.EXTRA_PRODUCT_UPDATED_AT, createdAt)

        if (nama.isNotBlank()) {
            val initialProduct = Product(
                id = productId,
                namaProduk = nama,
                asalDaerah = asalDaerah,
                deskripsi = deskripsi,
                harga = harga,
                kategori = kategori,
                stok = stok,
                imageUrl = imageUrl,
                sellerId = sellerId,
                sellerName = sellerName,
                sellerWhatsApp = sellerWhatsApp,
                sellerAddress = sellerAddress,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
            renderProduct(initialProduct)
        } else if (productId.isNotBlank()) {
            showDetailSkeleton(true)
        }

        if (productId.isNotBlank() && NetworkUtils.isNetworkAvailable(this)) {
            productViewModel.fetchProductById(productId)
        }
    }

    private fun showDetailSkeleton(show: Boolean) {
        if (show) {
            binding.scrollDetailContent.visibility = View.GONE
            binding.layoutSkeletonDetail.shimmerDetailRoot.visibility = View.VISIBLE
            binding.layoutSkeletonDetail.shimmerDetailRoot.startShimmer()
        } else {
            binding.layoutSkeletonDetail.shimmerDetailRoot.stopShimmer()
            binding.layoutSkeletonDetail.shimmerDetailRoot.visibility = View.GONE
            MicroInteractions.fadeInContent(binding.scrollDetailContent)
        }
    }

    private fun renderProduct(product: Product) {
        currentProduct = product
        showDetailSkeleton(false)
        val island = product.resolvedIsland
        val origin = product.resolvedAsalDaerah
        binding.tvDetailName.text = product.namaProduk
        binding.tvDetailCategory.text = island
        binding.tvDetailPrice.text = FormatUtils.formatRupiah(product.harga)
        val stockText = if (product.stok > 0) {
            "Stok: ${product.stok} pcs"
        } else {
            "Stok Habis"
        }
        binding.tvDetailStock.text = "$origin • $stockText"
        binding.tvDetailDescription.text = product.deskripsi

        val timestamp = if (product.updatedAt > 0L) product.updatedAt else product.createdAt
        val storeAddr = product.sellerAddress.ifBlank { origin }
        binding.tvDetailMetadata.text = if (isSeller) {
            val waDisplay = com.example.nusantarawear_new1.utils.WhatsAppHelper.normalize(product.sellerWhatsApp)
                ?.let { "+$it" }
                ?: "Belum diisi"
            "ID: ${product.id}  •  Pulau: $island\nPenjual: ${product.sellerName}  •  WA Toko: $waDisplay\nAlamat Toko: $storeAddr\nDiperbarui: ${FormatUtils.formatDate(timestamp)}"
        } else {
            // Nomor WhatsApp penjual tidak ditampilkan di etalase pembeli; langsung terhubung saat klik "Beli Sekarang"
            "ID: ${product.id}  •  Pulau: $island\nPenjual: ${product.sellerName}\nAlamat Toko: $storeAddr\nDiperbarui: ${FormatUtils.formatDate(timestamp)}"
        }

        if (!isSeller) {
            updateFavoriteButtonUi(product.id)
            binding.btnDetailBuy.isEnabled = product.stok > 0
            binding.btnDetailBuy.text = if (product.stok > 0) getString(R.string.btn_buy_now) else "Stok Habis"
        }

        val placeholderRes = FormatUtils.getCategoryPlaceholderRes(
            product.kategori,
            product.imageUrl,
            product.namaProduk
        )
        if (FormatUtils.isRemoteOrLocalUri(product.imageUrl)) {
            Glide.with(this)
                .load(FormatUtils.buildGlideModel(product.imageUrl))
                .placeholder(placeholderRes)
                .error(placeholderRes)
                .centerCrop()
                .into(binding.ivDetailImage)
        } else {
            binding.ivDetailImage.setImageResource(placeholderRes)
        }
    }

    private fun updateFavoriteButtonUi(productId: String) {
        val isFav = SessionManager.isFavorite(productId)
        binding.btnDetailFavorite.text = if (isFav) {
            getString(R.string.btn_favorited)
        } else {
            getString(R.string.btn_favorite)
        }
    }

    private fun setupClickListeners() {
        binding.btnBackDetail.setOnClickListener {
            finish()
        }
        binding.btnDetailBack.setOnClickListener {
            finish()
        }
        binding.btnDetailEdit.setOnClickListener {
            openEditScreen()
        }
        binding.btnDetailDelete.setOnClickListener {
            confirmDeleteProduct()
        }
        binding.btnDetailFavorite.setOnClickListener {
            val product = currentProduct ?: return@setOnClickListener
            val added = SessionManager.toggleFavorite(product.id)
            updateFavoriteButtonUi(product.id)
            val msg = if (added) {
                "\"${product.namaProduk}\" ditambahkan ke Favorit."
            } else {
                "\"${product.namaProduk}\" dihapus dari Favorit."
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
        binding.btnDetailBuy.setOnClickListener {
            showBuyerOrderDialog()
        }
    }

    private fun showBuyerOrderDialog() {
        val product = currentProduct ?: return
        if (product.stok <= 0) {
            Toast.makeText(this, "Maaf, stok produk sedang habis.", Toast.LENGTH_SHORT).show()
            return
        }
        val savedAddress = SessionManager.getCurrentAddress()
        if (savedAddress.isBlank()) {
            // Minta alamat pengiriman terlebih dahulu jika akun pembeli belum memiliki alamat
            val input = com.google.android.material.textfield.TextInputEditText(this).apply {
                hint = getString(R.string.hint_address)
                setPadding(48, 32, 48, 32)
            }
            MaterialAlertDialogBuilder(this)
                .setTitle("Alamat Pengiriman")
                .setMessage("Masukkan alamat pengiriman Anda agar penjual mengetahui lokasi tujuan pesanan:")
                .setView(input)
                .setPositiveButton("Lanjut ke WhatsApp") { _, _ ->
                    val addr = input.text?.toString()?.trim().orEmpty()
                    if (addr.isEmpty()) {
                        Toast.makeText(this, "Alamat pengiriman wajib diisi.", Toast.LENGTH_SHORT).show()
                    } else {
                        SessionManager.updateAddress(addr)
                        proceedToWhatsAppOrder(product, addr)
                    }
                }
                .setNegativeButton(getString(R.string.action_cancel), null)
                .show()
        } else {
            proceedToWhatsAppOrder(product, savedAddress)
        }
    }

    private fun proceedToWhatsAppOrder(product: Product, buyerAddress: String) {
        val island = product.resolvedIsland
        val formattedPrice = FormatUtils.formatRupiah(product.harga)
        val buyerName = SessionManager.getCurrentUser()?.nama?.ifBlank { "Pembeli" } ?: "Pembeli"
        val storeAddr = product.sellerAddress.ifBlank { product.resolvedAsalDaerah }
        val message = com.example.nusantarawear_new1.utils.WhatsAppHelper.buildProductMessage(
            namaProduk = product.namaProduk,
            pulau = island,
            hargaFormatted = formattedPrice,
            buyerName = buyerName,
            buyerAddress = buyerAddress
        )

        val opened = com.example.nusantarawear_new1.utils.WhatsAppHelper.openChat(
            context = this,
            rawNumber = product.sellerWhatsApp,
            message = message
        )
        if (opened) {
            val timestamp = FormatUtils.formatDate(System.currentTimeMillis())
            val summary = "$timestamp • ${product.namaProduk} ($island • $formattedPrice)\n" +
                "Pembeli: $buyerName\n" +
                "Alamat Pembeli: $buyerAddress\n" +
                "Alamat Toko: $storeAddr"
            SessionManager.recordOrder(summary)
        }
    }

    private fun openEditScreen() {
        if (!isSeller) {
            Toast.makeText(this, getString(R.string.access_denied_seller_only), Toast.LENGTH_LONG).show()
            return
        }
        val product = currentProduct ?: return
        val intent = Intent(this, EditProductActivity::class.java).apply {
            putExtra(Constants.EXTRA_PRODUCT_ID, product.id)
            putExtra(Constants.EXTRA_PRODUCT_NAME, product.namaProduk)
            putExtra(Constants.EXTRA_PRODUCT_DESC, product.deskripsi)
            putExtra(Constants.EXTRA_PRODUCT_PRICE, product.harga)
            putExtra(Constants.EXTRA_PRODUCT_CATEGORY, product.resolvedIsland)
            putExtra(Constants.EXTRA_PRODUCT_STOCK, product.stok)
            putExtra(Constants.EXTRA_PRODUCT_IMAGE_URL, product.imageUrl)
            putExtra(Constants.EXTRA_PRODUCT_SELLER_WHATSAPP, product.sellerWhatsApp)
            putExtra(Constants.EXTRA_PRODUCT_SELLER_ADDRESS, product.sellerAddress)
            putExtra(Constants.EXTRA_PRODUCT_CREATED_AT, product.createdAt)
            putExtra(Constants.EXTRA_PRODUCT_UPDATED_AT, product.updatedAt)
        }
        editProductLauncher.launch(intent)
    }

    private fun confirmDeleteProduct() {
        if (!isSeller) {
            Toast.makeText(this, getString(R.string.access_denied_seller_only), Toast.LENGTH_LONG).show()
            return
        }
        val product = currentProduct ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.delete_confirm_title))
            .setMessage("Apakah Anda yakin ingin menghapus produk \"${product.namaProduk}\" dari katalog?")
            .setPositiveButton(getString(R.string.action_yes)) { _, _ ->
                if (!NetworkUtils.isNetworkAvailable(this)) {
                    Toast.makeText(
                        this,
                        "Tidak ada koneksi internet. Gagal menghapus produk.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    productViewModel.deleteProduct(product)
                }
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun observeViewModel() {
        productViewModel.productDetailState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    if (currentProduct == null) {
                        showDetailSkeleton(true)
                    }
                }
                is UiState.Success -> {
                    binding.progressDetail.visibility = View.GONE
                    renderProduct(state.data)
                }
                is UiState.Error -> {
                    binding.progressDetail.visibility = View.GONE
                    showDetailSkeleton(false)
                    if (currentProduct == null) {
                        Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    }
                }
                is UiState.Idle -> {
                    binding.progressDetail.visibility = View.GONE
                }
            }
        }

        productViewModel.crudActionState.observe(this) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.progressDetail.visibility = View.VISIBLE
                }
                is UiState.Success -> {
                    binding.progressDetail.visibility = View.GONE
                    Toast.makeText(this, state.data, Toast.LENGTH_SHORT).show()
                    productViewModel.resetCrudActionState()
                    setResult(RESULT_OK)
                    finish()
                }
                is UiState.Error -> {
                    binding.progressDetail.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                    productViewModel.resetCrudActionState()
                }
                is UiState.Idle -> {
                    binding.progressDetail.visibility = View.GONE
                }
            }
        }
    }

    override fun onDestroy() {
        if (::binding.isInitialized) {
            binding.layoutSkeletonDetail.shimmerDetailRoot.stopShimmer()
        }
        super.onDestroy()
    }
}
