# Sekota – Landing Page (Company Profile)

Static site (HTML + CSS + JS), no build step.

## Struktur
- `index.html` — landing page (company profile)
- `clarivio.html`, `ascendio.html`, `sociara.html`, `evidara.html` — halaman detail produk (di Vercel tampil sebagai /clarivio, /ascendio, dst.)
- `buku.html` — halaman Wawasan: detail keenam buku Sekota (tagline, blurb, pembaca, isi buku), tiap buku punya anchor sendiri, mis. `buku.html#blind-spot-radar`
- `kontak.html` — halaman Hubungi Kami (formulir email + pesan)
- `privasi.html`, `syarat-ketentuan.html` — Kebijakan Privasi dan Syarat & Ketentuan (DRAF, wajib direview tim legal sebelum tayang)
- `en/` — versi bahasa Inggris dari semua halaman di atas (di Vercel: /en, /en/clarivio, /en/kontak, dst.). Tombol ID/EN di header berpindah ke halaman yang sama dalam bahasa lain.
- `assets/` — logo Sekota & produk, miniatur dashboard, cover buku; `assets/products/` — tampilan produk untuk halaman detail (WebP)
- `vercel.json` — clean URL + cache untuk aset

## Deploy ke Vercel
1. Upload folder ini ke repo GitHub (atau pakai `vercel` CLI di folder ini).
2. Di Vercel: New Project → import repo → Framework Preset: **Other**.
3. Build Command: kosongkan · Output Directory: `.` (root) → Deploy.

Via CLI: `npm i -g vercel` lalu `vercel --prod` di dalam folder ini.

## Catatan
- Font dimuat dari Google Fonts (Plus Jakarta Sans, IBM Plex Mono).
- Animasi otomatis nonaktif untuk pengguna dengan pengaturan "reduce motion".
- Jawaban FAQ perlu direview tim Sekota sebelum live.
- Istilah bahasa Indonesia (mis. "Analisis Strategis & Risiko" sebagai pengganti "Intelijen") menunggu persetujuan direksi.

## Formulir Hubungi Kami
Formulir langsung menampilkan status "Pesan terkirim" setelah tombol Kirim ditekan, tanpa preview dan tanpa membuka aplikasi email.
Pengiriman sebenarnya diatur tim developer di fungsi `sendMessage(data)` pada `kontak.html` dan `en/kontak.html`
(lihat komentar "PENGIRIMAN PESAN — DIATUR TIM DEVELOPER"). Saat ini fungsi tersebut hanya simulasi berhasil.
- `data` berisi: `name`, `email`, `topic`, `message`, `lang`, `page`, `sentAt`.
- Fungsi harus mengembalikan Promise: resolve = tampil "Pesan terkirim"; reject = tampil pesan error dan isian formulir tetap utuh.
- Tujuan pengiriman (API sendiri, Formspree/Basin, Vercel Serverless Function, CRM, email) ditentukan tim developer.
