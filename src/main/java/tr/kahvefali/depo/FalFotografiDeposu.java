package tr.kahvefali.depo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tr.kahvefali.model.FalFotografi;

import java.util.List;
import java.util.Optional;

public interface FalFotografiDeposu extends JpaRepository<FalFotografi, Long> {

    @Query("""
            select p.id from FalFotografi p
            where p.fal.id = :falId and p.fal.kullanici.eposta = :eposta
            order by p.sira
            """)
    List<Long> fotografKimlikleriniListele(long falId, String eposta);

    @Query("""
            select p.icerik from FalFotografi p
            where p.id = :fotografId and p.fal.id = :falId and p.fal.kullanici.eposta = :eposta
            """)
    Optional<byte[]> fotografIceriginiGetir(long falId, long fotografId, String eposta);
}
