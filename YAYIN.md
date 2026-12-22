# Kahve Falı yayın kılavuzu

Bu paket tek sunucuda Nginx üzerinden HTTPS ile Spring Boot ve MySQL 8.4 çalıştırır. Nginx, ana makineye açılan tek servistir. Uygulamanın sağlık kontrolü ve MySQL iç ağda kalır. Parola değişikliği ve hesap silme aynı uygulama örneğindeki açık oturumları sonlandırır.

## Sunucuyu hazırla

- Linux sunucu, Docker Engine ve Docker Compose eklentisini kullan. MySQL verileri için kalıcı disk ayır ve disk kullanımını izle.
- DNS kaydını sunucuya yönlendir. Sunucuda 80 ve 443 numaralı TCP portlarını aç.
- Alan adına ait HTTPS sertifikasını hazırla. Varsayılan bağlama dizini `/etc/letsencrypt`. `live/ALAN_ADI/fullchain.pem` ve `live/ALAN_ADI/privkey.pem` dosyaları bu dizinin altında olmalı. Farklı bir sertifika dizini için `FAL_TLS_DIZINI` tanımla.
- Bu ilk dağıtımda `172.31.74.0/24` ağı sunucudaki ağlarla çakışırsa `compose.yaml` içindeki kenar ağını, Nginx adresini ve `FAL_GUVENILIR_PROXY` değerini birlikte değiştir.

## Yayına al

Aşağıdaki komutlar proje klasöründe Bash ile çalışır. Parola dosyalarının okunabilirliği, kapsayıcıdaki uygulama kullanıcısının dosyayı açabilmesi içindir. Ana makinede üst dizin yalnızca dosya sahibine açıktır.

```bash
cp .env.example .env
install -d -m 700 yayin/gizli
openssl rand -hex 32 > yayin/gizli/mysql-uygulama
openssl rand -hex 32 > yayin/gizli/mysql-yonetici
chmod 644 yayin/gizli/mysql-uygulama yayin/gizli/mysql-yonetici
```

`.env` dosyasında `FAL_ALAN_ADI` değerini kendi alan adınla değiştir. Mevcut bir MySQL kurulumunu yeniden kullanıyorsan parola dosyaları veritabanındaki mevcut parolalarla eşleşmeli. Yeni parola dosyaları mevcut MySQL kullanıcılarının parolasını kendiliğinden değiştirmez.

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose exec -T gecit nginx -t
docker compose exec -T uygulama curl -fsS http://127.0.0.1:8080/actuator/health
```

HTTPS adresinden başlangıç sayfasını aç. Bir test hesabıyla kayıt, giriş, bir ve beş JPG/PNG yükleme, arşiv arama, fotoğraf indirme ve silmeyi kontrol et. Nginx aynı IP adresinden yoğun giriş, kayıt, yükleme ve hassas hesap işlemlerine 429 döndürür. HTTPS adresinde oturum çerezi Secure, HttpOnly ve SameSite=Lax bayraklarını taşır.

## Yedekle ve güncelle

MySQL sürüm geçişinden veya uygulama güncellemesinden önce yedek al. Yedek fotoğrafları, e-postaları ve parola özetlerini içerir. Erişimini sınırla ve geri yüklemeyi ayrı bir test veritabanında doğrula.

```bash
umask 077
set -o pipefail
docker compose exec -T veritabani sh -c '
  MYSQL_PWD="$(cat /run/secrets/FAL_DB_PAROLA)" mysqldump     --single-transaction --hex-blob --no-tablespaces -u kahve_fali kahve_fali
' | gzip > "kahve-fali-$(date +%F).sql.gz"
gzip -t "kahve-fali-$(date +%F).sql.gz"
```

Yeni sürümde `docker compose up -d --build` çalıştır ve servislerin sağlık durumunu kontrol et. Flyway şema geçişlerini uygular. Şema geçişi içeren bir sürümün geri dönüşünde önceki uygulama paketiyle eşleşen veritabanı yedeğini kullan.

Sertifikayı sunucunun sertifika yenileme yöntemiyle güncelle. Yenileme sonrasında Nginx’i `docker compose exec -T gecit nginx -s reload` ile yeniden yükle.

İlk sürüm parola değişikliğini hesabın içinden destekler. E-posta doğrulama ve unutulan parola için posta servisi entegrasyonu daha sonra eklenebilir. Kahve yorumlama tamamlanana kadar kayıtlar **Yorum bekliyor** durumundadır.
