# King of Kings

Kapıcıdan Kralın Kralına: çevrimdışı çalışan, Android için bir ilerleme (idle/clicker) oyunu.

## Durum

- Aşama 0: kayıt sistemi (sürümlü kayıt paketi, kontrol haneli kayıt kodu, giriş ekranı) ✔
- Aşama 1: temel döngü (Kapıcı rütbesi: dokunma, 5 bina, geliştirmeler) ✔
- Sıradaki: bölgeler/rütbeler, terfi (Taç), depolar, çevrimdışı kazanç, bildirimler

## APK nasıl alınır

Her `main` güncellemesinde GitHub Actions otomatik derler.
APK'yı **Releases → "Son derleme" → KingOfKings.apk** altından indir.

## Yapı

- `Save.kt`: kayıt verisi, cihazda saklama, kayıt kodu (sıkıştır + CRC32 + Base32)
- `Game.kt`: sayılar, rütbeler, ekonomi kuralları
- `GameView.kt`: sahne çizimi (arka plan, karakter, efektler, üst bilgi)
- `MainActivity.kt`: giriş ekranları, panel, menü

Yalnızca Android çerçevesini kullanır (ek kütüphane yok).
