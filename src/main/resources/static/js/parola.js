document.querySelectorAll(".parola-goster").forEach((dugme) => {
    const parola = document.getElementById(dugme.getAttribute("aria-controls"));
    dugme.hidden = false;
    dugme.addEventListener("click", () => {
        const goster = parola.type === "password";
        parola.type = goster ? "text" : "password";
        dugme.setAttribute("aria-pressed", String(goster));
        dugme.textContent = goster ? "Gizle" : "Göster";
    });
});
