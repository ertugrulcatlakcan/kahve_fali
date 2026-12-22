package tr.kahvefali.servis;

import com.iyzipay.Options;
import com.iyzipay.model.Address;
import com.iyzipay.model.BasketItem;
import com.iyzipay.model.BasketItemType;
import com.iyzipay.model.Buyer;
import com.iyzipay.model.CheckoutForm;
import com.iyzipay.model.CheckoutFormInitialize;
import com.iyzipay.model.Currency;
import com.iyzipay.model.Locale;
import com.iyzipay.model.Status;
import com.iyzipay.request.CreateCheckoutFormInitializeRequest;
import com.iyzipay.request.RetrieveCheckoutFormRequest;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tr.kahvefali.depo.TestOdemeDeposu;
import tr.kahvefali.depo.TestOdemeDeposu.Durum;
import tr.kahvefali.depo.TestOdemeDeposu.Odeme;

@Service
public class IyzicoTestOdemeServisi {

    public static final BigDecimal TEST_TUTARI = new BigDecimal("10.00");
    private static final String PARA_BIRIMI = Currency.TRY.name();

    private final TestOdemeDeposu depo;
    private final Options ayarlar;
    private final URI donusAdresi;

    public IyzicoTestOdemeServisi(TestOdemeDeposu depo,
                                @Value("${fal.iyzico.api-key}") String apiKey,
                                @Value("${fal.iyzico.secret-key}") String secretKey,
                                @Value("${fal.iyzico.callback-url}") URI donusAdresi) {
        this.depo = depo;
        this.donusAdresi = donusAdresi;
        ayarlar = new Options();
        ayarlar.setBaseUrl("https://sandbox-api.iyzipay.com");
        ayarlar.setApiKey(apiKey.strip());
        ayarlar.setSecretKey(secretKey.strip());
    }

    public boolean hazirMi() {
        String sunucu = donusAdresi.getHost();
        boolean yerel = "localhost".equalsIgnoreCase(sunucu) || "127.0.0.1".equals(sunucu);
        return ayarlar.getApiKey().startsWith("sandbox-") && ayarlar.getSecretKey().startsWith("sandbox-")
                && sunucu != null && donusAdresi.getUserInfo() == null
                && donusAdresi.getQuery() == null && donusAdresi.getFragment() == null
                && "/odeme/iyzico-donus".equals(donusAdresi.getPath())
                && ("https".equalsIgnoreCase(donusAdresi.getScheme())
                    || (yerel && "http".equalsIgnoreCase(donusAdresi.getScheme())));
    }

    public String baslat(long kullaniciId, String ip) {
        if (!hazirMi()) {
            throw new FormHatasi("iyzico Sandbox ayarları tamamlanmamış.");
        }
        String id = UUID.randomUUID().toString();
        CheckoutFormInitialize sonuc;
        try {
            sonuc = CheckoutFormInitialize.create(istekOlustur(id, kullaniciId, ip), ayarlar);
        } catch (RuntimeException hata) {
            throw new FormHatasi("iyzico bağlantısı kurulamadı. Biraz sonra tekrar dene.");
        }

        if (sonuc == null || !Status.SUCCESS.getValue().equals(sonuc.getStatus())) {
            throw new FormHatasi("iyzico test ödeme formunu açamadı. Sandbox anahtarlarını ve dönüş adresini kontrol et.");
        }
        if (!id.equals(sonuc.getConversationId()) || !gecerliToken(sonuc.getToken())
                || sonuc.getSignature() == null || !sonuc.verifySignature(ayarlar.getSecretKey())
                || !guvenliOdemeAdresi(sonuc.getPaymentPageUrl())) {
            throw new FormHatasi("iyzico test ödeme formu doğrulanamadı.");
        }
        depo.kaydet(new Odeme(id, TEST_TUTARI, sonuc.getToken(), sonuc.getPaymentPageUrl(), Durum.BEKLIYOR),
                kullaniciId);
        return id;
    }

    public void sonucuDogrula(Odeme odeme) {
        if (!hazirMi() || odeme.durum() != Durum.BEKLIYOR) {
            return;
        }
        RetrieveCheckoutFormRequest istek = new RetrieveCheckoutFormRequest();
        istek.setLocale(Locale.TR.getValue());
        istek.setConversationId(odeme.id());
        istek.setToken(odeme.token());

        CheckoutForm sonuc;
        try {
            sonuc = CheckoutForm.retrieve(istek, ayarlar);
        } catch (RuntimeException hata) {
            return;
        }
        if (sonuc == null || !Status.SUCCESS.getValue().equals(sonuc.getStatus())
                || !odeme.id().equals(sonuc.getConversationId()) || !odeme.id().equals(sonuc.getBasketId())
                || !odeme.token().equals(sonuc.getToken()) || !PARA_BIRIMI.equals(sonuc.getCurrency())
                || sonuc.getPrice() == null || odeme.tutar().compareTo(sonuc.getPrice()) != 0
                || sonuc.getPaidPrice() == null || sonuc.getPaymentStatus() == null
                || sonuc.getPaymentId() == null || sonuc.getPaymentId().isBlank()
                || sonuc.getPaymentId().length() > 64 || sonuc.getSignature() == null
                || !sonuc.verifySignature(ayarlar.getSecretKey())) {
            return;
        }
        if ("FAILURE".equals(sonuc.getPaymentStatus()) || Integer.valueOf(-1).equals(sonuc.getFraudStatus())) {
            depo.sonucuKaydet(odeme.id(), Durum.BASARISIZ, sonuc.getPaymentId());
        } else if ("SUCCESS".equals(sonuc.getPaymentStatus()) && Integer.valueOf(1).equals(sonuc.getFraudStatus())
                && odeme.tutar().compareTo(sonuc.getPaidPrice()) == 0) {
            depo.sonucuKaydet(odeme.id(), Durum.BASARILI, sonuc.getPaymentId());
        }
    }

    public static boolean gecerliToken(String token) {
        return token != null && token.length() <= 128 && token.matches("[a-zA-Z0-9_-]+");
    }

    private static boolean guvenliOdemeAdresi(String adres) {
        if (adres == null || adres.length() > 2048) {
            return false;
        }
        try {
            URI url = URI.create(adres);
            String sunucu = url.getHost();
            return "https".equalsIgnoreCase(url.getScheme()) && url.getUserInfo() == null
                    && (url.getPort() == -1 || url.getPort() == 443) && sunucu != null
                    && sunucu.startsWith("sandbox-") && sunucu.endsWith(".iyzipay.com");
        } catch (IllegalArgumentException hata) {
            return false;
        }
    }

    private CreateCheckoutFormInitializeRequest istekOlustur(String id, long kullaniciId, String ip) {
        // Örnek alıcı bilgileri yalnızca Sandbox içindir. Fal profili bilgileri iyzico'ya gönderilmez.
        String adres = "Test Mahallesi, Deneme Sokak No 1";
        Buyer alici = new Buyer();
        alici.setId(Long.toString(kullaniciId));
        alici.setName("Test");
        alici.setSurname("Müşteri");
        alici.setGsmNumber("+905350000000");
        alici.setEmail("odeme-testi@example.com");
        alici.setIdentityNumber("74300864791");
        alici.setRegistrationAddress(adres);
        alici.setCity("İstanbul");
        alici.setCountry("Türkiye");
        alici.setZipCode("34000");
        alici.setIp(ip);

        Address fatura = new Address();
        fatura.setContactName("Test Müşteri");
        fatura.setAddress(adres);
        fatura.setCity("İstanbul");
        fatura.setCountry("Türkiye");
        fatura.setZipCode("34000");

        BasketItem kalem = new BasketItem();
        kalem.setId("fal-test");
        kalem.setName("Kahve Falı test ödemesi");
        kalem.setCategory1("Dijital hizmet");
        kalem.setItemType(BasketItemType.VIRTUAL.name());
        kalem.setPrice(TEST_TUTARI);

        CreateCheckoutFormInitializeRequest istek = new CreateCheckoutFormInitializeRequest();
        istek.setLocale(Locale.TR.getValue());
        istek.setConversationId(id);
        istek.setBasketId(id);
        istek.setPrice(TEST_TUTARI);
        istek.setPaidPrice(TEST_TUTARI);
        istek.setCurrency(PARA_BIRIMI);
        istek.setEnabledInstallments(List.of(1));
        istek.setCallbackUrl(donusAdresi.toASCIIString());
        istek.setBuyer(alici);
        istek.setBillingAddress(fatura);
        istek.setBasketItems(List.of(kalem));
        return istek;
    }
}
