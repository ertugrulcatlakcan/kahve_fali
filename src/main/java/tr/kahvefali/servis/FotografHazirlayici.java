package tr.kahvefali.servis;

import com.drew.imaging.jpeg.JpegMetadataReader;
import com.drew.imaging.jpeg.JpegProcessingException;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.ExifReader;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

@Component
public class FotografHazirlayici {

    private static final int EN_UZUN_KENAR = 1200;
    private static final long EN_COK_PIKSEL = 50_000_000L;

    public byte[] fotografiHazirla(MultipartFile dosya, String fotografAdi) {
        try (InputStream akis = dosya.getInputStream();
             ImageInputStream gorsel = ImageIO.createImageInputStream(akis)) {
            if (gorsel == null) {
                throw bicimHatasi(fotografAdi);
            }
            Iterator<ImageReader> okuyucular = ImageIO.getImageReaders(gorsel);
            if (!okuyucular.hasNext()) {
                throw bicimHatasi(fotografAdi);
            }
            ImageReader okuyucu = okuyucular.next();
            try {
                return gorseliYenidenKodla(okuyucu, gorsel, dosya, fotografAdi);
            } finally {
                okuyucu.dispose();
            }
        } catch (IOException | IllegalArgumentException hata) {
            throw new FormHatasi(fotografAdi + " için yüklenen fotoğraf okunamadı.");
        }
    }

    private byte[] gorseliYenidenKodla(ImageReader okuyucu, ImageInputStream gorsel,
                                      MultipartFile dosya, String fotografAdi) throws IOException {
        String bicim = okuyucu.getFormatName().toLowerCase(Locale.ROOT);
        if (!bicim.equals("jpeg") && !bicim.equals("png")) {
            throw bicimHatasi(fotografAdi);
        }

        okuyucu.setInput(gorsel, true, true);
        int genislik = okuyucu.getWidth(0);
        int yukseklik = okuyucu.getHeight(0);
        if (genislik < 32 || yukseklik < 32 || (long) genislik * yukseklik > EN_COK_PIKSEL) {
            throw new FormHatasi(fotografAdi + " en az 32 × 32 ve en çok 50 megapiksel olmalı.");
        }

        int uzunKenar = Math.max(genislik, yukseklik);
        int ornekleme = Math.max(1, uzunKenar / EN_UZUN_KENAR);
        var ayarlar = okuyucu.getDefaultReadParam();
        ayarlar.setSourceSubsampling(ornekleme, ornekleme, 0, 0);
        BufferedImage kaynak = okuyucu.read(0, ayarlar);
        double oran = Math.min(1.0, (double) EN_UZUN_KENAR / uzunKenar);
        int yon = bicim.equals("jpeg") ? jpegYonunuOku(dosya) : 1;
        boolean eksenlerDegisir = yon >= 5 && yon <= 8;

        BufferedImage sonuc = new BufferedImage(
                Math.max(1, (int) Math.round((eksenlerDegisir ? yukseklik : genislik) * oran)),
                Math.max(1, (int) Math.round((eksenlerDegisir ? genislik : yukseklik) * oran)),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D grafik = sonuc.createGraphics();
        try {
            grafik.setColor(Color.WHITE);
            grafik.fillRect(0, 0, sonuc.getWidth(), sonuc.getHeight());
            grafik.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            grafik.scale(sonuc.getWidth(), sonuc.getHeight());
            grafik.transform(yonDonusumu(yon));
            grafik.scale(1.0 / kaynak.getWidth(), 1.0 / kaynak.getHeight());
            grafik.drawImage(kaynak, 0, 0, null);
        } finally {
            grafik.dispose();
        }

        ByteArrayOutputStream cikti = new ByteArrayOutputStream();
        if (!ImageIO.write(sonuc, "jpeg", cikti)) {
            throw new IOException("JPEG yazıcı bulunamadı.");
        }
        return cikti.toByteArray();
    }

    private int jpegYonunuOku(MultipartFile dosya) {
        try (InputStream akis = dosya.getInputStream()) {
            var exif = JpegMetadataReader.readMetadata(akis, List.of(new ExifReader()))
                    .getFirstDirectoryOfType(ExifIFD0Directory.class);
            Integer yon = exif == null ? null : exif.getInteger(ExifIFD0Directory.TAG_ORIENTATION);
            return yon == null ? 1 : yon;
        } catch (JpegProcessingException | IOException hata) {
            return 1;
        }
    }

    // EXIF yönünü kenarları 0–1 aralığındaki tuval üzerinde uygular.
    private AffineTransform yonDonusumu(int yon) {
        return switch (yon) {
            case 2 -> new AffineTransform(-1, 0, 0, 1, 1, 0);
            case 3 -> new AffineTransform(-1, 0, 0, -1, 1, 1);
            case 4 -> new AffineTransform(1, 0, 0, -1, 0, 1);
            case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
            case 6 -> new AffineTransform(0, 1, -1, 0, 1, 0);
            case 7 -> new AffineTransform(0, -1, -1, 0, 1, 1);
            case 8 -> new AffineTransform(0, -1, 1, 0, 0, 1);
            default -> new AffineTransform();
        };
    }

    private FormHatasi bicimHatasi(String fotografAdi) {
        return new FormHatasi(fotografAdi + " için JPG veya PNG fotoğrafı yükle.");
    }
}
