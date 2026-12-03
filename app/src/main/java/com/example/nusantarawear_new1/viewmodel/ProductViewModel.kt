package com.example.nusantarawear_new1.viewmodel

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.data.repository.ProductRepository
import com.example.nusantarawear_new1.utils.Constants
import com.example.nusantarawear_new1.utils.UiState
import kotlinx.coroutines.launch
import java.util.Locale

class ProductViewModel(
    private val repository: ProductRepository = ProductRepository()
) : ViewModel() {

    private var allProductsCache: List<Product> = emptyList()

    private val _productsState = MutableLiveData<UiState<List<Product>>>(UiState.Idle)
    val productsState: LiveData<UiState<List<Product>>> = _productsState

    private val _filteredProducts = MutableLiveData<List<Product>>(emptyList())
    val filteredProducts: LiveData<List<Product>> = _filteredProducts

    private val _latestProducts = MutableLiveData<List<Product>>(emptyList())
    val latestProducts: LiveData<List<Product>> = _latestProducts

    private val _productDetailState = MutableLiveData<UiState<Product>>(UiState.Idle)
    val productDetailState: LiveData<UiState<Product>> = _productDetailState

    private val _crudActionState = MutableLiveData<UiState<String>>(UiState.Idle)
    val crudActionState: LiveData<UiState<String>> = _crudActionState

    private val _searchQuery = MutableLiveData("")
    val searchQuery: LiveData<String> = _searchQuery

    private val _selectedCategory = MutableLiveData(Constants.CATEGORY_ALL)
    val selectedCategory: LiveData<String> = _selectedCategory

    fun fetchProducts() {
        _productsState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getAllProducts()
            result.fold(
                onSuccess = { products ->
                    allProductsCache = products
                    _latestProducts.value = products
                        .sortedByDescending { it.createdAt }
                        .take(6)
                    _productsState.value = UiState.Success(products)
                    applySearchAndFilter()
                },
                onFailure = { error ->
                    _productsState.value = UiState.Error(
                        error.message ?: "Gagal memuat daftar produk dari Cloud Firestore."
                    )
                }
            )
        }
    }

    fun fetchProductById(productId: String) {
        if (productId.isBlank()) {
            _productDetailState.value = UiState.Error("ID produk tidak valid.")
            return
        }
        _productDetailState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getProductById(productId)
            result.fold(
                onSuccess = { product ->
                    _productDetailState.value = UiState.Success(product)
                },
                onFailure = { error ->
                    _productDetailState.value = UiState.Error(
                        error.message ?: "Gagal memuat detail produk."
                    )
                }
            )
        }
    }

    fun setSearchQuery(query: String) {
        if (_searchQuery.value == query) return
        _searchQuery.value = query
        applySearchAndFilter()
    }

    fun setCategoryFilter(category: String) {
        val target = category.ifBlank { Constants.CATEGORY_ALL }
        if (_selectedCategory.value == target) {
            applySearchAndFilter()
            return
        }
        _selectedCategory.value = target
        applySearchAndFilter()
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = Constants.CATEGORY_ALL
        applySearchAndFilter()
    }

    fun isFilterActive(): Boolean {
        val query = _searchQuery.value.orEmpty().trim()
        val category = _selectedCategory.value.orEmpty()
        return query.isNotEmpty() || (category.isNotEmpty() && !category.equals(Constants.CATEGORY_ALL, ignoreCase = true))
    }

    private fun applySearchAndFilter() {
        val query = _searchQuery.value.orEmpty().trim().lowercase(Locale.ROOT)
        val category = _selectedCategory.value.orEmpty().trim()

        val filtered = allProductsCache.filter { product ->
            val matchesQuery = query.isEmpty() ||
                product.namaProduk.lowercase(Locale.ROOT).contains(query) ||
                product.resolvedAsalDaerah.lowercase(Locale.ROOT).contains(query) ||
                product.resolvedIsland.lowercase(Locale.ROOT).contains(query)
            val matchesCategory = category.isEmpty() ||
                category.equals(Constants.CATEGORY_ALL, ignoreCase = true) ||
                product.resolvedIsland.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }

        _filteredProducts.value = filtered
    }

    fun addProduct(
        namaProduk: String,
        deskripsi: String,
        harga: Long,
        kategori: String,
        stok: Int,
        imageUri: Uri?,
        sellerWhatsApp: String = "",
        sellerAddress: String = ""
    ) {
        _crudActionState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.createProduct(
                namaProduk = namaProduk,
                deskripsi = deskripsi,
                harga = harga,
                kategori = kategori,
                stok = stok,
                imageUri = imageUri,
                sellerWhatsApp = sellerWhatsApp,
                sellerAddress = sellerAddress
            )
            result.fold(
                onSuccess = {
                    _crudActionState.value = UiState.Success("Produk berhasil ditambahkan ke katalog.")
                },
                onFailure = { error ->
                    _crudActionState.value = UiState.Error(
                        error.message ?: "Gagal menyimpan produk baru."
                    )
                }
            )
        }
    }

    fun updateProduct(
        productId: String,
        namaProduk: String,
        deskripsi: String,
        harga: Long,
        kategori: String,
        stok: Int,
        currentImageUrl: String,
        newImageUri: Uri?,
        createdAt: Long,
        sellerWhatsApp: String = "",
        sellerAddress: String = ""
    ) {
        _crudActionState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.updateProduct(
                productId = productId,
                namaProduk = namaProduk,
                deskripsi = deskripsi,
                harga = harga,
                kategori = kategori,
                stok = stok,
                currentImageUrl = currentImageUrl,
                newImageUri = newImageUri,
                createdAt = createdAt,
                sellerWhatsApp = sellerWhatsApp,
                sellerAddress = sellerAddress
            )
            result.fold(
                onSuccess = {
                    _crudActionState.value = UiState.Success("Perubahan produk berhasil disimpan.")
                },
                onFailure = { error ->
                    _crudActionState.value = UiState.Error(
                        error.message ?: "Gagal memperbarui data produk."
                    )
                }
            )
        }
    }

    fun deleteProduct(product: Product) {
        _crudActionState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.deleteProduct(product)
            result.fold(
                onSuccess = {
                    allProductsCache = allProductsCache.filterNot { it.id == product.id }
                    _latestProducts.value = allProductsCache
                        .sortedByDescending { it.createdAt }
                        .take(6)
                    _productsState.value = UiState.Success(allProductsCache)
                    applySearchAndFilter()
                    _crudActionState.value = UiState.Success("Produk \"${product.namaProduk}\" berhasil dihapus.")
                },
                onFailure = { error ->
                    _crudActionState.value = UiState.Error(
                        error.message ?: "Gagal menghapus produk."
                    )
                }
            )
        }
    }

    fun resetCrudActionState() {
        _crudActionState.value = UiState.Idle
    }
}

