package com.example.nusantarawear_new1.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.nusantarawear_new1.R
import com.example.nusantarawear_new1.ui.auth.LoginActivity

/**
 * Pusat penegakan Role-Based Access Control (RBAC) untuk seluruh layar dan aksi.
 */
object AccessControl {

    fun isAuthenticated(): Boolean = SessionManager.isLoggedIn()

    fun isSeller(): Boolean = SessionManager.isSeller()

    fun isBuyer(): Boolean = SessionManager.isBuyer()

    fun canManageProducts(): Boolean = isAuthenticated() && isSeller()

    /**
     * Memblokir akses layar khusus Penjual (AddProductActivity / EditProductActivity).
     * Mengembalikan false dan menutup Activity bila pengguna bukan Penjual.
     */
    fun enforceSellerScreen(activity: Activity): Boolean {
        if (!isAuthenticated()) {
            Toast.makeText(
                activity,
                "Silakan masuk terlebih dahulu untuk mengakses halaman ini.",
                Toast.LENGTH_SHORT
            ).show()
            activity.startActivity(Intent(activity, LoginActivity::class.java))
            activity.finish()
            return false
        }
        if (!isSeller()) {
            Toast.makeText(
                activity,
                activity.getString(R.string.access_denied_seller_only),
                Toast.LENGTH_LONG
            ).show()
            activity.finish()
            return false
        }
        return true
    }

    /**
     * Memblokir aksi khusus Penjual (tambah/ubah/hapus produk) dari dalam layar lain.
     */
    fun guardSellerAction(context: Context): Boolean {
        if (!isSeller()) {
            Toast.makeText(
                context,
                context.getString(R.string.access_denied_seller_only),
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        return true
    }
}
