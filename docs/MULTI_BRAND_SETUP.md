# Panduan Setup Multi-Brand (v4.1)
### Redmi Watch 6 • Xiaomi Smart Band 11 • Huawei Band Basic & Pro

Mulai **v4.1**, aplikasi Android Companion (`id.amazfit.navcompanion`) telah ditingkatkan dengan:
- **`UniversalBandNotifier.kt`**: Mesin notifikasi *turn-by-turn* pintar 4-tahap (`300m`, `150m`, `50m`, `arrive`), bar progres (`▰▰▰▱▱`), peringatan *overspeed*, *waypoint* hiking, *Heading Back*, mode *Live Card (ongoing)*, dan tombol **🧪 Uji Notifikasi**.
- **Endpoint HTTP Lokal Baru (`127.0.0.1:8765`)**:
  - `GET /nav` — Payload telemetri JSON lengkap.
  - `GET /map.png?w=<W>&h=<H>` — Peta *heading-up* beresolusi native sesuai layar jam/band (contoh: `432x514` untuk Redmi Watch 6, `212x520` untuk Xiaomi Band 11, `286x482` untuk Huawei Band 11/11 Pro, `194x368` untuk Band Basic).
  - `GET /command?action=zoom_in|zoom_out|toggle_reverse|stop` — Kontrol navigasi jarak jauh dari jam/band.
  - `GET /status` — Status koneksi, versi, mode navigasi, dan statistik cache offline.
- **Proyek `watch-xiaomi-vela/`**: Quick App `.rpk` untuk **Redmi Watch 6** (`432×514`), **Lite** (`410×502`), **Active** (`390×450`), dan **Xiaomi Smart Band 11** (`212×520` — *Band Pill Layout* otomatis).
- **Adaptasi `watch-huawei-lite/`**: Mendukung layar **Huawei Band 11 / 11 Pro** (`286×482`) dan **Huawei Band 9 / 10 Basic** (`194×368`) di samping Watch Fit 3/4/5 dan GT 3–6.

---

## 1. Setup Instan (Tanpa Sideload / Langsung Jalan)

Gunakan **Universal Band Notifier** di Android Companion:
1. Buka aplikasi **Amazfit Nav** → tekan ikon **`⚙️`**.
2. Aktifkan **🔔 Notifikasi Belokan Pintar (Band & Watch)**.
3. Pilih profil sesuai perangkat Anda:
   - **Band Basic** → **Xiaomi Smart Band 11** (`212×520`) / **Band 11 Active** / **Huawei Band 9–11 Basic**
   - **Band Pro** → **Huawei Band 11 Pro** (`286×482`) — menampilkan jam tiba (`HH:mm`), *pace*/kecepatan, *waypoint*, dan sisa tanjakan `↑`
   - **Smartwatch** → **Redmi Watch 6** (`432×514`) / Amazfit GTR 1–2 / GTS 2e / Universal
4. *(Opsional)* Aktifkan **Pin Notifikasi Aktif di Layar (Live Card)** agar kartu tetap tampil selama navigasi.
5. Tekan **🧪 Uji Kirim Notifikasi ke Jam / Band** untuk memverifikasi.
6. Pastikan izin notifikasi **Amazfit Nav** aktif di aplikasi pendamping:
   - **Xiaomi / Redmi**: **Mi Fitness → Perangkat → Notifikasi aplikasi → Amazfit Nav**
   - **Huawei**: **Huawei Health → Perangkat → Notifikasi → Amazfit Nav**

---

## 2. Mode Full App — Xiaomi Vela (`.rpk`)
Berlaku untuk **Redmi Watch 6**, **Redmi Watch 6 Lite**, **Redmi Watch 6 Active**, dan **Xiaomi Smart Band 11**.

Lihat panduan lengkap di [`watch-xiaomi-vela/README.md`](../watch-xiaomi-vela/README.md).

---

## 3. Mode Full App — Huawei Band Basic & Pro
Berlaku untuk perangkat Huawei yang mendukung instalasi Lite Wearable JS via DevEco Studio & Wear Engine:
1. Buka folder `watch-huawei-lite/` di DevEco Studio.
2. Fungsi `applyScreenGeometry()` otomatis mengenali:
   - **Watch GT 3–6 / Ultimate / D2**: `466 × 466`
   - **Watch Fit 3 / 4 / 5**: `408 × 480`
   - **Huawei Band 11 / 11 Pro**: `286 × 482` (`isBand = true`)
   - **Huawei Band 9 / 10 Basic**: `194 × 368` (`isBand = true`, `isMiniBand = true`)
3. Ikuti panduan *AppGallery Connect* & *signing* di [`docs/HUAWEI_SETUP.md`](HUAWEI_SETUP.md).
