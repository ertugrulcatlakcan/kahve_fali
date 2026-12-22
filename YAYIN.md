# Kahve Falı yayın kılavuzu

Bu paket tek sunucuda Nginx üzerinden HTTPS ile Spring Boot ve MySQL 8.4 çalıştırır. Nginx, ana makineye açılan tek servistir. Uygulamanın sağlık kontrolü ve MySQL iç ağda kalır. Parola değişikliği ve hesap silme aynı uygulama örneğindeki açık oturumları sonlandırır.

## Mevcut EC2 yayınını GitHub Actions'a bağla

GitHub Actions `main` dalına her push'ta Java 21 ile Maven doğrulamasını ve JAR paketlemesini çalıştırır. AWS bağlantısı girildiğinde paketi özel bir S3 kovasına yükler ve EC2'ye Systems Manager Run Command üzerinden dağıtır. EC2'de bulunan `.env`, HTTPS sertifikası ve MySQL volume'u kullanılır. SSM komutu başarıyla döndüğünde uygulama ve HTTPS sağlık kontrolleri tamamlanmıştır.

1. **EC2'yi belirle.** [Stockholm EC2 konsolunda](https://eu-north-1.console.aws.amazon.com/ec2/home?region=eu-north-1#Instances:) mevcut sunucuyu seç ve Instance ID'yi al. Tarayıcıdaki **Connect** seçeneğiyle bağlan. Sunucuda aşağıdaki komut mevcut Compose proje dizinini gösterir. İlk bağlantıda bu dizini kullan.

   ```bash
   sudo docker ps --filter label=com.docker.compose.project=kahve-fali \
     --format '{{.Label "com.docker.compose.project.working_dir"}}' | sort -u
   aws --version
   sudo docker compose version
   jq --version
   ```

   Dizin altında `.env`, `yayin/gizli/mysql-uygulama` ve `yayin/gizli/mysql-yonetici` bulunmalı. `jq` eksikse Ubuntu'da `sudo apt-get install jq`, Amazon Linux'ta `sudo dnf install jq` komutunu kullan. AWS CLI kurulu değilse [AWS CLI 2 kurulumunu](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html) uygula.

2. **AWS dağıtım rolünü oluştur.** EC2 ile aynı bölgede CloudFormation → **Create stack → Upload a template file** seçeneğini aç ve [EC2 şablonunu](yayin/ec2-cloudformation.yaml) yükle. `InstanceId` ve `ProjectDirectory` değerlerini gir. EC2 zaten bir IAM rolü kullanıyorsa `ExistingInstanceRole` alanına rolün adını yaz. Hesabında GitHub OIDC sağlayıcısı zaten varsa `ExistingOidcProviderArn` alanına ARN'sini gir. Şablonun IAM kaynakları oluşturmasına izin ver.

3. **SSM bağlantısını doğrula.** Instance'ın IAM rolü yoksa CloudFormation **Outputs** altındaki `EC2RoleToAttach` rolünü EC2 → **Actions → Security → Modify IAM role** üzerinden ata. Mevcut rolü kullandıysan rolde `AmazonSSMManagedInstanceCore` veya eşdeğer Systems Manager izinleri bulunmalı. Systems Manager → **Fleet Manager** ekranında instance'ın yönetilen düğüm olarak göründüğünü doğrula. [SSM Agent kurulum seçenekleri](https://docs.aws.amazon.com/systems-manager/latest/userguide/ssm-agent.html).

4. **GitHub değişkenlerini gir.** GitHub → **Settings → Secrets and variables → Actions → Variables** altında CloudFormation çıktılarından şu repository değişkenlerini oluştur.

   | GitHub değişkeni | CloudFormation çıktısı |
   | --- | --- |
   | `AWS_REGION` | `AWSRegion` |
   | `AWS_ROLE_ARN` | `AWSRoleArn` |
   | `EC2_INSTANCE_ID` | `EC2InstanceId` |
   | `DEPLOY_BUCKET` | `DeployBucket` |
   | `SSM_DOCUMENT` | `SSMDocument` |

5. **İlk dağıtımı başlat.** GitHub → **Actions → EC2 yayın → Run workflow** üzerinden `main` dalını seç. İş bitince logda `Yayındaki commit` ve `HTTPS doğrulandı` satırlarını kontrol et. EC2'de sonraki sürümler `ec2-surumler` altında, dağıtım öncesi MySQL yedekleri ise `ec2-yedekler` altında saklanır. Aktif sürümün yolu `ec2-aktif` bağlantısından görülebilir.

iyzico Sandbox anahtarları sunucunun mevcut `.env` dosyasından okunur. Yerelde Windows hesabıyla şifrelenmiş anahtar dosyası EC2'ye kopyalanmaz. Sistemin HTTPS adresi iyzico dönüş URL'sini belirler.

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
