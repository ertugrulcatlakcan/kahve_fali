const yukleyici = document.querySelector(".fotograf-yukleyici");
const girdi = document.querySelector("#fotograflar");
const alan = yukleyici.querySelector(".yukleme-alani");
const sayac = document.querySelector("#yukleme-sayaci");
const hata = document.querySelector("#yukleme-hatasi");
const liste = yukleyici.querySelector(".onizleme-izgarasi");
const sablon = document.querySelector("#fotograf-onizleme");
const form = document.querySelector(".fal-formu");
const kaydet = form.querySelector("button[type=submit]");
const kayitDurumu = document.querySelector("#kayit-durumu");
const sinir = Number(yukleyici.dataset.azami);
const dosyaSiniri = 5 * 1024 * 1024;
const secilenler = [];

function dosyaListesiniYaz(dosyalar) {
    const aktarim = new DataTransfer();
    for (const dosya of dosyalar) {
        aktarim.items.add(dosya);
    }
    girdi.files = aktarim.files;
}

function dosyalariGuncelle() {
    dosyaListesiniYaz(secilenler.map(secim => secim.dosya));
    sayac.textContent = secilenler.length + " / " + sinir + " fotoğraf";
    liste.hidden = secilenler.length === 0;
    liste.replaceChildren();

    secilenler.forEach((secim, sira) => {
        const oge = sablon.content.firstElementChild.cloneNode(true);
        const resim = oge.querySelector("img");
        resim.src = secim.onizleme;
        resim.alt = (sira + 1) + ". fincan fotoğrafı önizlemesi";
        const kaldir = oge.querySelector("button");
        kaldir.setAttribute("aria-label", (sira + 1) + ". fotoğrafı kaldır");
        kaldir.addEventListener("click", () => {
            URL.revokeObjectURL(secim.onizleme);
            secilenler.splice(sira, 1);
            hataGoster("");
            dosyalariGuncelle();
            const dugmeler = liste.querySelectorAll("button");
            (dugmeler[Math.min(sira, dugmeler.length - 1)] ?? girdi).focus();
        });
        liste.append(oge);
    });
}

function hataGoster(metin) {
    hata.textContent = metin;
    hata.hidden = !metin;
}

function yeniDosyalariEkle(dosyalar) {
    if (secilenler.length + dosyalar.length > sinir) {
        hataGoster("En fazla " + sinir + " fotoğraf ekleyebilirsiniz.");
    } else if (dosyalar.some(dosya => dosya.size > dosyaSiniri)) {
        hataGoster("Her fotoğraf 5 MB veya daha küçük olmalı.");
    } else if (dosyalar.some(dosya =>
        dosya.size === 0 || (dosya.type
            ? !["image/jpeg", "image/png"].includes(dosya.type)
            : !/\.(jpe?g|png)$/i.test(dosya.name)))) {
        hataGoster("Okunabilir bir JPG veya PNG fotoğraf ekleyiniz.");
    } else {
        hataGoster("");
        for (const dosya of dosyalar) {
            secilenler.push({ dosya, onizleme: URL.createObjectURL(dosya) });
        }
    }
    dosyalariGuncelle();
}

function yukleyiciyiBaslat() {
    const oncekiDosyalar = [...girdi.files];
    try {
        dosyaListesiniYaz(oncekiDosyalar);
    } catch {
        return;
    }

    yukleyici.dataset.gelistirildi = "";
    sayac.hidden = false;
    girdi.addEventListener("change", () => yeniDosyalariEkle([...girdi.files]));
    alan.addEventListener("dragover", olay => {
        if (!olay.dataTransfer.types.includes("Files")) {
            return;
        }
        olay.preventDefault();
        alan.classList.add("surukleme-uzerinde");
        olay.dataTransfer.dropEffect = "copy";
    });
    alan.addEventListener("dragleave", olay => {
        if (!alan.contains(olay.relatedTarget)) {
            alan.classList.remove("surukleme-uzerinde");
        }
    });
    alan.addEventListener("drop", olay => {
        olay.preventDefault();
        alan.classList.remove("surukleme-uzerinde");
        const dosyalar = [...olay.dataTransfer.files];
        if (dosyalar.length > 0) {
            yeniDosyalariEkle(dosyalar);
        }
    });
    yeniDosyalariEkle(oncekiDosyalar);
}

yukleyiciyiBaslat();

form.querySelectorAll("output[for][hidden].yardim").forEach((cikti) => {
    const alan = document.getElementById(cikti.htmlFor.value);
    const sayaciGuncelle = () => { cikti.textContent = alan.value.length + " / " + alan.maxLength; };
    alan.addEventListener("input", sayaciGuncelle);
    sayaciGuncelle();
    cikti.hidden = false;
    cikti.setAttribute("aria-live", "off");
});

form.addEventListener("submit", () => {
    kaydet.disabled = true;
    kayitDurumu.hidden = false;
});

window.addEventListener("pageshow", () => {
    kaydet.disabled = false;
    kayitDurumu.hidden = true;
});
