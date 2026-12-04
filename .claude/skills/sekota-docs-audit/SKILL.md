---
name: sekota-docs-audit
description: Audit docs/ Sekota terhadap kode dan build saat ini; pakai agen per peran, verifikasi klaim ke kode, lalu perbarui requirement/use case/arsitektur/test dan regenerasi docs/11-test-report.md.
---

# Audit kesegaran dokumentasi Sekota

Dipakai saat ditanya "apakah docs sudah terupdate?" atau setelah perubahan perilaku
yang menyentuh requirement, arsitektur, design system, atau pengujian.

## 1. Petakan dulu
- `ls docs/`, baca sendiri `docs/01-requirements.md` (sumber utama pertanyaan).
- Catat klaim yang mudah basi: daftar "Tidak termasuk", NFR jaringan/privasi, angka
  test, ukuran bundle, jumlah ikon/komponen, kolom responsif, nama use case di flow.

## 2. Tiga agen read-only, per peran
Spawn bersamaan (Agent tool), masing-masing diberi daftar file baca dan wajib
menyebut `file:line` untuk setiap temuan:
1. Requirements Analyst: 01, 02, 03, 09, README.
2. Software Architect: 04, 05, 06, 00.
3. QA/DevOps: 07, 08, 10, 11, 12, 13, 14, README + scripts/Dockerfile/compose.
Format keluaran: klaim lama (kutipan), bukti kode, usulan teks, severity.

## 3. Verifikasi sebelum menulis
- Output agen bukan kebenaran (aturan global). Cek setiap klaim dengan grep/read
  sebelum mengedit; buang yang tidak terbukti.
- Angka harus diukur, bukan diperkirakan:
  - test: jumlahkan `tests=` di `app/shared/build/test-results/jvmTest/*.xml`,
    `.../wasmJsBrowserTest/*.xml`, `server/build/test-results/test/*.xml`.
  - bundle: `ls -la app/webApp/build/dist/wasmJs/productionExecutable/`.
  - gambar: PIL `Image.open(...).size`.
  - kontras: hitung WCAG dari token hex, jangan salin angka lama.

## 4. Regenerasi laporan test

```powershell
.\scripts\test-report.ps1 -IncludeWasm
```

Jangan tanpa `-IncludeWasm`: skrip tetap membaca XML Wasm lama bila ada, sehingga
angka basi bisa masuk laporan. Timestamp header harus hari ini.

## 5. Konsistensi lintas dokumen
Angka yang sama muncul di 07, 08, 09, 11, README. Setelah regenerasi, samakan:
- total test = JVM + Wasm + server; sebutkan komposisi (termasuk jumlah UI test)
- suite yang berubah (mis. `ActiveSectionTest`)
- status backlog (SP5-xx/SP6-xx) di 08 vs 14
- ukuran bundle di 01 (NFR-02), 04 §12, dan 11

## 6. Perangkap yang sudah terbukti
- `docs/01` bagian "Tidak termasuk" sering memuat fitur yang sudah jadi (backend
  kontak, halaman legal). Cek terhadap FR yang ada.
- Flow diagram bisa menyebut use case yang tidak ada di kode; cocokkan nama dan
  urutan pemanggilan sebenarnya.
- `tools/visual/shots.mjs` memakai URL tetap dan menulis ke `build/verify/`;
  hanya `pages.mjs`/`a11y.mjs` yang menerima `$env:URL` dan menulis
  `docs/screenshots/`.
- Klaim "hover" pada baris suite / kartu FAQ harus dicek: beberapa hanya punya
  `clickable`, bukan `hoverable`.

## 7. Tutup
Commit `docs: ...` yang menyebut angka hasil ukur di badan pesan. Jangan mengubah
kode pada audit dokumentasi.
