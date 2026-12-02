package com.example.nusantarawear_new1.data.model

enum class UserRole(val code: String, val label: String) {
    BUYER("BUYER", "Pembeli"),
    SELLER("SELLER", "Penjual");

    companion object {
        fun fromString(value: String?): UserRole {
            return when (value?.trim()?.uppercase()) {
                "SELLER", "PENJUAL" -> SELLER
                else -> BUYER
            }
        }
    }
}
