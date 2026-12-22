package tr.kahvefali.depo;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import tr.kahvefali.model.FalKaydi;

import java.time.Instant;
import java.util.Optional;

public interface FalKaydiDeposu extends JpaRepository<FalKaydi, Long> {

    @Query(value = """
            select f.id as id, f.olusturmaZamani as olusturmaZamani, f.baslik as baslik,
                   f.favori as favori, count(p) as fotografSayisi, min(p.id) as kapakId
            from FalKaydi f join f.fotograflar p
            where f.kullanici.eposta = :eposta
              and (:arama = '' or locate(lower(:arama), lower(coalesce(f.baslik, ''))) > 0
                  or locate(lower(:arama), lower(coalesce(f.notMetni, ''))) > 0)
              and (:yalnizFavoriler = false or f.favori = true)
              and (:fotografAdedi = 0 or (select count(p2) from FalFotografi p2 where p2.fal = f) = :fotografAdedi)
            group by f.id, f.olusturmaZamani, f.baslik, f.favori
            order by f.olusturmaZamani desc, f.id desc
            """, countQuery = """
            select count(f) from FalKaydi f
            where f.kullanici.eposta = :eposta
              and (:arama = '' or locate(lower(:arama), lower(coalesce(f.baslik, ''))) > 0
                  or locate(lower(:arama), lower(coalesce(f.notMetni, ''))) > 0)
              and (:yalnizFavoriler = false or f.favori = true)
              and (:fotografAdedi = 0 or (select count(p2) from FalFotografi p2 where p2.fal = f) = :fotografAdedi)
            """)
    Page<FalOzeti> kullanicininFallariniListele(String eposta, String arama, boolean yalnizFavoriler,
                                              int fotografAdedi, Pageable sayfa);

    @Query("""
            select count(distinct f.id) as falSayisi, count(p.id) as fotografSayisi,
                   count(distinct case when f.favori = true then f.id else null end) as favoriSayisi
            from FalKaydi f left join f.fotograflar p
            where f.kullanici.eposta = :eposta
            """)
    ArsivOzeti arsivOzetiGetir(String eposta);

    long countByKullanici_Id(Long kullaniciId);

    @Query("""
            select f from FalKaydi f
            where f.id = :id and f.kullanici.eposta = :eposta
            """)
    Optional<FalKaydi> kullanicininFaliniBul(long id, String eposta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FalKaydi f where f.id = :id and f.kullanici.id = :kullaniciId")
    Optional<FalKaydi> duzenlenecekFaliBul(long id, Long kullaniciId);

    interface FalOzeti {
        Long getId();
        Instant getOlusturmaZamani();
        String getBaslik();
        boolean getFavori();
        long getFotografSayisi();
        Long getKapakId();
    }

    interface ArsivOzeti {
        long getFalSayisi();
        long getFotografSayisi();
        long getFavoriSayisi();
    }
}
