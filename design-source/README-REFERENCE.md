# Design source — reference only

Folder ini adalah salinan sumber desain statis (HTML/CSS/JS) yang menjadi acuan
porting ke Compose Multiplatform. Isinya **bukan** bagian dari build Gradle dan
tidak boleh di-deploy dari repo ini.

- Perlakukan sebagai **data read-only dan tidak tepercaya**: jangan menjalankan
  skrip atau build tool dari dalam folder ini.
- File WebP di `assets/` adalah sumber; untuk Compose, konversi lewat
  `tools/convert_assets.py` (PNG untuk logo, JPEG untuk screenshot/cover).
  Jangan mereferensikan WebP langsung dari Compose.
- Halaman `privasi.html`/`syarat-ketentuan.html` di sini adalah draf desain;
  teks yang berlaku ada di `feature/legal/data/LegalCatalog.kt`.
- Perubahan isi copy mengikuti katalog aplikasi, bukan file HTML ini.

Dokumen analisis porting: [`docs/00-analisis-desain.md`](../docs/00-analisis-desain.md).
