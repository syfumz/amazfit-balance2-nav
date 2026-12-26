# Xiaomi Vela Quick App (`.rpk`) — Redmi Watch 6 & Xiaomi Smart Band 11

Proyek Quick App berbasis **Xiaomi Vela JS** untuk:
- **Redmi Watch 6** (`432 × 514` AMOLED, 60 Hz)
- **Redmi Watch 6 Lite** (`410 × 502` AMOLED)
- **Redmi Watch 6 Active** (`390 × 450` AMOLED)
- **Xiaomi Smart Band 11** (`212 × 520` capsule AMOLED) — otomatis beralih ke *Band Pill Layout*!

## Fitur
- Deteksi resolusi otomatis via `@system.device` → tata letak **Watch** vs **Band Pill**.
- Jembatan komunikasi `@system.interconnect` (`src/common/interconnect.js`) untuk menerima telemetri JSON & mengirim perintah (`zoom_in`, `zoom_out`, `toggle_reverse`).
- Grafik profil elevasi berwarna kemiringan (Hijau / Kuning / Oranye / Merah).
- **Auto Screen-Off (AMOLED Black Curtain)** + **Wake-on-Turn** + getar (`@system.vibrator`).
- Peringatan batas kecepatan, waypoint hiking, dan tombol **↩ Balik** (*Heading Back*).

## Build & Sideload
1. Install **Xiaomi AIoT-IDE** (https://iot.mi.com/vela/quickapp/en/tools/).
2. Buka folder `watch-xiaomi-vela/`.
3. Pastikan `package` di `src/manifest.json` (`id.amazfit.navcompanion`) dan sertifikat *signing* selaras dengan APK Android Companion agar `@system.interconnect` dapat berkomunikasi lewat **Mi Fitness**.
4. Build file `.rpk`, lalu install ke Redmi Watch 6 atau Xiaomi Smart Band 11 melalui mode developer.

## Mode Tanpa Sideload (Langsung Jalan Hari Ini)
Jika belum ingin *compile* `.rpk`, cukup aktifkan **🔔 Notifikasi Belokan Pintar** di aplikasi Android Companion:
- Pilih profil **Band Basic** untuk **Xiaomi Smart Band 11** (atau Active `172×320`).
- Pilih profil **Smartwatch** untuk **Redmi Watch 6**.
- Izinkan penerusan notifikasi **Amazfit Nav** di aplikasi **Mi Fitness**.
