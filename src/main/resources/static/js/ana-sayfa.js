const kahveMesajlari = [
    ["Bugünün fincanından günlüğüne bir cümle kalsın.", "Kahve molasında aklında kalan ilk düşünce neydi?"],
    ["Haftaya küçük bir niyetle başla.", "Bu hafta kendine zaman ayırmak için ne yapabilirsin?"],
    ["Bir ayrıntıya biraz daha yakından bak.", "Fincanında gözden kaçırdığın hangi küçük şekil var?"],
    ["Bugün sana iyi gelen bir anı hatırla.", "O anı daha sonra okumak için nasıl anlatırdın?"],
    ["Aklında yarım kalan bir düşünceye yer aç.", "Onu bir cümleyle yazsan ne derdin?"],
    ["Haftanın en güzel anını fincanının yanına not et.", "Bu haftadan hangi sohbeti ya da anı saklamak istersin?"],
    ["Kahveni acele etmeden iç.", "Bugün kendine ayırdığın zamanda en çok neyi fark ettin?"]
];

const bugun = new Date();
const [kahveMesaji, kahveSorusu] = kahveMesajlari[bugun.getDay()];
document.querySelectorAll("[data-kahve-mesaji]").forEach((alan) => {
    alan.textContent = kahveMesaji;
});
document.querySelector("[data-kahve-sorusu]").textContent = kahveSorusu;

document.querySelectorAll(".ana-icerik button[commandfor]").forEach((dugme) => {
    const pencere = document.getElementById(dugme.getAttribute("commandfor"));
    if (dugme.commandForElement !== pencere) {
        dugme.addEventListener("click", () => pencere.showModal());
    }
    pencere.addEventListener("click", (olay) => {
        if (olay.target === pencere) pencere.close();
    });
});

const darMenu = document.getElementById("dar-menu");
darMenu.querySelector('a[href$="#nasil-calisir"]')?.addEventListener("click", () => darMenu.hidePopover());

const mesajKisayolu = document.querySelector(".ana-mesaj-karti");
const yeniIsareti = mesajKisayolu.querySelector(".ana-mesaj-yeni");
const mesajTarihi = bugun.toDateString();
const okumaAnahtari = "kahve-fali-mesaj-tarihi";
try {
    yeniIsareti.hidden = localStorage.getItem(okumaAnahtari) === mesajTarihi;
} catch {
    yeniIsareti.hidden = false;
}
mesajKisayolu.addEventListener("click", () => {
    yeniIsareti.hidden = true;
    try {
        localStorage.setItem(okumaAnahtari, mesajTarihi);
    } catch {
        // Bu sekmedeki işaret, tarayıcı depolaması kapalıyken de kaldırılır.
    }
});
