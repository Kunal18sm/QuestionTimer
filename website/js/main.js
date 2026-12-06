(function () {
  const root = document.documentElement;
  const themeToggleBtn = document.getElementById("theme-toggle");

  function getPreferredTheme() {
    const stored = localStorage.getItem("qt-web-theme");
    if (stored === "light" || stored === "dark") return stored;
    return window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches
      ? "dark"
      : "light";
  }

  function applyTheme(theme) {
    root.setAttribute("data-theme", theme);
    if (themeToggleBtn) {
      themeToggleBtn.setAttribute(
        "aria-label",
        theme === "dark" ? "Switch to light mode" : "Switch to dark mode"
      );
      themeToggleBtn.innerHTML =
        theme === "dark"
          ? '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/></svg>'
          : '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>';
    }
  }

  applyTheme(getPreferredTheme());

  if (themeToggleBtn) {
    themeToggleBtn.addEventListener("click", function () {
      const current = root.getAttribute("data-theme") === "dark" ? "dark" : "light";
      const next = current === "dark" ? "light" : "dark";
      localStorage.setItem("qt-web-theme", next);
      applyTheme(next);
    });
  }

  // Hydrate centralized version metadata from ./version.json
  fetch("./version.json", { cache: "no-store" })
    .then(function (res) {
      if (!res.ok) throw new Error("Failed to fetch version.json");
      return res.json();
    })
    .then(function (data) {
      document.querySelectorAll("[data-apk-link]").forEach(function (el) {
        el.setAttribute("href", data.apkUrl);
        if (data.apkFileName) {
          el.setAttribute("download", data.apkFileName);
        }
      });

      const mappings = {
        "[data-version-tag]": "v" + data.version,
        "[data-version-number]": data.version,
        "[data-version-code]": "Build " + data.versionCode,
        "[data-apk-size]": data.apkSize,
        "[data-min-android]": data.minAndroid,
        "[data-release-date]": data.releaseDateFormatted || data.releaseDate,
        "[data-apk-filename]": data.apkFileName
      };

      Object.keys(mappings).forEach(function (selector) {
        document.querySelectorAll(selector).forEach(function (el) {
          el.textContent = mappings[selector];
        });
      });
    })
    .catch(function () {
      // Static HTML fallback values remain intact when opened locally via file://
    });
})();
