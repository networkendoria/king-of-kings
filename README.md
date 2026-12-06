# King of Kings

Kapıcıdan Kralın Kralı'na uzanan, Android için geliştirilen Türkçe idle (tıklama) oyunu.
Android çerçevesiyle (AndroidX/Compose yok) Kotlin ile yazıldı; ekranlar kod içinde çizilir.

## Şu an oyunda olanlar (v0.5.2)

- **Saat koruması (v0.5.4):** Telefonun saatini değiştirerek hile yapılamaz. Çevrimdışı kazanç, açılıştan beri geçen süre sayacıyla hesaplanır; telefon yeniden başlatılırsa iki ayrı siteden alınan gerçek saatle doğrulanır (fark 5 dk üzeriyse o seferlik kazanç verilmez). İnternet yoksa en fazla 30 dk, doğrulanmamış toplam en fazla 1 saat verilir. Günlük görevler ve karton bekleme süresi de güvenilir saati kullanır.
- **Otomatik tıklayıcı uyarısı (v0.5.5):** İnsan elinin yapamayacağı dokunuş örüntüleri (aynı noktaya robot gibi eşit aralıklı, saniyede 14+ dokunuş, ya da dokunuş gönderen erişilebilirlik hizmeti açıkken çok düzenli hızlı dokunuş) algılanırsa kırmızı uyarı çıkar; birkaç saniye devam ederse ikinci uyarı çıkar. Normal oyuncu etkilenmez.
- **Akıllı güncelleme (v0.5.6):** Wi-Fi'de yeni sürüm sormadan indirilir ve kurulum ekranı açılır; mobil veride boyutu söyleyip sorar. Android güvenliği gereği son "Güncelle" onayı sistemden gelir.
- **Yeni yerleşim (v0.6.0):** Alt sekmeler Yükseltme / Geliştirme / Hedefler. Menü sağ üstteki profil kutusunda (çöp adam). Alım çarpanı tek düğmeyle döner: ×1 → ×5 → ×20 → ×25 → Maks.
- **Seviye ve XP (v0.7.0):** Profil portresinin altında seviye rozeti ve XP çubuğu. XP, toplam kazancın logaritmasından (her ×10 kazanç ≈ 100 XP) ve alınan görevlerden (25 XP) gelir; sadece görseldir, dengeyi etkilemez.
- **Başarımlar (v0.8.0):** Yeni alt sekme. 14 zor, uzun vadeli başarım (10.000 dokunuş, ₺1 milyar kazanç, 25 Taç gibi); hepsi gerçek sayaçlara bağlı. Kazanınca rozet ve +40 XP verir, para vermez.
- **Kralın Kaçışı görselleri ve denge düzeltmesi (v0.14.1):** Gönderilen kral, altın, sandık görselleri oyuna işlendi (karakter, altınlar ve engeller artık gerçek görsellerle çiziliyor). Engeller arası boşluk artık hız ne olursa olsun zıplamaya yetecek güvenli bir minimumun altına inmiyor. Altınlar artık rastgele/alakasız yerlerde çıkmıyor: ya o anda atlanan engelin tam üstünde (zıplayınca toplanacak şekilde, azami zıplama yüksekliğini hiç aşmadan) ya da engelsiz düz bir yerde, koşarken kendiliğinden toplanan kısa bir dizi halinde beliriyor.
- **Okçu Kral (v0.14.0):** Oyun Salonu'ndaki ikinci yeni mini oyun. Tam ekran bir nişancılık oyunu: hedef yatayda ileri geri hareket eder, parmağını basılı tutup nişan noktasını sürükleyip bıraktığında ok fırlar (hedef ok havadayken de hareket ettiği için önünü kesmek gerekir). Tur başına 6 ok; merkeze yakınlık puanı belirler. Kralın Kaçışı ile aynı kural: sınırsız "Tekrar Dene", ₺ ödülü yalnızca o günün rekoru kırıldığında verilir. Görseller yine basit/yer tutucu.
- **Kralın Kaçışı (v0.13.0):** Oyun Salonu'ndaki ilk yeni mini oyun açıldı. Tam ekran, kod içinde çizilen bir koşu oyunu: karakter otomatik koşar, dokununca zıplar, engellerden kaçar ve altın toplar; hız zamanla artar. Sınırsız "Tekrar Dene" serbest; ₺ ödülü yalnızca o günün rekorunu kırdığında verilir (aynı skoru tekrar tekrar oynayıp para üretilemez). Görseller şimdilik basit şekillerle (yer tutucu); kral/kraliçe görselleri sonra eklenecek.
- **Oyun Salonu (v0.12.0):** "Oyunlar" sekmesi artık tam ekran Oyun Salonu'nu açıyor (ana oyunun arka planı/HUD'u tamamen gizleniyor); Şans Çarkı ve Hızlı Tıklama kendi tam ekran sayfalarına taşındı, Kralın Kaçışı ve Okçu Kral "Yakında" etiketiyle görünüyor (yakında eklenecek). Oyun Salonu'nda geçirilen süre boyunca ana oyunun kazancı durmuyor: geri dönüldüğünde geçen süre kadar kazanç tek seferde ekleniyor.
- **Şans Çarkı düzeltmeleri (v0.11.1):** sekme adı "Oyunlar" olarak kısaltıldı (taşmıyor); çark dilimleri artık ödülle ters orantılı boyutta (büyük ödül = küçük/nadir dilim, görünen boyut = kazanma ihtimali); alt yarıdaki yazılar artık baş aşağı değil dik duruyor; döndürme animasyonu ValueAnimator ile daha güvenilir hale getirildi.
- **Mini Oyunlar sekmesi (v0.11.0):** yeni 5. sekme; Şans Çarkı (günde 1 ücretsiz çevirme, ₺ ödülü veya 1 dakikalık ×2 kazanç bonusu) ve Hızlı Tıklama (15 saniyede en çok dokunma, skora göre ₺ ödülü); her ikisi de günde bir kez oynanır, gün değişince yenilenir.
- **Tüm arayüz kraliyet teması + kral/kraliçe profil resimleri (v0.10.0):** Bütün paneller, düğmeler, sekmeler, pencereler, Hedefler/Başarımlar/Menü bordo-siyah-altın temaya geçti (parşömen kalktı); pencere başlıkları ve rütbe/para yazıları Cinzel fontuyla; profil resimleri artık erkek kral ve kraliçe portreleri (kayıttaki seçim aynı kaldı).
- **Kraliyet görsel kiti ve yeni Yükseltme sekmesi (v0.9.2):** Cinzel / Cinzel Decorative başlık fontları (SIL OFL, assets/fonts), kodla çizilen kraliyet paneli, kart, düğme, madalyon ve çubuk (Royal.kt); Yükseltme sekmesinde "Sv 17 → 22 · +X ₺/sn" kazanç önizlemesi.
- **Profil, menü ve dil (v0.9.1):** İki çöp adam profili (erkek/kız), isim ve resim düzenleme (kalem), ilk Taç'ta profil resminde taç, menüde seviye çubuğu ve 3 rozet kartı, Türkçe/İngilizce oyun dili (telefon diline göre otomatik açılır), bilgilendirme sitesi bağlantısı, sürüm ve telif satırı.
- **Sürüm numarası kuralı:** x.y.z — küçük güncellemede z artar (0.9.1 → 0.9.2); büyük ve önemli güncellemede y artar (0.9.x → 0.10.1 yerine 1.0.0'a kadar sırayla); z 9'da bitince bir üstteki sayı artar.

- **Rütbeler:** Kapıcı (Apartman), Çöpçü (Sokak), Pazar Esnafı (Pazar Yeri), Köy Muhtarı (Köy Meydanı). Gerçek terfi var: işler ve dokunma yükseltmesi sıfırlanır, kalıcı +%25 kazanç bonusu kazanılır.
- **Taç (prestij):** Son rütbede hedefe ulaşınca Taç giyilir. Rütbe Kapıcı'ya döner; her Taç kalıcı +%50 kazanç verir. Bir turda ne kadar çok kazanırsan o kadar çok Taç alırsın.
- **Ekonomi:** Her rütbede 5 iş, 25/50/100/200/400 adette ×2 çarpan, dokunma yükseltmesi (40 seviye). Terfi hedefleri: 2,5M / 6M / 18M / 40M.
- **Öğretici:** Karartılmış ekranda sadece dokunulacak yer parlak kalır; menüler sırayla açılır.
- **Görevler:** 3 günlük görev ve 15 kalıcı hedef (rütbe ve Taç görevleri dahil), para ödüllü.
- **Çevrimdışı kazanç:** Kapalıyken her saniye için sabit ₺40 (çalışan/çarpan etkilemez, en fazla 24 saat); belirli aralıklarla hatırlatma bildirimi (22:00–09:00 arası sessiz). Bildirim metni rütbenin karakterine göre değişir.
- **Canlı sahne:** Karakter konuşma balonları, rastgele altın bahşiş olayı.
- **Çöpçü hikâye sahnesi:** Çöpçü'ye geçince kısa bir animasyon oynar: çöpün arasında bir karton bulunur. Karton Levha ancak bu sahneden sonra açılır.
- **Karton Levha (demo):** Sadece Çöpçü rütbesinde, sahneden sonra. Kartona parmakla çiz; sade ve net çizim daha çok yardım getirir, karalama işe yaramaz. 5 dakikada bir.
- **Ses ve müzik:** Kısık efektler ve hafif arka plan melodisi (Menü'den kapatılır).
- **Kayıt kodu:** İlerleme `KK1…` koduyla taşınır (kopyala / yükle, CRC doğrulamalı).
- **Güncelleme:** Oyun içinde yeni sürüm uyarısı. Şu an imza sabit değil: yeni sürüm kurulurken önce kayıt kodu kopyalanıp eski oyun silinir.

## Planlananlar

Mahalle Muhtarı ve sonraki rütbeler, başarımlar ve istatistikler, sunucu aşaması (sıralama, tek cihaz kuralı, bulut kaydı).

## Derleme

Kod `main` dalına gönderilince GitHub Actions APK'yı derler ve Releases'te `dev-latest` olarak yayınlar.
Sabit imza için repoda `KK_PASS` ve `KK_KEYSTORE_B64` secret'ları tanımlı olmalıdır.
