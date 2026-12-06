-- ============================================================================
-- SKEMA DATABASE SUPABASE (PostgreSQL) UNTUK APLIKASI FUTSALMATCH
-- Jalankan seluruh script ini satu kali di: Supabase Dashboard -> SQL Editor
-- ============================================================================

-- 1. Tabel teams (menyimpan profil setiap tim futsal)
CREATE TABLE IF NOT EXISTS public.teams (
    id SERIAL PRIMARY KEY,
    nama_tim TEXT NOT NULL UNIQUE,
    kota TEXT NOT NULL,
    skill_level TEXT NOT NULL CHECK (skill_level IN ('JAGO', 'SEDANG', 'PEMULA')),
    no_whatsapp TEXT NOT NULL,
    deskripsi_singkat TEXT NOT NULL,
    foto_path TEXT NULL
);

-- 2. Tabel users (1 akun kapten = 1 tim, password disimpan sebagai hash SHA-256)
CREATE TABLE IF NOT EXISTS public.users (
    id SERIAL PRIMARY KEY,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    team_id INTEGER NOT NULL UNIQUE REFERENCES public.teams(id) ON DELETE CASCADE
);

-- 3. Tabel players (daftar anggota per tim, minimal 5 pemain)
CREATE TABLE IF NOT EXISTS public.players (
    id SERIAL PRIMARY KEY,
    team_id INTEGER NOT NULL REFERENCES public.teams(id) ON DELETE CASCADE,
    nama_pemain TEXT NOT NULL,
    posisi TEXT NULL
);

-- 4. Tabel matches (riwayat pertandingan antar dua tim)
CREATE TABLE IF NOT EXISTS public.matches (
    id SERIAL PRIMARY KEY,
    team_home_id INTEGER NOT NULL REFERENCES public.teams(id) ON DELETE CASCADE,
    team_away_id INTEGER NOT NULL REFERENCES public.teams(id) ON DELETE CASCADE,
    skor_home INTEGER NOT NULL DEFAULT 0,
    skor_away INTEGER NOT NULL DEFAULT 0,
    tanggal BIGINT NOT NULL,
    lokasi TEXT NOT NULL,
    sudah_di_review BOOLEAN NOT NULL DEFAULT FALSE
);

-- 5. Tabel reviews (review terkunci permanen, UNIQUE match_id -> 1 match 1 review)
CREATE TABLE IF NOT EXISTS public.reviews (
    id SERIAL PRIMARY KEY,
    match_id INTEGER NOT NULL UNIQUE REFERENCES public.matches(id) ON DELETE CASCADE,
    reviewer_team_id INTEGER NOT NULL REFERENCES public.teams(id) ON DELETE CASCADE,
    rating_sportivitas INTEGER NOT NULL CHECK (rating_sportivitas BETWEEN 1 AND 5),
    rating_ketepatan_waktu INTEGER NOT NULL CHECK (rating_ketepatan_waktu BETWEEN 1 AND 5),
    rating_skill_match INTEGER NOT NULL CHECK (rating_skill_match BETWEEN 1 AND 5),
    catatan_teks TEXT NOT NULL,
    tanggal_submit BIGINT NOT NULL,
    is_locked BOOLEAN NOT NULL DEFAULT TRUE
);

-- ============================================================================
-- PENGATURAN RLS (Row Level Security) AGAR REST API ANON KEY BISA AKSES DEMO
-- ============================================================================
ALTER TABLE public.teams DISABLE ROW LEVEL SECURITY;
ALTER TABLE public.users DISABLE ROW LEVEL SECURITY;
ALTER TABLE public.players DISABLE ROW LEVEL SECURITY;
ALTER TABLE public.matches DISABLE ROW LEVEL SECURITY;
ALTER TABLE public.reviews DISABLE ROW LEVEL SECURITY;

-- ============================================================================
-- DATA DEMO AWAL (5 Tim, 5 Akun Kapten, 25 Pemain, 9 Match, 7 Review)
-- Password semua akun demo: 123456
-- SHA-256("123456") = 8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92
-- ============================================================================
INSERT INTO public.teams (id, nama_tim, kota, skill_level, no_whatsapp, deskripsi_singkat, foto_path) VALUES
(1, 'Garuda FC', 'Malang', 'JAGO', '0812-3456-7890', 'Tim alumni teknik, main rutin Sabtu pagi. Cepat, rapi, suka bola pendek.', NULL),
(2, 'Banteng United', 'Jakarta', 'JAGO', '0813-2244-5566', 'Tim komunitas kantor Jakarta Selatan. Disiplin jadwal dan suka sparring kompetitif.', NULL),
(3, 'Elang Muda', 'Surabaya', 'SEDANG', '0812-5555-0102', 'Tim kampus, main rutin Kamis malam. Terbuka untuk uji coba.', NULL),
(4, 'Merpati FC', 'Bandung', 'SEDANG', '0857-8899-1122', 'Tim komunitas Bandung yang rutin main tiap akhir pekan. Mengutamakan sportivitas.', NULL),
(5, 'Rajawali FC', 'Malang', 'PEMULA', '0821-7788-3344', 'Tim pemula baru terbentuk, fokus fun futsal dan nambah jam terbang bersama.', NULL)
ON CONFLICT (nama_tim) DO NOTHING;

SELECT setval(pg_get_serial_sequence('public.teams', 'id'), COALESCE((SELECT MAX(id) FROM public.teams), 1));

INSERT INTO public.users (username, password_hash, team_id) VALUES
('kapten_garuda',   '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 1),
('kapten_banteng',  '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 2),
('kapten_elang',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 3),
('kapten_merpati',  '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 4),
('kapten_rajawali', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 5)
ON CONFLICT (username) DO NOTHING;

INSERT INTO public.players (team_id, nama_pemain, posisi) VALUES
(1, 'Rizky', 'Kiper'), (1, 'Dimas', 'Anchor'), (1, 'Fajar', 'Flank'), (1, 'Bima', 'Flank'), (1, 'Arga', 'Pivot'),
(2, 'Hendra', 'Kiper'), (2, 'Bagas', 'Anchor'), (2, 'Rian', 'Flank'), (2, 'Dika', 'Flank'), (2, 'Doni', 'Pivot'),
(3, 'Yusuf', 'Kapten · Anchor'), (3, 'Naufal', 'Kiper'), (3, 'Raka', 'Flank'), (3, 'Alif', 'Flank'), (3, 'Sidiq', 'Pivot'),
(4, 'Iqbal', 'Kiper'), (4, 'Reza', 'Anchor'), (4, 'Fahmi', 'Flank'), (4, 'Yoga', 'Flank'), (4, 'Fikri', 'Pivot'),
(5, 'Ilham', 'Kiper'), (5, 'Dani', 'Anchor'), (5, 'Kevin', 'Flank'), (5, 'Aldo', 'Flank'), (5, 'Wahyu', 'Pivot');

INSERT INTO public.matches (id, team_home_id, team_away_id, skor_home, skor_away, tanggal, lokasi, sudah_di_review) VALUES
(1, 3, 4, 3, 2, 1791460800000, 'Lapangan Pogot, Surabaya', FALSE),
(2, 1, 2, 3, 3, 1791115200000, 'GOR Ken Arok, Malang', TRUE),
(3, 3, 1, 2, 4, 1790510400000, 'GOR Tlogomas, Malang', TRUE),
(4, 1, 4, 5, 1, 1789905600000, 'Sudimoro Futsal, Malang', TRUE),
(5, 3, 5, 7, 1, 1789473600000, 'Lapangan Pogot, Surabaya', TRUE),
(6, 1, 5, 6, 0, 1789300800000, 'GOR Tlogomas, Malang', TRUE),
(7, 2, 1, 3, 2, 1788696000000, 'Tifosi Sport Center, Jakarta', TRUE),
(8, 3, 2, 1, 5, 1788350400000, 'Arena Wiyung, Surabaya', FALSE),
(9, 3, 4, 2, 2, 1787572800000, 'Lapangan Pogot, Surabaya', TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('public.matches', 'id'), COALESCE((SELECT MAX(id) FROM public.matches), 1));

INSERT INTO public.reviews (match_id, reviewer_team_id, rating_sportivitas, rating_ketepatan_waktu, rating_skill_match, catatan_teks, tanggal_submit, is_locked) VALUES
(2, 2, 5, 5, 5, 'Pertandingan sangat imbang dan sportif.', 1791201600000, TRUE),
(3, 3, 5, 5, 4, 'Permainan cepat dan rapi. Datang 10 menit lebih awal dan ramah.', 1790596800000, TRUE),
(4, 4, 5, 4, 5, 'Tim kuat dan fair play sepanjang laga.', 1789992000000, TRUE),
(5, 5, 5, 4, 4, 'Elang Muda main rapi dan suportif dengan tim pemula.', 1789560000000, TRUE),
(6, 1, 4, 4, 4, 'Semangat bagus dan tepat waktu.', 1789387200000, TRUE),
(7, 1, 5, 4, 5, 'Banteng United solid dan sangat kompetitif.', 1788782400000, TRUE),
(9, 3, 4, 4, 5, 'Laga seru dan seimbang sampai peluit akhir.', 1787659200000, TRUE)
ON CONFLICT (match_id) DO NOTHING;
