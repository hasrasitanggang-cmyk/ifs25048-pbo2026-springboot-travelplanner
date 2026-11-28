# Green Explorer — Tahap 11: Framework UI (Vaadin)

## File yang ditambahkan
- `LoginView.java` — route `/login`, login dengan `AuthSession`, ID komponen mengikuti modul.
- `RegisterView.java` — route `/register`, registrasi role USER melalui `AuthUseCase` dan login otomatis.
- `MainLayout.java` — AppLayout + drawer forest green, avatar, profile link, logout, dan route guard.
- `ProfileView.java` — route `/profile`, update nama dan ganti password melalui `UserUseCase`.
- `styles.css` — design system Green Explorer (forest, emerald, sage, canvas, ink), responsif dan reduced-motion.

## Cara memasang
Ekstrak ZIP dari root proyek `ifs25048-pbo2026-springboot-travelplanner`. Jangan ekstrak ke dalam folder `src` secara manual. File akan mengikuti struktur folder di dalam arsip.

## Route yang tersedia setelah tahap ini
- `/login`
- `/register`
- `/profile` (wajib login; menggunakan `MainLayout`)

Route dashboard `/` belum dibuat pada tahap ini; akan ditambahkan pada Tahap 12 bersama `TripView`.

## Pengujian manual
1. Buka `/register`; semua field wajib diisi.
2. Coba password konfirmasi yang berbeda; registrasi harus ditolak.
3. Registrasi akun baru; role harus `USER` dan sesi terbentuk.
4. Buka `/profile`; ubah nama lalu simpan.
5. Ganti password dengan password lama yang benar.
6. Logout; buka `/profile` lagi dan pastikan diarahkan ke `/login`.
7. Login dengan akun yang baru dibuat.
8. Login dengan `ROOT_USERNAME` dan `ROOT_PASSWORD`; role tampil `ADMIN`.
9. Buka `/register` atau `/login` saat sudah login; diarahkan ke `/profile`.
10. Periksa layout pada lebar desktop dan mobile serta navigasi keyboard.

## Catatan
- Tahap ini tidak mengubah `App.java`, `AppConfig.java`, `AuthSession.java`, Domain, atau database.
- Overview / My Journeys / Calendar / Budget Studio ditampilkan sebagai nonaktif/coming soon; route dan fiturnya dibuat pada Tahap 12–13.
- Upload foto profil belum diaktifkan di form; `FileStorage` akan dihubungkan pada tahap view berikutnya.
- Jalankan seluruh pengujian dari PowerShell pada root proyek: `.\mvnw.cmd clean test`.
