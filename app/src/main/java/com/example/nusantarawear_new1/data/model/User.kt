package com.example.nusantarawear_new1.data.model

import com.google.firebase.firestore.DocumentSnapshot

data class User(
    val uid: String = "",
    val nama: String = "",
    val email: String = "",
    val createdAt: Long = 0L
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "uid" to uid,
            "nama" to nama,
            "email" to email,
            "createdAt" to createdAt
        )
    }

    companion object {
        fun fromDocument(doc: DocumentSnapshot): User? {
            if (!doc.exists()) return null
            return User(
                uid = doc.getString("uid") ?: doc.id,
                nama = doc.getString("nama") ?: "",
                email = doc.getString("email") ?: "",
                createdAt = (doc.get("createdAt") as? Number)?.toLong() ?: 0L
            )
        }
    }
}

