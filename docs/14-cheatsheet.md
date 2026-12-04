# 14 — Cheat Sheet Operasional

Satu halaman untuk hal-hal yang paling sering lupa. Detail lengkap ada di
`12-runbook.md` (harian) dan `13-deployment.md` (server).

---

## 1. Perintah harian

| Mau apa | Perintah |
|---|---|
| **Lihat web untuk review** | `.\scripts\dev-web.ps1` → buka `http://127.0.0.1:8090` |
| **Setelah mengubah copy / UI** | `.\scripts\dev-web.ps1 -Build` (build Wasm lalu nyalakan ulang) |
| **Setelah mengubah Dockerfile / dependency** | `.\scripts\dev-web.ps1 -Rebuild` |
| **Selesai review** | `.\scripts\dev-web.ps1 -Stop` |
| **Aktifkan email Mailgun (dev)** | isi blok SMTP Mailgun di `.env.development` (host region, port 587, password SMTP bukan API key), lalu `.\scripts\dev-web.ps1 -Stop` dan `.\scripts\dev-web.ps1`; cek dashboard Mailgun -> Logs |
| **Aktifkan email Resend (dev)** | verifikasi domain di Resend, buat API key sending-only, isi blok Resend di `.env.development` (`smtp.resend.com:587`, user `resend`, API key sebagai password), restart stack, cek Resend -> Emails |
| **Cek dev server hidup** | `curl http://127.0.0.1:8090/health` → harus `ok` |
| **APK Android untuk dibagikan** | `.\gradlew.bat :app:androidApp:assembleDebug` |
| **Test cepat** | `.\gradlew.bat :app:shared:jvmTest` |
| **Test lengkap + laporan** | `.\scripts\test-report.ps1 -IncludeWasm` |
| **Simpan pekerjaan** | `git add -A; git commit -m "..."; git push` |

Semua perintah dijalankan dari root repo. Di Git Bash ganti `.\gradlew.bat` → `./gradlew`.

---

## 2. Alamat

| Target | URL |
|---|---|
| Web dev (mesin ini) | `http://127.0.0.1:8090` |
| Web dev (dari HP/MacBook sejaringan) | `http://10.253.128.237:8090` — cek `ipconfig` kalau IP berubah |
| Dev server tanpa container | `http://127.0.0.1:8765` (lihat §4) |
| Server API lokal | `http://127.0.0.1:8080` (`.\gradlew.bat :server:run`) |

Halaman penting (hash route):

```
#/id                    #/en
#/id/home/layanan       #/id/home/platform
#/id/product/clarivio   #/id/product/ascendio
#/id/product/sociara    #/id/product/evidara
#/id/books              #/id/contact
#/id/privacy            #/id/terms
```

---

## 3. Kalau bermasalah

| Gejala | Penyebab | Tindakan |
|---|---|---|
| `This site can't be reached` di :8090 | tunnel SSH mati | jalankan `.\scripts\dev-web.ps1` lagi |
| `machine did not transition into running state` | Podman Desktop memegang pipe `docker_engine` | tutup Podman Desktop, jalankan skrip (sudah otomatis) |
| `unable to load machine config file: invalid character 'ï'` | file config Podman kena BOM | skrip menulis ulang BOM-free; jalankan lagi. Manual: `python -c "import pathlib;p=pathlib.Path(r'C:\Users\eBdesk Teknologi\.config\containers\podman\machine\wsl\podman-machine-default.json');p.write_text(p.read_bytes().decode('utf-8-sig'),encoding='utf-8')"` |
| `connection refused` pada port 5xxxx | port SSH tercatat ≠ port VM | jalankan skrip — bagian penyelarasan port menanganinya |
| **Copy/UI tidak berubah di browser** | container menyajikan build dari image | `.\scripts\dev-web.ps1 -Build`, lalu hard refresh (Ctrl+Shift+R) |
| `adb: failed to stat remote object 'C:/Program Files/Git/sdcard/...'` | Git Bash mengubah path | awali perintah dengan `MSYS_NO_PATHCONV=1` |
| Form kontak gagal di HP fisik | URL API hardcoded `10.0.2.2:8080` (alamat emulator) | backlog **SP6-05**, belum diperbaiki |
| `:PATH: No such file or directory` | sintaks PowerShell dipakai di tool Bash | pakai `export VAR=nilai` |

Kalau skrip gagal total: `wsl --shutdown`, tunggu 5 detik, jalankan lagi.

---

## 4. Serve build tanpa container

Untuk iterasi cepat tanpa Podman:

```powershell
.\gradlew.bat :app:webApp:wasmJsBrowserDistribution
cd app\webApp\build\dist\wasmJs\productionExecutable
python -m http.server 8765 --bind 127.0.0.1
# http://127.0.0.1:8765/
```

Catatan: di alamat ini form kontak **tidak** berfungsi (tidak ada backend).
Untuk menguji kirim pesan, pakai stack container (`:8090`).

---

## 5. Di mana file pentingnya

| Path | Isi |
|---|---|
| `app/shared/src/commonMain/kotlin/id/sekota/` | Kode utama (feature-first: landing, product, books, contact, legal) |
| `.../feature/landing/data/LandingCatalog.kt` | Semua copy landing (bilingual) |
| `.../feature/product/data/ProductCatalog.kt` | Copy halaman produk |
| `.../core/designsystem/` | Warna, tipografi, spacing, komponen |
| `.../core/content/SiteContent.kt` | Nav, footer, teks bersama |
| `app/shared/src/commonMain/composeResources/drawable/` | Gambar, logo, screenshot produk |
| `server/src/main/kotlin/id/sekota/Application.kt` | API kontak, SMTP/FormSubmit |
| `scripts/dev-web.ps1` | Skrip nyalakan/matikan dev stack |
| `tools/visual/` | Skrip screenshot (Puppeteer) |
| `docs/screenshots/` | Screenshot ter-commit (dipakai dokumentasi) |
| `build/verify/` | Artefak sementara (tidak di-commit) |
| `dist/` | APK & zip yang dibagikan (tidak di-commit) |

---

## 6. Aturan singkat saat mengubah

1. **Copy selalu dua bahasa.** Setiap teks baru berupa `ltext("Indonesia", "English")`. Jangan pakai string resource platform.
2. **Jangan hardcode warna/ukuran.** Pakai `SekotaColors`, `SekotaTheme.type`, `SekotaSpacing`.
3. **Responsif.** Baca `LocalWindowSize`: Compact <600, Medium <860, Wide <1100, Expanded ≥1100.
4. **Ubah copy → jalankan test + refresh screenshot.** `.\gradlew.bat :app:shared:jvmTest`, lalu `node tools/visual/pages.mjs` dan `git checkout --` file yang tidak terkait.
5. **Commit kecil dan jelas**, hindari mencampur copy, layout, dan infrastruktur dalam satu commit.

---

## 7. Status yang masih terbuka

Lihat `08-sprint-plan.md` §Sprint 6.

| ID | Item | Status |
|---|---|---|
| SP6-04 | Ganti 4 screenshot produk Sociara (masih ada tulisan SLO) | **selesai 1 Des 2026** — aset design terpasang (1280 px) |
| SP6-05 | Base URL API kontak Android configurable | belum |
| SP6-06 | Hint web saat ponsel memakai mode desktop | belum |
| SP6-07 | Keputusan copy: "Pengelolaan data sosial", "Monitoring"/"Pemantauan" | butuh keputusan |
| — | PR #2 (`redesign/compose-multiplatform`) | **belum di-merge** |

---

## 8. Konteks mesin ini (kenapa ada skrip)

Podman di Windows/WSL mesin ini **tidak bisa mem-publish port container** karena
kernel WSL tidak punya `nft_fib_inet`. Karena itu stack dev memakai host
networking + tunnel SSH, dan `podman machine` sering mencatat state/port yang
salah. Semua itu dibungkus `scripts/dev-web.ps1`.

Detail akar masalah dan prosedur manual: skill `podman-wsl-dev`.

Di server Linux (staging/produksi) tidak ada masalah ini — cukup
`docker compose ... up -d` dengan publish port normal.
