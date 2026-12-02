package com.example.nusantarawear_new1

import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.nusantarawear_new1.databinding.ActivityMainBinding
import com.example.nusantarawear_new1.ui.auth.LoginActivity
import com.example.nusantarawear_new1.ui.home.HomeFragment
import com.example.nusantarawear_new1.ui.product.ProductFragment
import com.example.nusantarawear_new1.ui.profile.ProfileFragment
import com.example.nusantarawear_new1.utils.SessionManager
import com.example.nusantarawear_new1.viewmodel.AuthViewModel
import com.example.nusantarawear_new1.viewmodel.ProductViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val authViewModel: AuthViewModel by viewModels()
    private val productViewModel: ProductViewModel by viewModels()

    private var currentNavItemId: Int = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pastikan pengguna sudah login sebelum mengakses aplikasi
        if (!authViewModel.isUserLoggedIn()) {
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        currentNavItemId = savedInstanceState?.getInt(KEY_SELECTED_NAV_ITEM, R.id.nav_home)
            ?: R.id.nav_home

        setupBottomNavigation()
        setupBackNavigation()

        if (savedInstanceState == null) {
            switchFragment(currentNavItemId)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SELECTED_NAV_ITEM, currentNavItemId)
    }

    private fun setupBottomNavigation() {
        val productMenuItem = binding.bottomNavigation.menu.findItem(R.id.nav_product)
        productMenuItem?.title = if (SessionManager.isSeller()) "Kelola" else "Katalog"

        binding.bottomNavigation.selectedItemId = currentNavItemId
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (currentNavItemId != item.itemId || supportFragmentManager.findFragmentById(R.id.fragmentContainer) == null) {
                currentNavItemId = item.itemId
                switchFragment(item.itemId)
            }
            true
        }
    }

    private fun switchFragment(itemId: Int) {
        val tag = when (itemId) {
            R.id.nav_product -> TAG_PRODUCT
            R.id.nav_profile -> TAG_PROFILE
            else -> TAG_HOME
        }

        val existingFragment = supportFragmentManager.findFragmentByTag(tag)
        val fragment: Fragment = existingFragment ?: when (itemId) {
            R.id.nav_product -> ProductFragment()
            R.id.nav_profile -> ProfileFragment()
            else -> HomeFragment()
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment, tag)
            .commit()
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (currentNavItemId != R.id.nav_home) {
                    binding.bottomNavigation.selectedItemId = R.id.nav_home
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    fun navigateToCatalogWithCategory(category: String) {
        productViewModel.setCategoryFilter(category)
        binding.bottomNavigation.selectedItemId = R.id.nav_product
    }

    fun navigateToProfile() {
        binding.bottomNavigation.selectedItemId = R.id.nav_profile
    }

    companion object {
        private const val KEY_SELECTED_NAV_ITEM = "key_selected_nav_item"
        private const val TAG_HOME = "tag_home_fragment"
        private const val TAG_PRODUCT = "tag_product_fragment"
        private const val TAG_PROFILE = "tag_profile_fragment"
    }
}
