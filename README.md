# NusantaraWear — Aplikasi Katalog E-Commerce Fashion Lokal Indonesia

**NusantaraWear** adalah aplikasi Android berbasis **Kotlin**, **XML Layout (Material Design 3)**, dan **Firebase** yang dirancang sebagai platform katalog e-commerce fashion lokal Indonesia. Aplikasi ini memperkenalkan serta mengelola koleksi busana tradisional dan modern Nusantara seperti **Batik**, **Tenun**, **Songket**, **Kebaya**, **Fashion Etnik**, dan **Aksesoris Lokal**.

---

## 1. Identitas & Arsitektur Aplikasi

- **Nama Aplikasi:** NusantaraWear
- **Package Name:** `com.example.nusantarawear_new1`
- **Arsitektur:** MVVM (*Model - View - ViewModel*) + *Repository Pattern*
- **Teknologi Utama:**
  - Kotlin & Kotlin Coroutines (`kotlinx-coroutines-android`, `kotlinx-coroutines-play-services`)
  - XML Layout & ViewBinding (tanpa Jetpack Compose)
  - Material Design 3 (`MaterialCardView`, `BottomNavigationView`, `ChipGroup`, `TextInputLayout`)
  - RecyclerView (`ListAdapter` & `DiffUtil`)
  - Firebase Authentication (Email & Password)
  - Cloud Firestore (`users` & `products`)
  - Firebase Storage (Penyimpanan foto produk)
  - Android Photo Picker / Activity Result API
  - Glide (Pemuatan dan caching gambar produk)

---

## 2. Palet Warna Desain UI/UX

| Nama Warna | Kode Hex | Penggunaan Utama |
| :--- | :--- | :--- |
| **Deep Espresso** | `#1A120E` | Warna tipografi utama & gradien gelap |
| **Rich Dark Brown** | `#3A2418` | Warna primer, tombol utama, header, dan status bar |
| **Warm Bronze** | `#6B4A2E` | Warna varian coklat perunggu, border, dan aksen kartu |
| **Antique Gold** | `#A88642` | Warna sekunder emas, CTA, harga, dan highlight |
| **Warm Sand Beige** | `#D5C4AE` | Latar belakang utama aplikasi, chip, dan badge |
| **Charcoal Slate** | `#4A4A46` | Warna teks sekunder / deskripsi pendukung |

---

## 3. Struktur Folder & Package

```text
com.example.nusantarawear_new1
├── data
│   ├── model
│   │   ├── Product.kt
│   │   └── User.kt
│   └── repository
│       ├── AuthRepository.kt
│       └── ProductRepository.kt
├── ui
│   ├── auth
│   │   ├── LoginActivity.kt
│   │   └── RegisterActivity.kt
│   ├── home
│   │   └── HomeFragment.kt
│   ├── product
│   │   ├── AddProductActivity.kt
│   │   ├── EditProductActivity.kt
│   │   ├── ProductAdapter.kt
│   │   ├── ProductDetailActivity.kt
│   │   └── ProductFragment.kt
│   └── profile
│       └── ProfileFragment.kt
├── viewmodel
│   ├── AuthViewModel.kt
│   └── ProductViewModel.kt
├── utils
│   ├── Constants.kt
│   ├── FormatUtils.kt
│   ├── NetworkUtils.kt
│   └── UiState.kt
└── MainActivity.kt
```

---

## 4. Konfigurasi Manual Firebase (Wajib Dilakukan Sebelum Menjalankan Fitur Online)

Sesuai aturan pengerjaan, proyek ini **tidak menyertakan file konfigurasi Firebase palsu**. Agar seluruh fitur autentikasi, database Firestore, dan upload gambar Storage terhubung ke proyek Firebase Anda, lakukan langkah-langkah berikut:

### Langkah 1: Buat Project & Unduh `google-services.json`
1. Buka [Firebase Console](https://console.firebase.google.com/).
2. Buat project baru (misalnya: `NusantaraWear`) atau gunakan project yang sudah ada.
3. Tambahkan aplikasi Android dengan **Package Name** yang sama persis:
   ```text
   com.example.nusantarawear_new1
   ```
4. Unduh file **`google-services.json`**.
5. Letakkan file **`google-services.json`** tersebut ke dalam folder **`app/`**:
   ```text
   NusantaraWear_new1/app/google-services.json
   ```
   *(Catatan: `app/build.gradle.kts` telah dikonfigurasi secara otomatis untuk mengaktifkan plugin `com.google.gms.google-services` begitu file `app/google-services.json` terdeteksi).*

### Langkah 2: Aktifkan Firebase Authentication
1. Di Firebase Console, buka menu **Build > Authentication > Get started**.
2. Pilih tab **Sign-in method**.
3. Pilih **Email/Password**, aktifkan (**Enable**), lalu klik **Save**.

### Langkah 3: Aktifkan Cloud Firestore & Atur Rules
1. Di Firebase Console, buka menu **Build > Firestore Database > Create database**.
2. Pilih lokasi server terdekat (misalnya `asia-southeast2 (Jakarta)`).
3. Buka tab **Rules**, lalu salin aturan keamanan dari file [`firestore.rules`](firestore.rules) pada project ini dan klik **Publish**.
4. Aplikasi akan secara otomatis membaca dan menulis ke dua koleksi berikut:
   - **Collection `users`**: `uid`, `nama`, `email`, `createdAt`
   - **Collection `products`**: `id`, `namaProduk`, `deskripsi`, `harga`, `kategori`, `stok`, `imageUrl`, `createdAt`, `updatedAt`

### Langkah 4: Aktifkan Firebase Storage & Atur Rules
1. Di Firebase Console, buka menu **Build > Storage > Get started**.
2. Buka tab **Rules**, lalu salin aturan keamanan dari file [`storage.rules`](storage.rules) pada project ini dan klik **Publish**.
3. Gambar produk yang dipilih dari galeri akan otomatis diunggah ke folder `products/` di Firebase Storage dan URL-nya disimpan ke atribut `imageUrl` di Firestore.

---

## 5. Cara Menjalankan Aplikasi

1. Buka project **`NusantaraWear_new1`** menggunakan **Android Studio**.
2. Pastikan file `google-services.json` sudah diletakkan di `app/google-services.json`.
3. Klik **Sync Project with Gradle Files**.
4. Hubungkan perangkat Android fisik atau jalankan Android Emulator.
5. Klik tombol **Run 'app'** (`Shift + F10`) atau jalankan perintah berikut melalui terminal:
   ```powershell
   .\gradlew.bat assembleDebug
   ```

---

## 6. Petunjuk Membuat Signed APK / Release APK

Untuk menghasilkan file APK yang dapat diinstal pada perangkat Android lain:

### Opsi A: Membuat Signed APK melalui Android Studio
1. Pada menu bar Android Studio, pilih **Build > Generate Signed App Bundle or APK...**
2. Pilih **APK**, lalu klik **Next**.
3. Pada bagian **Key store path**:
   - Klik **Create new...** jika belum memiliki keystore.
   - Tentukan lokasi penyimpanan file `.jks`, isi password keystore, alias key (misalnya `nusantarawear_key`), password key, serta masa berlaku (minimal 25 tahun), lalu klik **OK**.
4. Klik **Next**, pilih build variant **`release`**, lalu klik **Create**.
5. File Signed APK akan tersedia di folder:
   ```text
   app/release/app-release.apk
   ```

### Opsi B: Membuat Debug APK Siap Instal (Tanpa Keystore Manual)
1. Pilih menu **Build > Build Bundle(s) / APK(s) > Build APK(s)** atau jalankan:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
2. File APK yang sudah ditandatangani dengan debug key siap diinstal di perangkat Android lain melalui lokasi:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

