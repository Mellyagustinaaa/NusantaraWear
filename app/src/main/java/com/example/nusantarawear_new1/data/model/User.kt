package com.example.nusantarawear_new1.data.model

import com.google.firebase.firestore.DocumentSnapshot

data class User(
    val uid: String = "",
    val nama: String = "",
    val email: String = "",
    val role: String = UserRole.BUYER.code,
    val whatsapp: String = "",
    val alamat: String = "",
    val createdAt: Long = 0L
) {
    val userRole: UserRole
        get() = UserRole.fromString(role)

    val isSeller: Boolean
        get() = userRole == UserRole.SELLER

    fun toMap(): Map<String, Any> {
        return mapOf(
            "uid" to uid,
            "nama" to nama,
            "email" to email,
            "role" to userRole.code,
            "whatsapp" to whatsapp,
            "alamat" to alamat,
            "createdAt" to createdAt
        )
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): User? {
            if (!doc.exists()) return null
            val rawRole = doc.getString("role")
            return User(
                uid = doc.getString("uid") ?: doc.id,
                nama = doc.getString("nama") ?: "",
                email = doc.getString("email") ?: "",
                role = UserRole.fromString(rawRole).code,
                whatsapp = doc.getString("whatsapp") ?: "",
                alamat = doc.getString("alamat") ?: "",
                createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
            )
        }
    }
}
