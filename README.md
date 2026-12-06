# FutsalMatch v2 — Android Studio (Kotlin + Supabase)

Aplikasi matchmaking tim futsal komunitas dengan **Supabase** (PostgREST + OkHttp + Gson), ViewBinding, Material 3, dan Downloadable Fonts (`Bricolage Grotesque` & `Plus Jakarta Sans`).

## Cara Setup Supabase & Menjalankan Project
1. Ekstrak file `FutsalMatchApp-v2.zip`.
2. Buat project baru di [Supabase](https://supabase.com), buka menu **SQL Editor**, lalu jalankan seluruh isi file **`supabase_schema.sql`** yang ada di folder utama project ini (otomatis membuat 5 tabel + mengisi 5 tim demo).
3. Buka **Project Settings → API** di Supabase Dashboard, salin **Project URL** dan **anon public key**.
4. Buka folder `FutsalMatchApp-v2` di Android Studio, lalu buka file:
   `app/src/main/java/com/futsalmatch/app/data/supabase/SupabaseConfig.kt`
   dan isi `SUPABASE_URL` serta `SUPABASE_ANON_KEY`.
5. Klik **Sync Project with Gradle Files** dengan koneksi internet aktif (JDK 17 / Embedded JDK).
6. Jalankan aplikasi di Emulator atau HP Android (minSdk 24).

## Akun Demo (Dari `supabase_schema.sql`)
- `kapten_elang` / `123456` (Elang Muda · Surabaya · Sedang)
- `kapten_garuda` / `123456` (Garuda FC · Malang · Jago)
- `kapten_banteng` / `123456` (Banteng United · Jakarta · Jago)
- `kapten_merpati` / `123456` (Merpati FC · Bandung · Sedang)
- `kapten_rajawali` / `123456` (Rajawali FC · Malang · Pemula)
