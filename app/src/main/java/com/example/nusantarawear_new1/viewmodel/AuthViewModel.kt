package com.example.nusantarawear_new1.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nusantarawear_new1.data.model.User
import com.example.nusantarawear_new1.data.model.UserRole
import com.example.nusantarawear_new1.data.repository.AuthRepository
import com.example.nusantarawear_new1.utils.UiState
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _authState = MutableLiveData<UiState<User>>(UiState.Idle)
    val authState: LiveData<UiState<User>> = _authState

    private val _userProfileState = MutableLiveData<UiState<User>>(UiState.Idle)
    val userProfileState: LiveData<UiState<User>> = _userProfileState

    fun isUserLoggedIn(): Boolean {
        return repository.isUserLoggedIn()
    }

    fun getCurrentRole(): UserRole {
        return repository.getCurrentRole()
    }

    fun isSeller(): Boolean {
        return repository.isSeller()
    }

    fun register(
        nama: String,
        email: String,
        password: String,
        role: UserRole = UserRole.BUYER,
        whatsapp: String = "",
        alamat: String = ""
    ) {
        _authState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.register(nama, email, password, role, whatsapp, alamat)
            result.fold(
                onSuccess = { user ->
                    _authState.value = UiState.Success(user)
                    _userProfileState.value = UiState.Success(user)
                },
                onFailure = { error ->
                    _authState.value = UiState.Error(
                        error.message ?: "Gagal melakukan pendaftaran akun."
                    )
                }
            )
        }
    }

    fun login(email: String, password: String, selectedRole: UserRole = UserRole.BUYER) {
        _authState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.login(email, password, selectedRole)
            result.fold(
                onSuccess = { user ->
                    _authState.value = UiState.Success(user)
                    _userProfileState.value = UiState.Success(user)
                },
                onFailure = { error ->
                    _authState.value = UiState.Error(
                        error.message ?: "Gagal masuk ke akun."
                    )
                }
            )
        }
    }

    fun loadUserProfile() {
        _userProfileState.value = UiState.Loading
        viewModelScope.launch {
            val result = repository.getCurrentUserProfile()
            result.fold(
                onSuccess = { user ->
                    _userProfileState.value = UiState.Success(user)
                },
                onFailure = { error ->
                    _userProfileState.value = UiState.Error(
                        error.message ?: "Gagal memuat profil pengguna."
                    )
                }
            )
        }
    }

    fun updateAddress(alamat: String, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val result = repository.updateUserAddress(alamat)
            result.fold(
                onSuccess = { user ->
                    _userProfileState.value = UiState.Success(user)
                    onComplete?.invoke(true)
                },
                onFailure = {
                    onComplete?.invoke(false)
                }
            )
        }
    }

    fun logout() {
        repository.logout()
        _authState.value = UiState.Idle
        _userProfileState.value = UiState.Idle
    }

    fun resetAuthState() {
        _authState.value = UiState.Idle
    }
}
