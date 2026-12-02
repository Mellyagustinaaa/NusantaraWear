# Laporan Singkat Aplikasi NusantaraWear

**Mata Kuliah:** Mobile Programming (UAS)
**Nama / NIM:** _(isi)_
**Link GitHub:** _(isi)_
**Link APK:** _(isi)_

## 1. Deskripsi Aplikasi
NusantaraWear adalah aplikasi katalog e-commerce fashion lokal Indonesia (batik, tenun, songket, kebaya, dan pakaian adat). Pengguna dapat mendaftar/masuk, melihat katalog, mencari dan memfilter produk, melihat detail, serta mengelola produk (tambah, ubah, hapus) dengan data tersimpan online di Firebase.

**Teknologi:** Kotlin, XML + ViewBinding, Material Design 3, MVVM + Repository, Coroutines, Firebase Authentication, Cloud Firestore, Firebase Storage, Glide.

**Fitur utama:** Register/Login/Logout, Home (banner, kategori, produk terbaru), Katalog dengan SearchView + filter kategori, CRUD produk, detail produk, profil, BottomNavigationView, ambil foto dari kamera/galeri, musik latar.

## 2. Desain UI
- Palet warna: `#1A120E`, `#3A2418`, `#6B4A2E`, `#A88642`, `#D5C4AE`, `#4A4A46`.
- Gaya modern minimalis: kartu membulat, tipografi sans-serif, ruang putih lapang, logo wayang NusantaraWear.
- Navigasi: Beranda – Produk – Profil.

## 3. Struktur Data (Cloud Firestore)

```mermaid
erDiagram
    USERS {
        string uid PK
        string nama
        string email
        long createdAt
    }
    PRODUCTS {
        string id PK
        string namaProduk
        string asalDaerah
        string deskripsi
        long harga
        string kategori
        int stok
        string imageUrl
        long createdAt
        long updatedAt
    }
```

- Koleksi `users`: satu dokumen per pengguna (ID = uid Firebase Auth).
- Koleksi `products`: katalog produk; gambar di Firebase Storage (`products/`), URL disimpan di `imageUrl`.
- Aturan keamanan: `firestore.rules` dan `storage.rules` (hanya pengguna login yang boleh mengelola data).

## 4. Screenshot
_(Tempel screenshot dari emulator di sini)_
1. Login
2. Register
3. Beranda
4. Katalog + pencarian/filter
5. Detail produk
6. Tambah produk
7. Ubah produk
8. Dialog hapus
9. Profil + dialog logout
10. Data di Firebase Console (Authentication, Firestore, Storage)
