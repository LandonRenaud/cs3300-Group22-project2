(() => {
    const key = "gather.theme";
    const colors = { light: "#f6f2e9", dark: "#262822" };
    const system = window.matchMedia("(prefers-color-scheme: dark)");
    const root = document.documentElement;
    const themeColor = document.querySelector('meta[name="theme-color"]');
    let preference;
    let toggle;

    function setPreference(value) {
        preference = value === "light" || value === "dark" ? value : null;
        applyTheme();
    }

    function applyTheme() {
        const theme = preference ?? (system.matches ? "dark" : "light");
        root.dataset.theme = theme;
        themeColor?.setAttribute("content", colors[theme]);
        toggle?.setAttribute("aria-pressed", String(theme === "dark"));
    }

    let saved;
    try {
        saved = localStorage.getItem(key);
    } catch {
        // The toggle can still work for this page if storage is unavailable.
    }
    setPreference(saved);
    system.addEventListener("change", applyTheme);
    window.addEventListener("storage", (event) => {
        if (event.key === key || event.key === null) setPreference(event.newValue);
    });

    document.addEventListener("DOMContentLoaded", () => {
        toggle = document.querySelector(".theme-toggle");
        if (!toggle) return;
        applyTheme();
        toggle.hidden = false;
        toggle.addEventListener("click", () => {
            setPreference(root.dataset.theme === "dark" ? "light" : "dark");
            try {
                localStorage.setItem(key, preference);
            } catch {
                // Keep the current page in the selected theme.
            }
        });
    });
})();
