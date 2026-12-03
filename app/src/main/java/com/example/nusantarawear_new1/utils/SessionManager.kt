package com.example.nusantarawear_new1.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.nusantarawear_new1.data.model.User
import com.example.nusantarawear_new1.data.model.UserRole

object SessionManager {
    private const val PREF_NAME = "nusantarawear_session_prefs"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_UID = "user_uid"
    private const val KEY_NAME = "user_name"
    private const val KEY_EMAIL = "user_email"
    private const val KEY_ROLE = "user_role"
    private const val KEY_WHATSAPP = "user_whatsapp"
    private const val KEY_ALAMAT = "user_alamat"
    private const val KEY_CREATED_AT = "user_created_at"
    private const val KEY_FAVORITES = "buyer_favorite_ids"
    private const val KEY_ORDERS = "nusantarawear_orders"

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }
    }

    fun saveSession(user: User) {
        prefs?.edit()?.apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_UID, user.uid)
            putString(KEY_NAME, user.nama)
            putString(KEY_EMAIL, user.email)
            putString(KEY_ROLE, user.userRole.code)
            putString(KEY_WHATSAPP, user.whatsapp)
            putString(KEY_ALAMAT, user.alamat)
            putLong(KEY_CREATED_AT, user.createdAt)
            apply()
        }
    }

    fun isLoggedIn(): Boolean {
        return prefs?.getBoolean(KEY_IS_LOGGED_IN, false) == true &&
            !prefs?.getString(KEY_UID, null).isNullOrBlank()
    }

    fun getCurrentUser(): User? {
        val sp = prefs ?: return null
        if (!isLoggedIn()) return null
        return User(
            uid = sp.getString(KEY_UID, "").orEmpty(),
            nama = sp.getString(KEY_NAME, "Pengguna NusantaraWear").orEmpty(),
            email = sp.getString(KEY_EMAIL, "").orEmpty(),
            role = UserRole.fromString(sp.getString(KEY_ROLE, UserRole.BUYER.code)).code,
            whatsapp = sp.getString(KEY_WHATSAPP, "").orEmpty(),
            alamat = sp.getString(KEY_ALAMAT, "").orEmpty(),
            createdAt = sp.getLong(KEY_CREATED_AT, 0L)
        )
    }

    fun getCurrentWhatsApp(): String = prefs?.getString(KEY_WHATSAPP, "").orEmpty()

    fun getCurrentAddress(): String = prefs?.getString(KEY_ALAMAT, "").orEmpty()

    fun updateAddress(alamat: String) {
        prefs?.edit()?.putString(KEY_ALAMAT, alamat.trim())?.apply()
    }

    fun getCurrentRole(): UserRole {
        val raw = prefs?.getString(KEY_ROLE, UserRole.BUYER.code)
        return UserRole.fromString(raw)
    }

    fun isSeller(): Boolean = getCurrentRole() == UserRole.SELLER

    fun isBuyer(): Boolean = getCurrentRole() == UserRole.BUYER

    fun getCurrentUid(): String? = prefs?.getString(KEY_UID, null)

    fun isFavorite(productId: String): Boolean {
        if (productId.isBlank()) return false
        val favs = prefs?.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()
        return productId in favs
    }

    fun toggleFavorite(productId: String): Boolean {
        val sp = prefs ?: return false
        val current = sp.getStringSet(KEY_FAVORITES, emptySet())?.toMutableSet() ?: mutableSetOf()
        val added = if (productId in current) {
            current.remove(productId)
            false
        } else {
            current.add(productId)
            true
        }
        sp.edit().putStringSet(KEY_FAVORITES, current).apply()
        return added
    }

    fun getFavoriteIds(): Set<String> {
        return prefs?.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    }

    fun recordOrder(orderSummary: String) {
        val sp = prefs ?: return
        val current = sp.getStringSet(KEY_ORDERS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(orderSummary)
        sp.edit().putStringSet(KEY_ORDERS, current).apply()
    }

    fun getRecordedOrders(): List<String> {
        return prefs?.getStringSet(KEY_ORDERS, emptySet())
            ?.sortedDescending()
            ?: emptyList()
    }

    fun clearSession() {
        prefs?.edit()?.apply {
            remove(KEY_IS_LOGGED_IN)
            remove(KEY_UID)
            remove(KEY_NAME)
            remove(KEY_EMAIL)
            remove(KEY_ROLE)
            remove(KEY_WHATSAPP)
            remove(KEY_ALAMAT)
            remove(KEY_CREATED_AT)
            apply()
        }
    }
}
