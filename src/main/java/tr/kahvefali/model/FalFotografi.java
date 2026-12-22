package tr.kahvefali.model;

import jakarta.persistence.*;

@Entity
@Table(name = "fal_fotografi",
        uniqueConstraints = @UniqueConstraint(columnNames = {"fal_id", "sira"}))
public class FalFotografi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fal_id")
    private FalKaydi fal;

    @Column(nullable = false)
    private int sira;

    @Lob
    @Column(nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] icerik;

    protected FalFotografi() {
    }

    FalFotografi(FalKaydi fal, int sira, byte[] icerik) {
        this.fal = fal;
        this.sira = sira;
        this.icerik = icerik;
    }
}
