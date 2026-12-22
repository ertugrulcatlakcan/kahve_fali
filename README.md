# Kahve Falı

Java, Spring Boot ve MySQL ile fincan fotoğraflarını açılarına göre kaydetme uygulaması.

Kayıt ol, giriş yap ve **Yeni fal** sayfasında **Fotoğraf ekleyiniz** alanından bir ila beş JPG veya PNG seç. **Fallarım** sayfasında kayıtlarını arayabilir, fotoğraf sayısına göre filtreleyebilir, favorilerine ekleyebilir ve fotoğraflarını indirebilirsin. Kayıtlarına başlık ve not ekleyip daha sonra düzenleyebilirsin. Yeni fal kayıtları **Yorum bekliyor** durumunda gösterilir.

Yeni bir hesapla ilk girişte isteğe bağlı **Fal profili** ekranı açılır. Soyad, doğum bilgileri, cinsiyet, ilişki durumu, çalışma / eğitim durumu, ilgilendiğin konu ve kişisel notu daha sonra **Hesabım** üzerinden düzenleyebilirsin.

## Gerekenler

- Java 21 ve MySQL 8.4
- İlk Maven Wrapper çalıştırmasında bağımlılıkları indirmek için ağ bağlantısı
- MySQL'de `kahve_fali` adlı veritabanı ve bu veritabanında şema oluşturup veri yazabilen bir uygulama hesabı

## Windows'ta çalıştırma

MySQL istemcisinde bir yöneticiyle bağlanıp aşağıdaki örneği çalıştır. `kendi-guclu-parolan` değerini değiştir.

```sql
CREATE DATABASE kahve_fali CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'kahve_fali'@'localhost' IDENTIFIED BY 'kendi-guclu-parolan';
GRANT ALL PRIVILEGES ON kahve_fali.* TO 'kahve_fali'@'localhost';
```

Bu dizinde PowerShell aç ve çalıştır.

```powershell
$env:FAL_DB_KULLANICI = 'kahve_fali'
$env:FAL_DB_PAROLA = Read-Host 'MySQL uygulama parolası' -MaskInput
.\mvnw.cmd spring-boot:run
```

[Uygulamayı aç](http://localhost:8080). Flyway gerekli tabloları ve fotoğraf sırasını ilk açılışta hazırlar. Veritabanı başka bir adres ya da porttaysa `FAL_DB_URL` değişkenine JDBC bağlantı adresini yaz.

Bu bilgisayarda doğrulama için hazırlanmış taşınabilir JDK ve MySQL'i kullanmak için proje dizininde PowerShell'den `.\yerel-baslat.ps1` komutunu çalıştır. MySQL verileri ve parolaları bu bilgisayardaki `%LOCALAPPDATA%\KahveFaliRuntime` dizininde saklanır.

## iyzico Sandbox

**Hesabım → iyzico test ödemesi** sayfası 10 TL'lik bir Sandbox işlemi başlatır. Kart bilgileri iyzico'nun sayfasına girilir. Uygulama, dönen token ile ödeme sonucunu doğrudan iyzico'dan sorgular, yanıt imzasını ve işlem bilgilerini doğrular, ardından sonucu hesaba bağlı olarak saklar. Test işlemleri örnek alıcı bilgileri kullanır ve gerçek ücret alınmaz.

1. [iyzico Sandbox hesabına](https://sandbox-merchant.iyzipay.com/auth/register) kaydol veya giriş yap. **Ayarlar → Firma Ayarları → API Anahtarları** bölümünden API ve güvenlik anahtarlarını al.
2. Aşağıdaki komutları, MySQL için yukarıdaki ortam değişkenlerini ayarladığın PowerShell 7 penceresinde çalıştır. Anahtarları sohbet, kaynak kod veya GitHub üzerinden paylaşma.

   ```powershell
   $env:IYZICO_API_KEY = Read-Host 'iyzico Sandbox API anahtarı' -MaskInput
   $env:IYZICO_SECRET_KEY = Read-Host 'iyzico Sandbox güvenlik anahtarı' -MaskInput
   .\mvnw.cmd spring-boot:run
   ```

3. [Yerel siteyi](http://localhost:8080/odeme) aç ve giriş yap. **Test ödemesi başlat → iyzico ödeme sayfasını aç** yolunu izle. [iyzico test kartlarından](https://docs.iyzico.com/en/add-ons/test-cards) birini kullan. Dönüşten sonra **İşlem durumu** ekranını kontrol et. Gerekirse **Durumu sorgula** düğmesiyle yeniden sorgula.

Varsayılan dönüş adresi `http://localhost:8080/odeme/iyzico-donus` olarak ayarlanır. Farklı bir port veya HTTPS test adresi kullanıyorsan `IYZICO_CALLBACK_URL` değişkenine tam dönüş adresini yaz. Yayımdaki Docker Compose kurulumu, dönüş adresini `FAL_ALAN_ADI` üzerinden kurar. Sandbox anahtarlarını sunucudaki yerel `.env` dosyasına ekleyebilirsin. Bu dosya Git dışında tutulur.

## Yayın

HTTPS, Nginx, MySQL ve Spring Boot dağıtımı için [yayın kılavuzunu](YAYIN.md) izle. Yerel uygulamanın depolama sınırı varsayılan olarak hesap başına 120 faldır. Sınırı `FAL_KAYIT_SINIRI` ortam değişkeniyle ayarlayabilirsin.

## Katmanlar

- **Web** — Spring MVC yönlendirmeleri, Thymeleaf formları ve HTML/CSS sayfaları.
- **Güvenlik** — Spring Security form girişi, sunucu oturumu, BCrypt ve CSRF.
- **Servis** — Üyelik, fotoğraf doğrulama, fal kaydetme ve kişisel geçmiş.
- **Depo ve model** — JPA sorguları, MySQL tabloları ve ilişkiler.

Her fotoğraf en fazla 5 MB olabilir. Bir kayıtta en fazla beş fotoğraf bulunur. Uygulama dosya biçimini içeriğinden doğrular, fotoğrafı en uzun kenar en fazla 1.200 piksel olacak şekilde yeniden boyutlandırıp JPEG biçiminde kaydeder. Telefon JPEG dosyalarında çekim yönünü EXIF bilgisine göre korur.

Paket oluşturmak için `.\mvnw.cmd clean package` çalıştır.

## Görsel

Önceki fincan görseli ve sunum örneği yerleşik ImageGen ile oluşturuldu. Dosya `src/main/resources/static/gorsel/fincan.png` konumunda.

> Generate one realistic editorial still-life photo for a Turkish coffee fortune web application, landscape 4:3. Close overhead three-quarter view of a single small warm ivory porcelain Turkish coffee cup on matching saucer, with a thin russet pinstripe lip, cup interior showing pronounced deep brown spent coffee grounds in delicate natural irregular streaks and islands on the white porcelain walls and base. Handle visible to the right. On a plain warm dark umber wood tabletop, warm directional afternoon window light. Cup centered, completely inside the frame, strong tactile photo texture, warm mocha and muted cream. A few coffee beans at the margin if needed. No text, no logos, no people, no graphic overlays. Real photography style.

Windows PowerShell 5.1 kullanıyorsan parola girişinde `-MaskInput` yerine PowerShell 7 açabilir ya da parolayı yerel uygulama başlatıcısıyla yükleyebilirsin.

### Önceki açık tasarımın görselleri

Önceki ana sayfa için `src/main/resources/static/gorsel/fincan-modern.webp`, giriş ve kayıt sayfaları için `src/main/resources/static/gorsel/uyelik-modern.webp` yerleşik ImageGen ile üretildi. Tarayıcı için WebP biçiminde paketlendi.

> Photorealistic editorial product photo for the hero of a premium, clean modern Turkish coffee photo-journal web app. Landscape 4:3. A single sculptural ivory Turkish coffee cup on matching ceramic saucer with a very thin cobalt-blue line around the saucer and cup rim, clearly visible real dark brown coffee grounds inside the emptied cup like branching streaks. View from about 45 degrees above with handle facing right. Cup and saucer entirely inside frame, sitting on a seamless pale off-white / cool very pale blue matte surface. Bright directional daylight from upper left creates a beautiful crisp blue-tinted shadow extending diagonally across background. Sparse composition with clean geometric negative space, main object slightly right of center, no other objects, no text, no hands, no logos, natural warm brown coffee against cool bright blue-white. High-end contemporary magazine product photography.

> Vertical 4:5 photorealistic editorial brand photograph for a modern Turkish coffee photo-journal login screen. A close but complete top-down view of an ivory Turkish coffee cup with brown coffee grounds inside on an understated solid blue ceramic saucer. The tabletop is very light warm off white, with a pale periwinkle shadow cast across it by afternoon sunlight. Minimal composition, warm coffee contrasted with cobalt accent, architectural daylight, no text, no people, no logos, sophisticated bright contemporary magazine photography.

### Ana sayfa illüstrasyonu

Paylaşılan mobil tasarımdaki fincan çizimi referans alınarak yerleşik ImageGen ile üretildi. Şeffaf arka planlı WebP dosyası `src/main/resources/static/gorsel/telve-illustrasyon.webp` konumunda.

> Create one isolated transparent-background hero illustration for a mobile Turkish coffee journal. Use the attached design mockup only as a visual reference for its upper-right coffee-cup illustration. Deliver the cup illustration alone as a new asset, with none of the interface. Show a small ivory Turkish coffee cup filled with textured dark coffee, with a purple outline, a right-hand loop handle, a purple-and-orange stylized tulip on the cup, and a matching ivory saucer. Two lilac steam ribbons rise from the cup. A pale peach circle behind the top-right of the cup, one orange crescent moon and four small amber four-point stars complete the illustration. Draw clean ink contours, very subtle watercolor texture and cream-to-peach shading. Friendly premium app illustration with the exact visual mood of the mockup. Keep the shape of the cup, saucer, steam, moon and stars inside the very tight outer frame, with 3–5 percent transparent padding; center them as a unified composition in a landscape 5:4 image. Everything outside the silhouette and the pale peach circle is fully transparent. No lettering, captions, layout, UI, icons, screen borders or other objects.

### Önceki ana sayfanın fotoğrafı

Yerleşik ImageGen ile üretilen fincan fotoğrafının `fincan-gunlugu.webp` ve `fincan-gunlugu-640.webp` dosyaları `src/main/resources/static/gorsel/` altında bulunur.

> Create one photorealistic editorial still-life photograph for the main image of a Turkish coffee journal website. Square composition. Viewed from high three-quarter angle, a single small handmade ivory Turkish coffee cup with its handle to the right sits on a matching grooved ceramic saucer. Real dark brown spent grounds coat the interior in visible branching trails, with the cup empty of liquid. Center the cup and saucer and frame the entire saucer in the central 76% of the image so it can also crop a little at the top and bottom. The cup is on warm cognac-brown plaster or stone, with a small fold of deep brown linen touching the upper-left frame edge only. Natural afternoon window light from the upper right and a soft diagonal shadow create depth. Palette of espresso, warm clay, champagne ivory. Crisp tactile ceramic and telve, subdued film texture, contemporary food magazine photography. One cup and saucer, no additional tableware, no beans in the cup, no people, no text, no logos, no graphic overlays.

## Tasarım kaynakları

- İlk ekranda ana eyleme öncelik verme ve menü ifadelerini kısa tutma. [Apple Human Interface Guidelines](https://developer.apple.com/design/human-interface-guidelines/design-principles/) · [Arayüz metinleri](https://developer.apple.com/design/human-interface-guidelines/writing)
- Ekran genişliğine uyum sağlayan yerleşim ve ilgili içerikleri yüzeyler ve boşlukla gruplama. [Material Design](https://developer.android.com/codelabs/adaptive-material-guidance)
- Metin kontrastı, klavye odağı ve dokunma hedefleri. [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
- Ana sayfadaki açılır menü ve kartlar için yerleşik klavye ve kapatma davranışı. [HTML Popover](https://html.spec.whatwg.org/multipage/popover.html)
- Karşılaştırma için fotoğrafla başlayan kahve falı akışları. [Faladdin](https://play.google.com/store/apps/details?hl=tr&id=com.truemium.faly) · [Falcıya](https://falciya.com/)
- Tek yükleme alanı, klavyeyle erişilen dosya seçimi, sürükle-bırak ve ad göstermeyen görsel önizlemeler. [USWDS File input](https://designsystem.digital.gov/components/file-input/)
- Dosya biçimi ve adet sınırlarını yükleme alanının yanında belirten kısa metinler. [GOV.UK File upload](https://design-system.service.gov.uk/components/file-upload/)
- Eşit oranlı, ekrana göre sütun sayısını değiştiren fincan galerisi. [Material Design Image lists](https://m2.material.io/guidelines/components/grid-lists.html)
- Türkçe karakter desteğiyle yerel WOFF2 dosyaları halinde kullanılan yazı ailesi. [DM Sans](https://fonts.google.com/specimen/DM+Sans)
