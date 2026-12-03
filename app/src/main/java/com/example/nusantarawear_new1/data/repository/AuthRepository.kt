package com.example.nusantarawear_new1.data.repository

import com.example.nusantarawear_new1.data.model.User
import com.example.nusantarawear_new1.data.model.UserRole
import com.example.nusantarawear_new1.utils.Constants
import com.example.nusantarawear_new1.utils.SessionManager
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository {

    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            null
        }

    private val firestore: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            null
        }

    fun isUserLoggedIn(): Boolean {
        return auth?.currentUser != null || SessionManager.isLoggedIn()
    }

    fun getCurrentUserUid(): String? {
        return auth?.currentUser?.uid ?: SessionManager.getCurrentUid()
    }

    fun getCurrentRole(): UserRole {
        return SessionManager.getCurrentRole()
    }

    fun isSeller(): Boolean = SessionManager.isSeller()

    suspend fun register(
        nama: String,
        email: String,
        password: String,
        role: UserRole = UserRole.BUYER,
        whatsapp: String = "",
        alamat: String = ""
    ): Result<User> {
        val firebaseAuth = auth
        val db = firestore
        val normalizedWa = com.example.nusantarawear_new1.utils.WhatsAppHelper.normalize(whatsapp).orEmpty()
        val cleanAlamat = alamat.trim()

        if (firebaseAuth == null || db == null) {
            val demoUser = User(
                uid = "demo_user_${System.currentTimeMillis()}",
                nama = nama.trim(),
                email = email.trim(),
                role = role.code,
                whatsapp = normalizedWa,
                alamat = cleanAlamat,
                createdAt = System.currentTimeMillis()
            )
            SessionManager.saveSession(demoUser)
            return Result.success(demoUser)
        }

        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = authResult.user ?: return Result.failure(
                IllegalStateException("Gagal membuat akun pengguna.")
            )

            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(nama.trim())
                .build()
            firebaseUser.updateProfile(profileUpdates).await()

            val newUser = User(
                uid = firebaseUser.uid,
                nama = nama.trim(),
                email = email.trim(),
                role = role.code,
                whatsapp = normalizedWa,
                alamat = cleanAlamat,
                createdAt = System.currentTimeMillis()
            )

            db.collection(Constants.COLLECTION_USERS)
                .document(firebaseUser.uid)
                .set(newUser.toMap())
                .await()

            SessionManager.saveSession(newUser)
            Result.success(newUser)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthExceptionMessage(e)))
        }
    }

    suspend fun login(
        email: String,
        password: String,
        selectedRole: UserRole = UserRole.BUYER
    ): Result<User> {
        val firebaseAuth = auth
        val db = firestore

        if (firebaseAuth == null || db == null) {
            val nameFromEmail = email.substringBefore("@")
                .replace(".", " ")
                .split(" ")
                .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
            val demoUser = User(
                uid = "demo_user_${System.currentTimeMillis()}",
                nama = nameFromEmail.ifBlank { "Pengguna NusantaraWear" },
                email = email.trim(),
                role = selectedRole.code,
                createdAt = System.currentTimeMillis()
            )
            SessionManager.saveSession(demoUser)
            return Result.success(demoUser)
        }

        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = authResult.user ?: return Result.failure(
                IllegalStateException("Sesi pengguna tidak ditemukan.")
            )

            val userDoc = try {
                db.collection(Constants.COLLECTION_USERS)
                    .document(firebaseUser.uid)
                    .get()
                    .await()
            } catch (_: Exception) {
                null
            }

            val user = if (userDoc != null && userDoc.exists()) {
                val storedRoleStr = userDoc.getString("role")
                val parsed = User.fromDocument(userDoc)
                if (parsed != null) {
                    if (storedRoleStr.isNullOrBlank()) {
                        // Akun lama belum memiliki field role: simpan peran yang dipilih
                        val updatedUser = parsed.copy(role = selectedRole.code)
                        try {
                            db.collection(Constants.COLLECTION_USERS)
                                .document(firebaseUser.uid)
                                .set(updatedUser.toMap())
                                .await()
                        } catch (_: Exception) {
                        }
                        updatedUser
                    } else if (parsed.userRole != selectedRole) {
                        // Validasi ketat peran: blokir jika akun terdaftar dengan peran berbeda
                        firebaseAuth.signOut()
                        return Result.failure(
                            IllegalStateException(
                                "Akun ini terdaftar sebagai ${parsed.userRole.label}. Silakan pilih peran \"${parsed.userRole.label}\" untuk masuk."
                            )
                        )
                    } else {
                        parsed
                    }
                } else {
                    User(
                        uid = firebaseUser.uid,
                        nama = firebaseUser.displayName ?: email.substringBefore("@"),
                        email = firebaseUser.email ?: email.trim(),
                        role = selectedRole.code,
                        createdAt = firebaseUser.metadata?.creationTimestamp ?: System.currentTimeMillis()
                    )
                }
            } else {
                val fallbackUser = User(
                    uid = firebaseUser.uid,
                    nama = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@"),
                    email = firebaseUser.email ?: email.trim(),
                    role = selectedRole.code,
                    createdAt = firebaseUser.metadata?.creationTimestamp ?: System.currentTimeMillis()
                )
                try {
                    db.collection(Constants.COLLECTION_USERS)
                        .document(firebaseUser.uid)
                        .set(fallbackUser.toMap())
                        .await()
                } catch (_: Exception) {
                }
                fallbackUser
            }

            SessionManager.saveSession(user)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthExceptionMessage(e)))
        }
    }

    suspend fun getCurrentUserProfile(): Result<User> {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            val cached = SessionManager.getCurrentUser() ?: User(
                uid = "demo_user_local",
                nama = "Pengguna NusantaraWear",
                email = "demo@nusantarawear.id",
                role = SessionManager.getCurrentRole().code,
                createdAt = System.currentTimeMillis()
            )
            return Result.success(cached)
        }

        val firebaseUser = firebaseAuth.currentUser
        if (firebaseUser == null) {
            val cached = SessionManager.getCurrentUser()
            return if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(IllegalStateException("Pengguna belum masuk."))
            }
        }
        val db = firestore

        return try {
            val doc = db?.collection(Constants.COLLECTION_USERS)
                ?.document(firebaseUser.uid)
                ?.get()
                ?.await()

            val cachedRole = SessionManager.getCurrentRole()
            val user = if (doc != null && doc.exists()) {
                val parsed = User.fromDocument(doc)
                if (parsed != null && doc.getString("role").isNullOrBlank()) {
                    parsed.copy(role = cachedRole.code)
                } else {
                    parsed
                }
            } else {
                null
            } ?: User(
                uid = firebaseUser.uid,
                nama = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.email?.substringBefore("@")
                    ?: "Pengguna NusantaraWear",
                email = firebaseUser.email ?: "-",
                role = cachedRole.code,
                createdAt = firebaseUser.metadata?.creationTimestamp ?: System.currentTimeMillis()
            )

            SessionManager.saveSession(user)
            Result.success(user)
        } catch (_: Exception) {
            val fallback = SessionManager.getCurrentUser() ?: User(
                uid = firebaseUser.uid,
                nama = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.email?.substringBefore("@")
                    ?: "Pengguna NusantaraWear",
                email = firebaseUser.email ?: "-",
                role = SessionManager.getCurrentRole().code,
                createdAt = firebaseUser.metadata?.creationTimestamp ?: System.currentTimeMillis()
            )
            Result.success(fallback)
        }
    }

    suspend fun updateUserAddress(alamat: String): Result<User> {
        val cleanAlamat = alamat.trim()
        SessionManager.updateAddress(cleanAlamat)
        val current = SessionManager.getCurrentUser()
            ?: return Result.failure(IllegalStateException("Sesi pengguna tidak ditemukan."))
        val updated = current.copy(alamat = cleanAlamat)
        SessionManager.saveSession(updated)

        val uid = auth?.currentUser?.uid ?: current.uid
        val db = firestore
        if (db != null && uid.isNotBlank()) {
            try {
                db.collection(Constants.COLLECTION_USERS)
                    .document(uid)
                    .set(updated.toMap())
                    .await()
            } catch (_: Exception) {
            }
        }
        return Result.success(updated)
    }

    fun logout() {
        auth?.signOut()
        SessionManager.clearSession()
    }

    private fun mapAuthExceptionMessage(e: Exception): String {
        return when (e) {
            is FirebaseAuthInvalidUserException ->
                "Akun dengan email tersebut tidak ditemukan atau telah dinonaktifkan."
            is FirebaseAuthInvalidCredentialsException ->
                "Email atau kata sandi yang Anda masukkan salah. Silakan periksa kembali."
            is FirebaseAuthUserCollisionException ->
                "Alamat email ini sudah terdaftar. Silakan gunakan email lain atau masuk."
            is FirebaseAuthWeakPasswordException ->
                "Kata sandi terlalu lemah. Gunakan minimal 8 karakter."
            is FirebaseNetworkException ->
                "Koneksi internet terputus. Periksa jaringan Anda dan coba lagi."
            else -> {
                val msg = e.localizedMessage ?: ""
                when {
                    msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                        msg.contains(" credential ", ignoreCase = true) ||
                        msg.contains("password is invalid", ignoreCase = true) ->
                        "Email atau kata sandi yang Anda masukkan salah."
                    msg.contains("network", ignoreCase = true) ->
                        "Gagal terhubung ke server. Periksa koneksi internet Anda."
                    else -> msg.ifBlank { "Terjadi kesalahan autentikasi. Silakan coba lagi." }
                }
            }
        }
    }
}
