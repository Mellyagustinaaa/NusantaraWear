package com.example.nusantarawear_new1.ui.product

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import com.bumptech.glide.Glide
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.databinding.ActivityEditProductBinding
import com.example.nusantarawear_new1.ui.auth.LoginActivity
import com.example.nusantarawear_new1.utils.Constants
import com.example.nusantarawear_new1.utils.FormatUtils
import com.example.nusantarawear_new1.utils.ImagePickerHelper
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.NetworkUtils
import com.example.nusantarawear_new1.utils.SessionManager
import com.example.nusantarawear_new1.utils.UiState
import com.example.nusantarawear_new1.viewmodel.AuthViewModel
import com.example.nusantarawear_new1.viewmodel.ProductViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class EditProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProductBinding
    private val productViewModel: ProductViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()

    private var productId: String = ""
    private var currentImageUrl: String = ""
    private var createdAt: Long = 0L
    private var newSelectedImageUri: Uri? = null
    private var pendingCameraUri: Uri? = null
    private lateinit var emulatorDropWatcher: ImagePickerHelper.EmulatorDropWatcher

    private val pickMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        handleImageSelectionResult(uri)
    }

    private val getContentLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        handleImageSelectionResult(uri)
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { isSuccess: Boolean ->
        if (isSuccess && pendingCameraUri != null) {
            newSelectedImageUri = pendingCameraUri
            renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
            Toast.makeText(this, "Foto baru dari kamera berhasil diambil.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Pengambilan foto kamera dibatalkan.", Toast.LENGTH_SHORT).show()
        }
    }

    private val takePicturePreviewLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val savedUri = ImagePickerHelper.saveBitmapToCacheUri(this, bitmap)
            if (savedUri != null) {
                newSelectedImageUri = savedUri
                renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
                Toast.makeText(this, "Foto baru dari kamera berhasil diambil.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "Pengambilan foto kamera dibatalkan.", Toast.LENGTH_SHORT).show()
        }
    }

    private val galleryPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchPhotoPicker()
        } else {
            Toast.makeText(
                this,
                "Izin galeri ditolak. Membuka pemilih foto sistem...",
                Toast.LENGTH_SHORT
            ).show()
            launchPhotoPicker()
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(
                this,
                "Izin kamera diperlukan untuk mengambil foto langsung.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!authViewModel.isUserLoggedIn()) {
            Toast.makeText(this, "Silakan masuk terlebih dahulu.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // RBAC Guard: Hanya Penjual yang diperbolehkan mengubah produk
        if (!com.example.nusantarawear_new1.utils.AccessControl.enforceSellerScreen(this)) {
            return
        }

        binding = ActivityEditProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        emulatorDropWatcher = ImagePickerHelper.EmulatorDropWatcher(this) { droppedUri ->
            newSelectedImageUri = droppedUri
            renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
            Toast.makeText(
                this,
                "Foto baru dari Drag & Drop berhasil dimuat otomatis!",
                Toast.LENGTH_SHORT
            ).show()
        }

        setupCategoryDropdown()
        loadInitialDataFromIntent(savedInstanceState)
        setupInputListeners()
        setupClickListeners()
        setupDragAndDropTargets()
        MicroInteractions.applyButtonPressAnimation(
            binding.btnUpdateProduct,
            binding.btnTakePhotoEdit,
            binding.btnChangeImageEdit,
            binding.btnPasteUrlEdit
        )
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        emulatorDropWatcher.start()
    }

    override fun onPause() {
        super.onPause()
        emulatorDropWatcher.stop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        newSelectedImageUri?.let {
            outState.putString(KEY_NEW_IMAGE_URI, it.toString())
        }
        pendingCameraUri?.let {
            outState.putString(KEY_PENDING_CAMERA_URI, it.toString())
        }
    }

    private fun setupCategoryDropdown() {
        val adapter = ArrayAdapter(
            this,
            R.layout.item_dropdown_category,
            Constants.PRODUCT_CATEGORIES
        )
        binding.actvKategoriEdit.setAdapter(adapter)
    }

    private fun loadInitialDataFromIntent(savedInstanceState: Bundle?) {
        productId = intent.getStringExtra(Constants.EXTRA_PRODUCT_ID).orEmpty()
        val nama = intent.getStringExtra(Constants.EXTRA_PRODUCT_NAME).orEmpty()
        val deskripsi = intent.getStringExtra(Constants.EXTRA_PRODUCT_DESC).orEmpty()
        val harga = intent.getLongExtra(Constants.EXTRA_PRODUCT_PRICE, 0L)
        val kategori = intent.getStringExtra(Constants.EXTRA_PRODUCT_CATEGORY).orEmpty()
        val stok = intent.getIntExtra(Constants.EXTRA_PRODUCT_STOCK, 0)
        currentImageUrl = intent.getStringExtra(Constants.EXTRA_PRODUCT_IMAGE_URL).orEmpty()
        val sellerWhatsApp = intent.getStringExtra(Constants.EXTRA_PRODUCT_SELLER_WHATSAPP).orEmpty()
        val sellerAddress = intent.getStringExtra(Constants.EXTRA_PRODUCT_SELLER_ADDRESS).orEmpty()
        createdAt = intent.getLongExtra(Constants.EXTRA_PRODUCT_CREATED_AT, System.currentTimeMillis())

        if (savedInstanceState == null) {
            if (nama.isNotBlank()) {
                populateForm(
                    Product(
                        id = productId,
                        namaProduk = nama,
                        deskripsi = deskripsi,
                        harga = harga,
                        kategori = kategori,
                        stok = stok,
                        imageUrl = currentImageUrl,
                        sellerWhatsApp = sellerWhatsApp,
                        sellerAddress = sellerAddress,
                        createdAt = createdAt
                    )
                )
            } else if (productId.isNotBlank()) {
                productViewModel.fetchProductById(productId)
            }
        } else {
            savedInstanceState.getString(KEY_NEW_IMAGE_URI)?.let { uriStr ->
                newSelectedImageUri = Uri.parse(uriStr)
            }
            savedInstanceState.getString(KEY_PENDING_CAMERA_URI)?.let { uriStr ->
                pendingCameraUri = Uri.parse(uriStr)
            }
            renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
        }
    }

    private fun populateForm(product: Product) {
        productId = product.id
        currentImageUrl = product.imageUrl
        createdAt = product.createdAt

        binding.etNamaProdukEdit.setText(product.namaProduk)
        binding.actvKategoriEdit.setText(product.resolvedIsland, false)
        binding.etHargaEdit.setText(product.harga.toString())
        binding.etStokEdit.setText(product.stok.toString())
        binding.etWhatsAppEdit.setText(
            product.sellerWhatsApp.ifBlank { SessionManager.getCurrentWhatsApp() }
        )
        binding.etSellerAddressEdit.setText(
            product.sellerAddress.ifBlank { SessionManager.getCurrentAddress() }
        )
        binding.etDeskripsiEdit.setText(product.deskripsi)
        if (product.imageUrl.startsWith("http://") || product.imageUrl.startsWith("https://")) {
            binding.etImageUrlEdit.setText(product.imageUrl)
        }

        renderImagePreview(product.kategori)
    }

    private fun renderImagePreview(kategori: String) {
        val placeholderRes = FormatUtils.getCategoryPlaceholderRes(
            kategori,
            currentImageUrl,
            binding.etNamaProdukEdit.text?.toString().orEmpty()
        )
        when {
            newSelectedImageUri != null -> {
                val uriStr = newSelectedImageUri.toString()
                if (uriStr.startsWith("drawable://")) {
                    val resId = FormatUtils.getCategoryPlaceholderRes(kategori, uriStr, uriStr)
                    binding.ivProductPreviewEdit.setImageResource(resId)
                } else {
                    Glide.with(this)
                        .load(FormatUtils.buildGlideModel(uriStr))
                        .placeholder(placeholderRes)
                        .centerCrop()
                        .into(binding.ivProductPreviewEdit)
                }
            }
            FormatUtils.isRemoteOrLocalUri(currentImageUrl) -> {
                Glide.with(this)
                    .load(FormatUtils.buildGlideModel(currentImageUrl))
                    .placeholder(placeholderRes)
                    .error(placeholderRes)
                    .centerCrop()
                    .into(binding.ivProductPreviewEdit)
            }
            else -> {
                binding.ivProductPreviewEdit.setImageResource(placeholderRes)
            }
        }
    }

    private fun setupInputListeners() {
        binding.etNamaProdukEdit.doAfterTextChanged { binding.tilNamaProdukEdit.error = null }
        binding.actvKategoriEdit.doAfterTextChanged {
            binding.tilKategoriEdit.error = null
            if (newSelectedImageUri == null && currentImageUrl.isBlank()) {
                renderImagePreview(it?.toString().orEmpty())
            }
        }
        binding.etHargaEdit.doAfterTextChanged { binding.tilHargaEdit.error = null }
        binding.etStokEdit.doAfterTextChanged { binding.tilStokEdit.error = null }
        binding.etWhatsAppEdit.doAfterTextChanged { binding.tilWhatsAppEdit.error = null }
        binding.etSellerAddressEdit.doAfterTextChanged { binding.tilSellerAddressEdit.error = null }
        binding.etDeskripsiEdit.doAfterTextChanged { binding.tilDeskripsiEdit.error = null }
        binding.etImageUrlEdit.doAfterTextChanged { editable ->
            val url = editable?.toString()?.trim().orEmpty()
            if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("drawable://")) {
                newSelectedImageUri = Uri.parse(url)
                renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnBackEdit.setOnClickListener {
            finish()
        }

        binding.cardImagePickerEdit.setOnClickListener {
            showImageSourceDialog()
        }

        binding.btnTakePhotoEdit.setOnClickListener {
            checkPermissionAndLaunchCamera()
        }

        binding.btnChangeImageEdit.setOnClickListener {
            checkPermissionAndPickImage()
        }

        binding.btnPasteUrlEdit.setOnClickListener {
            pasteUrlFromClipboard()
        }

        binding.btnUpdateProduct.setOnClickListener {
            validateAndUpdateProduct()
        }
    }

    private fun pasteUrlFromClipboard() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        val clipText = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
            ?.trim()
            .orEmpty()

        if (clipText.isNotEmpty()) {
            binding.etImageUrlEdit.setText(clipText)
            binding.etImageUrlEdit.setSelection(clipText.length)
            if (clipText.startsWith("http://") || clipText.startsWith("https://")) {
                newSelectedImageUri = Uri.parse(clipText)
                renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
                Toast.makeText(this, "Link gambar berhasil ditempel & dimuat!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Teks ditempel. Pastikan link diawali https://", Toast.LENGTH_SHORT).show()
            }
        } else {
            binding.etImageUrlEdit.requestFocus()
            val pasted = binding.etImageUrlEdit.onTextContextMenuItem(android.R.id.paste)
            val afterText = binding.etImageUrlEdit.text?.toString()?.trim().orEmpty()
            if (pasted && afterText.isNotEmpty()) {
                Toast.makeText(this, "Link gambar berhasil ditempel!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    this,
                    "Clipboard Emulator masih kosong. Klik kolom Link URL lalu ketik atau tekan Ctrl+V.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setupDragAndDropTargets() {
        val onDropped: (Uri) -> Unit = { uri ->
            newSelectedImageUri = uri
            renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
            Toast.makeText(this, "Foto baru berhasil dimuat melalui Drag & Drop!", Toast.LENGTH_SHORT).show()
        }
        ImagePickerHelper.setupDragAndDrop(this, binding.cardImagePickerEdit, onDropped)
        ImagePickerHelper.setupDragAndDrop(this, binding.root, onDropped)
    }

    private fun showImageSourceDialog() {
        val options = arrayOf(
            "Ambil Foto dari Kamera",
            "Pilih dari Galeri / Folder Download",
            "Masukkan Link URL Gambar (Internet)",
            "Pilih dari Koleksi Foto Pakaian Adat"
        )
        MaterialAlertDialogBuilder(this)
            .setTitle("Ganti Foto Produk")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> checkPermissionAndLaunchCamera()
                    1 -> checkPermissionAndPickImage()
                    2 -> showImageUrlInputDialog()
                    3 -> showPresetImagesDialog()
                }
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun showImageUrlInputDialog() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        val clipText = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
            ?.trim()
            .orEmpty()

        val input = com.google.android.material.textfield.TextInputEditText(this).apply {
            hint = "https://contoh.com/foto-baju.jpg"
            setSingleLine()
            setPadding(48, 36, 48, 36)
            if (clipText.startsWith("http://") || clipText.startsWith("https://")) {
                setText(clipText)
                setSelection(clipText.length)
            } else if (!binding.etImageUrlEdit.text.isNullOrBlank()) {
                setText(binding.etImageUrlEdit.text.toString())
            }
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Masukkan Link URL Gambar")
            .setMessage("Ketik atau klik 'Tempel Clipboard' untuk memasukkan link URL gambar:")
            .setView(input)
            .setPositiveButton("Gunakan Gambar") { _, _ ->
                val url = input.text?.toString()?.trim().orEmpty()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    binding.etImageUrlEdit.setText(url)
                    newSelectedImageUri = Uri.parse(url)
                    renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
                    Toast.makeText(this, "Gambar dari URL berhasil dimuat!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Masukkan link URL yang diawali http:// atau https://", Toast.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton("Tempel Clipboard") { _, _ ->
                pasteUrlFromClipboard()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun showPresetImagesDialog() {
        val names = arrayOf(
            "Pakaian Adat Ulee Balang (Aceh)",
            "Jawi Jangkep & Kebaya (Jawa Tengah)",
            "Baju Bodo (Sulawesi Selatan)",
            "Payas Agung (Bali)",
            "Pakaian Adat Batak Toba / Ulos (Sumatera Utara)",
            "Batik Tulis Sogan Solo",
            "Batik Mega Mendung Cirebon",
            "Songket Lepus Emas Palembang",
            "Songket Pandai Sikek Minangkabau"
        )
        val uris = arrayOf(
            "drawable://img_adat_aceh",
            "drawable://img_adat_jawa",
            "drawable://img_adat_bugis",
            "drawable://img_adat_bali",
            "drawable://img_adat_batak",
            "drawable://img_batik_sogan",
            "drawable://img_batik_megamendung",
            "drawable://img_songket_palembang",
            "drawable://img_songket_minang"
        )
        MaterialAlertDialogBuilder(this)
            .setTitle("Pilih Koleksi Foto Nusantara")
            .setItems(names) { _, idx ->
                newSelectedImageUri = Uri.parse(uris[idx])
                renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
                Toast.makeText(this, "Foto ${names[idx]} dipilih.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(getString(R.string.action_cancel), null)
            .show()
    }

    private fun checkPermissionAndLaunchCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        try {
            val uri = ImagePickerHelper.createCameraImageUri(this)
            if (uri != null) {
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            } else {
                takePicturePreviewLauncher.launch(null)
            }
        } catch (_: Exception) {
            try {
                takePicturePreviewLauncher.launch(null)
            } catch (_: Exception) {
                Toast.makeText(this, "Kamera tidak tersedia pada perangkat ini.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkPermissionAndPickImage() {
        if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(this)) {
            launchPhotoPicker()
            return
        }

        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            launchPhotoPicker()
        } else {
            galleryPermissionLauncher.launch(permission)
        }
    }

    private fun launchPhotoPicker() {
        try {
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            openSystemFilePicker()
        }
    }

    private fun openSystemFilePicker() {
        try {
            getContentLauncher.launch("image/*")
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka pengelola file perangkat.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadLatestDownloadedImage() {
        val latestUri = ImagePickerHelper.findLatestDownloadedImageUri(this)
        if (latestUri != null) {
            newSelectedImageUri = latestUri
            renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
            Toast.makeText(this, "Gambar terbaru dari Download berhasil dimuat!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Membuka folder Download untuk memilih file hasil Drag & Drop...",
                Toast.LENGTH_SHORT
            ).show()
            openSystemFilePicker()
        }
    }

    private fun handleImageSelectionResult(uri: Uri?) {
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            newSelectedImageUri = uri
            renderImagePreview(binding.actvKategoriEdit.text?.toString().orEmpty())
        } else {
            Toast.makeText(this, "Pemilihan gambar baru dibatalkan.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun validateAndUpdateProduct(skipNewImage: Boolean = false) {
        if (productId.isBlank()) {
            Toast.makeText(this, "ID produk tidak valid.", Toast.LENGTH_SHORT).show()
            return
        }

        val namaProduk = binding.etNamaProdukEdit.text?.toString()?.trim().orEmpty()
        val kategori = binding.actvKategoriEdit.text?.toString()?.trim().orEmpty()
        val hargaStr = binding.etHargaEdit.text?.toString()?.trim().orEmpty()
        val stokStr = binding.etStokEdit.text?.toString()?.trim().orEmpty()
        val whatsapp = binding.etWhatsAppEdit.text?.toString()?.trim().orEmpty()
        val sellerAddress = binding.etSellerAddressEdit.text?.toString()?.trim().orEmpty()
        val deskripsi = binding.etDeskripsiEdit.text?.toString()?.trim().orEmpty()

        binding.tilNamaProdukEdit.error = null
        binding.tilKategoriEdit.error = null
        binding.tilHargaEdit.error = null
        binding.tilStokEdit.error = null
        binding.tilWhatsAppEdit.error = null
        binding.tilSellerAddressEdit.error = null
        binding.tilDeskripsiEdit.error = null

        var isValid = true

        if (namaProduk.isEmpty()) {
            binding.tilNamaProdukEdit.error = "Nama produk tidak boleh kosong"
            isValid = false
        }

        if (kategori.isEmpty() || !Constants.isValidIsland(kategori)) {
            binding.tilKategoriEdit.error = "Asal pulau wajib dipilih dari 5 pulau utama"
            isValid = false
        }

        val harga = hargaStr.toLongOrNull()
        if (hargaStr.isEmpty()) {
            binding.tilHargaEdit.error = "Harga produk wajib diisi"
            isValid = false
        } else if (harga == null || harga <= 0L) {
            binding.tilHargaEdit.error = "Harga harus berupa angka dan lebih dari 0"
            isValid = false
        }

        val stok = stokStr.toIntOrNull()
        if (stokStr.isEmpty()) {
            binding.tilStokEdit.error = "Jumlah stok wajib diisi"
            isValid = false
        } else if (stok == null || stok < 0) {
            binding.tilStokEdit.error = "Stok tidak boleh bernilai negatif"
            isValid = false
        }

        if (whatsapp.isEmpty()) {
            binding.tilWhatsAppEdit.error = "Nomor WhatsApp penjual wajib diisi"
            isValid = false
        } else if (!com.example.nusantarawear_new1.utils.WhatsAppHelper.isValid(whatsapp)) {
            binding.tilWhatsAppEdit.error = "Format nomor WhatsApp tidak valid (contoh: 081234567890)"
            isValid = false
        }

        if (sellerAddress.isEmpty()) {
            binding.tilSellerAddressEdit.error = "Alamat toko / penjual wajib diisi"
            isValid = false
        }

        if (deskripsi.isEmpty()) {
            binding.tilDeskripsiEdit.error = "Deskripsi produk tidak boleh kosong"
            isValid = false
        }

        if (!isValid) return

        if (!NetworkUtils.isNetworkAvailable(this)) {
            Toast.makeText(
                this,
                "Tidak ada koneksi internet. Periksa jaringan Anda sebelum menyimpan perubahan.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val imageUriToUpload = if (skipNewImage) null else newSelectedImageUri
        productViewModel.updateProduct(
            productId = productId,
            namaProduk = namaProduk,
            deskripsi = deskripsi,
            harga = harga ?: 0L,
            kategori = kategori,
            stok = stok ?: 0,
            currentImageUrl = currentImageUrl,
            newImageUri = imageUriToUpload,
            createdAt = createdAt,
            sellerWhatsApp = whatsapp,
            sellerAddress = sellerAddress
        )
    }

    private fun observeViewModel() {
        productViewModel.productDetailState.observe(this) { state ->
            if (state is UiState.Success) {
                populateForm(state.data)
            }
        }

        productViewModel.crudActionState.observe(this) { state ->
            when (state) {
                is UiState.Idle -> setLoading(false)
                is UiState.Loading -> setLoading(true)
                is UiState.Success -> {
                    setLoading(false)
                    Toast.makeText(this, state.data, Toast.LENGTH_SHORT).show()
                    productViewModel.resetCrudActionState()
                    setResult(RESULT_OK)
                    finish()
                }
                is UiState.Error -> {
                    setLoading(false)
                    productViewModel.resetCrudActionState()
                    if (newSelectedImageUri != null && state.message.contains("Storage", ignoreCase = true)) {
                        MaterialAlertDialogBuilder(this)
                            .setTitle("Kendala Unggah Gambar Baru")
                            .setMessage("${state.message}\n\nApakah Anda ingin menyimpan perubahan informasi produk dengan mempertahankan foto sebelumnya?")
                            .setPositiveButton("Simpan Tanpa Ganti Foto") { _, _ ->
                                validateAndUpdateProduct(skipNewImage = true)
                            }
                            .setNeutralButton("Coba Lagi") { _, _ ->
                                validateAndUpdateProduct(skipNewImage = false)
                            }
                            .setNegativeButton("Batal", null)
                            .show()
                    } else {
                        MaterialAlertDialogBuilder(this)
                            .setTitle("Gagal Memperbarui Produk")
                            .setMessage(state.message)
                            .setPositiveButton("Mengerti", null)
                            .show()
                    }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressEditProduct.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.tvUploadStatusEdit.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.tvUploadStatusEdit.text = if (newSelectedImageUri != null) {
            "Mengunggah foto baru & menyimpan perubahan..."
        } else {
            "Menyimpan perubahan ke Cloud Firestore..."
        }
        binding.btnUpdateProduct.isEnabled = !isLoading
        binding.btnUpdateProduct.text = if (isLoading) "" else getString(R.string.btn_update_product)
        binding.btnTakePhotoEdit.isEnabled = !isLoading
        binding.btnChangeImageEdit.isEnabled = !isLoading
        binding.cardImagePickerEdit.isEnabled = !isLoading
    }

    companion object {
        private const val KEY_NEW_IMAGE_URI = "key_new_selected_image_uri"
        private const val KEY_PENDING_CAMERA_URI = "key_pending_camera_uri"
    }
}
