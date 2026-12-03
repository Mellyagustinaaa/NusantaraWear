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
import com.example.nusantarawear_new1.databinding.ActivityAddProductBinding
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

class AddProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddProductBinding
    private val productViewModel: ProductViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()

    private var selectedImageUri: Uri? = null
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
            selectedImageUri = pendingCameraUri
            showImagePreview(selectedImageUri)
            Toast.makeText(this, "Foto dari kamera berhasil diambil.", Toast.LENGTH_SHORT).show()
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
                selectedImageUri = savedUri
                showImagePreview(savedUri)
                Toast.makeText(this, "Foto dari kamera berhasil diambil.", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, "Silakan masuk terlebih dahulu untuk mengelola produk.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // RBAC Guard: Hanya Penjual yang diperbolehkan menambah produk
        if (!com.example.nusantarawear_new1.utils.AccessControl.enforceSellerScreen(this)) {
            return
        }

        binding = ActivityAddProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        savedInstanceState?.getString(KEY_IMAGE_URI)?.let { uriStr ->
            selectedImageUri = Uri.parse(uriStr)
            showImagePreview(selectedImageUri)
        }
        savedInstanceState?.getString(KEY_PENDING_CAMERA_URI)?.let { uriStr ->
            pendingCameraUri = Uri.parse(uriStr)
        }

        emulatorDropWatcher = ImagePickerHelper.EmulatorDropWatcher(this) { droppedUri ->
            selectedImageUri = droppedUri
            showImagePreview(droppedUri)
            Toast.makeText(
                this,
                "Gambar baru dari Drag & Drop berhasil dimuat otomatis!",
                Toast.LENGTH_SHORT
            ).show()
        }

        setupCategoryDropdown()
        if (savedInstanceState == null) {
            val savedWa = SessionManager.getCurrentWhatsApp()
            if (savedWa.isNotBlank()) {
                binding.etWhatsAppAdd.setText(savedWa)
            }
            val savedAddress = SessionManager.getCurrentAddress()
            if (savedAddress.isNotBlank()) {
                binding.etSellerAddressAdd.setText(savedAddress)
            }
        }
        setupInputListeners()
        setupClickListeners()
        setupDragAndDropTargets()
        MicroInteractions.applyButtonPressAnimation(
            binding.btnSaveProduct,
            binding.btnTakePhoto,
            binding.btnPickImage,
            binding.btnPasteUrl
        )
        observeCrudState()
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
        selectedImageUri?.let {
            outState.putString(KEY_IMAGE_URI, it.toString())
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
        binding.actvKategori.setAdapter(adapter)
    }

    private fun setupInputListeners() {
        binding.etNamaProduk.doAfterTextChanged { binding.tilNamaProduk.error = null }
        binding.actvKategori.doAfterTextChanged { binding.tilKategori.error = null }
        binding.etHarga.doAfterTextChanged { binding.tilHarga.error = null }
        binding.etStok.doAfterTextChanged { binding.tilStok.error = null }
        binding.etWhatsAppAdd.doAfterTextChanged { binding.tilWhatsAppAdd.error = null }
        binding.etSellerAddressAdd.doAfterTextChanged { binding.tilSellerAddressAdd.error = null }
        binding.etDeskripsi.doAfterTextChanged { binding.tilDeskripsi.error = null }
        binding.etImageUrl.doAfterTextChanged { editable ->
            val url = editable?.toString()?.trim().orEmpty()
            if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("drawable://")) {
                selectedImageUri = Uri.parse(url)
                showImagePreview(selectedImageUri)
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnBackAdd.setOnClickListener {
            finish()
        }

        binding.cardImagePicker.setOnClickListener {
            showImageSourceDialog()
        }

        binding.btnTakePhoto.setOnClickListener {
            checkPermissionAndLaunchCamera()
        }

        binding.btnPickImage.setOnClickListener {
            checkPermissionAndPickImage()
        }

        binding.btnPasteUrl.setOnClickListener {
            pasteUrlFromClipboard()
        }

        binding.btnSaveProduct.setOnClickListener {
            validateAndSaveProduct()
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
            binding.etImageUrl.setText(clipText)
            binding.etImageUrl.setSelection(clipText.length)
            if (clipText.startsWith("http://") || clipText.startsWith("https://")) {
                selectedImageUri = Uri.parse(clipText)
                showImagePreview(selectedImageUri)
                Toast.makeText(this, "Link gambar berhasil ditempel & dimuat!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Teks ditempel. Pastikan link diawali https://", Toast.LENGTH_SHORT).show()
            }
        } else {
            binding.etImageUrl.requestFocus()
            val pasted = binding.etImageUrl.onTextContextMenuItem(android.R.id.paste)
            val afterText = binding.etImageUrl.text?.toString()?.trim().orEmpty()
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
            selectedImageUri = uri
            showImagePreview(uri)
            Toast.makeText(this, "Gambar berhasil dimuat melalui Drag & Drop!", Toast.LENGTH_SHORT).show()
        }
        ImagePickerHelper.setupDragAndDrop(this, binding.cardImagePicker, onDropped)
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
            .setTitle("Pilih Sumber Foto Produk")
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
            } else if (!binding.etImageUrl.text.isNullOrBlank()) {
                setText(binding.etImageUrl.text.toString())
            }
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Masukkan Link URL Gambar")
            .setMessage("Ketik atau klik 'Tempel Clipboard' untuk memasukkan link URL gambar:")
            .setView(input)
            .setPositiveButton("Gunakan Gambar") { _, _ ->
                val url = input.text?.toString()?.trim().orEmpty()
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    binding.etImageUrl.setText(url)
                    selectedImageUri = Uri.parse(url)
                    showImagePreview(selectedImageUri)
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
                selectedImageUri = Uri.parse(uris[idx])
                showImagePreview(selectedImageUri)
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
            selectedImageUri = latestUri
            showImagePreview(latestUri)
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
            selectedImageUri = uri
            showImagePreview(uri)
        } else {
            Toast.makeText(this, "Pemilihan gambar dibatalkan.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showImagePreview(uri: Uri?) {
        if (uri != null) {
            binding.layoutImagePlaceholder.visibility = View.GONE
            binding.ivProductPreview.visibility = View.VISIBLE
            val uriStr = uri.toString()
            if (uriStr.startsWith("drawable://")) {
                val resId = FormatUtils.getCategoryPlaceholderRes("", uriStr, uriStr)
                binding.ivProductPreview.setImageResource(resId)
            } else {
                Glide.with(this)
                    .load(FormatUtils.buildGlideModel(uriStr))
                    .centerCrop()
                    .into(binding.ivProductPreview)
            }
        } else {
            binding.layoutImagePlaceholder.visibility = View.VISIBLE
            binding.ivProductPreview.visibility = View.GONE
        }
    }

    private fun validateAndSaveProduct(skipImageUpload: Boolean = false) {
        val namaProduk = binding.etNamaProduk.text?.toString()?.trim().orEmpty()
        val kategori = binding.actvKategori.text?.toString()?.trim().orEmpty()
        val hargaStr = binding.etHarga.text?.toString()?.trim().orEmpty()
        val stokStr = binding.etStok.text?.toString()?.trim().orEmpty()
        val whatsapp = binding.etWhatsAppAdd.text?.toString()?.trim().orEmpty()
        val sellerAddress = binding.etSellerAddressAdd.text?.toString()?.trim().orEmpty()
        val deskripsi = binding.etDeskripsi.text?.toString()?.trim().orEmpty()

        binding.tilNamaProduk.error = null
        binding.tilKategori.error = null
        binding.tilHarga.error = null
        binding.tilStok.error = null
        binding.tilWhatsAppAdd.error = null
        binding.tilSellerAddressAdd.error = null
        binding.tilDeskripsi.error = null

        var isValid = true

        if (namaProduk.isEmpty()) {
            binding.tilNamaProduk.error = "Nama produk tidak boleh kosong"
            isValid = false
        }

        if (kategori.isEmpty() || !Constants.isValidIsland(kategori)) {
            binding.tilKategori.error = "Asal pulau wajib dipilih dari 5 pulau utama"
            isValid = false
        }

        val harga = hargaStr.toLongOrNull()
        if (hargaStr.isEmpty()) {
            binding.tilHarga.error = "Harga produk wajib diisi"
            isValid = false
        } else if (harga == null || harga <= 0L) {
            binding.tilHarga.error = "Harga harus berupa angka dan lebih dari 0"
            isValid = false
        }

        val stok = stokStr.toIntOrNull()
        if (stokStr.isEmpty()) {
            binding.tilStok.error = "Jumlah stok wajib diisi"
            isValid = false
        } else if (stok == null || stok < 0) {
            binding.tilStok.error = "Stok tidak boleh bernilai negatif"
            isValid = false
        }

        if (whatsapp.isEmpty()) {
            binding.tilWhatsAppAdd.error = "Nomor WhatsApp penjual wajib diisi"
            isValid = false
        } else if (!com.example.nusantarawear_new1.utils.WhatsAppHelper.isValid(whatsapp)) {
            binding.tilWhatsAppAdd.error = "Format nomor WhatsApp tidak valid (contoh: 081234567890)"
            isValid = false
        }

        if (sellerAddress.isEmpty()) {
            binding.tilSellerAddressAdd.error = "Alamat toko / penjual wajib diisi"
            isValid = false
        }

        if (deskripsi.isEmpty()) {
            binding.tilDeskripsi.error = "Deskripsi produk tidak boleh kosong"
            isValid = false
        }

        if (!isValid) return

        if (!NetworkUtils.isNetworkAvailable(this)) {
            Toast.makeText(
                this,
                "Tidak ada koneksi internet. Periksa jaringan Anda sebelum menyimpan produk.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val imageToUpload = if (skipImageUpload) null else selectedImageUri
        productViewModel.addProduct(
            namaProduk = namaProduk,
            deskripsi = deskripsi,
            harga = harga ?: 0L,
            kategori = kategori,
            stok = stok ?: 0,
            imageUri = imageToUpload,
            sellerWhatsApp = whatsapp,
            sellerAddress = sellerAddress
        )
    }

    private fun observeCrudState() {
        productViewModel.crudActionState.observe(this) { state ->
            when (state) {
                is UiState.Idle -> {
                    setLoading(false)
                }
                is UiState.Loading -> {
                    setLoading(true)
                }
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
                    if (selectedImageUri != null && state.message.contains("Storage", ignoreCase = true)) {
                        showStorageFallbackDialog(state.message)
                    } else {
                        MaterialAlertDialogBuilder(this)
                            .setTitle("Gagal Menyimpan Produk")
                            .setMessage(state.message)
                            .setPositiveButton("Mengerti", null)
                            .show()
                    }
                }
            }
        }
    }

    private fun showStorageFallbackDialog(errorMessage: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Kendala Unggah Gambar")
            .setMessage("$errorMessage\n\nApakah Anda ingin mencoba lagi atau menyimpan produk menggunakan ilustrasi kategori default?")
            .setPositiveButton("Simpan Tanpa Foto") { _, _ ->
                validateAndSaveProduct(skipImageUpload = true)
            }
            .setNeutralButton("Coba Lagi") { _, _ ->
                validateAndSaveProduct(skipImageUpload = false)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressAddProduct.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.tvUploadStatusAdd.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.tvUploadStatusAdd.text = if (selectedImageUri != null) {
            "Mengunggah gambar ke Firebase Storage & menyimpan produk..."
        } else {
            "Menyimpan produk ke Cloud Firestore..."
        }
        binding.btnSaveProduct.isEnabled = !isLoading
        binding.btnSaveProduct.text = if (isLoading) "" else getString(R.string.btn_save_product)
        binding.btnTakePhoto.isEnabled = !isLoading
        binding.btnPickImage.isEnabled = !isLoading
        binding.cardImagePicker.isEnabled = !isLoading
    }

    companion object {
        private const val KEY_IMAGE_URI = "key_selected_image_uri"
        private const val KEY_PENDING_CAMERA_URI = "key_pending_camera_uri"
    }
}
