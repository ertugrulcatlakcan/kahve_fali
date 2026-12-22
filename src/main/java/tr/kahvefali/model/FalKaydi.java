package tr.kahvefali.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "fal_kaydi")
public class FalKaydi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;

    @Column(name = "olusturma_zamani", nullable = false)
    private Instant olusturmaZamani;

    @Column(length = 80)
    private String baslik;

    @Column(name = "not_metni", length = 500)
    private String notMetni;

    @Column(nullable = false)
    private boolean favori;

    @OneToMany(mappedBy = "fal", cascade = CascadeType.PERSIST)
    private List<FalFotografi> fotograflar = new ArrayList<>();

    protected FalKaydi() {
    }

    public FalKaydi(Kullanici kullanici, Instant olusturmaZamani, String baslik, String notMetni) {
        this.kullanici = kullanici;
        this.olusturmaZamani = olusturmaZamani;
        gunluguGuncelle(baslik, notMetni);
    }

    public void gunluguGuncelle(String baslik, String notMetni) {
        this.baslik = baslik;
        this.notMetni = notMetni;
    }

    public void favoriyiGuncelle(boolean favori) {
        this.favori = favori;
    }

    public void fotografEkle(byte[] icerik) {
        fotograflar.add(new FalFotografi(this, fotograflar.size() + 1, icerik));
    }

    public Long getId() {
        return id;
    }

    public Instant getOlusturmaZamani() {
        return olusturmaZamani;
    }

    public String getBaslik() {
        return baslik;
    }

    public String getNotMetni() {
        return notMetni;
    }

    public boolean isFavori() {
        return favori;
    }
}
