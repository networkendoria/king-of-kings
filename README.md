# King of Kings

Kapıcıdan Kralın Kralı'na uzanan, Android için geliştirilen Türkçe idle (tıklama) oyunu.
Android çerçevesiyle (AndroidX/Compose yok) Kotlin ile yazıldı; ekranlar kod içinde çizilir.

## Şu an oyunda olanlar (v0.4)

- **Rütbeler:** Kapıcı (Apartman) ve Çöpçü (Sokak). Gerçek terfi var: işler ve süpürge sıfırlanır, kalıcı +%25 kazanç bonusu kazanılır.
- **Ekonomi:** Her rütbede 5 iş, 25/50/100/200/400 adette ×2 çarpan, dokunma yükseltmesi (40 seviye).
- **Öğretici:** Karartılmış ekranda sadece dokunulacak yer parlak kalır; menüler sırayla açılır.
- **Görevler:** 3 günlük görev ve 11 kalıcı hedef, para ödüllü.
- **Çevrimdışı kazanç:** Kapalıyken en fazla 2 saatlik kazanç; kasa dolunca ve belirli aralıklarla bildirim (22:00–09:00 arası sessiz).
- **Canlı sahne:** Karakter konuşma balonları, rastgele altın bahşiş olayı.
- **Karton Levha (demo):** Kartona yazı yaz, geçenler yazıya göre yardım eder. 5 dakikada bir.
- **Ses ve müzik:** Kısık efektler ve hafif arka plan melodisi (Menü'den kapatılır).
- **Kayıt kodu:** İlerleme `KK1…` koduyla taşınır (kopyala / yükle, CRC doğrulamalı).
- **Güncelleme:** Sabit imza ile üstüne kurulur; oyun içinde yeni sürüm uyarısı.

## Planlananlar

Pazar Esnafı ve sonraki rütbeler, Taç (prestij), başarımlar ve istatistikler, sunucu aşaması (sıralama, tek cihaz kuralı, bulut kaydı).

## Derleme

Kod `main` dalına gönderilince GitHub Actions APK'yı derler ve Releases'te `dev-latest` olarak yayınlar.
Sabit imza için repoda `KK_PASS` ve `KK_KEYSTORE_B64` secret'ları tanımlı olmalıdır.
