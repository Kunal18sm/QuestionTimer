# Question Timer — APK Download Website

Static, GitHub Pages-ready website for downloading the **Question Timer** Android APK.

## Structure

- `index.html` — Landing page (Hero, Features, Screenshots, Download, About, Footer)
- `privacy.html` — Offline-first privacy policy
- `version.json` — Centralized version, APK filename, file size, min Android version, and release date
- `css/styles.css` — Responsive light/dark theme styling
- `js/main.js` — Theme switcher and `version.json` hydration
- `downloads/question-timer-v1.0.1.apk` — Release Android APK
- `.nojekyll` & `_config.yml` — GitHub Pages configuration

## Updating for Future Releases

1. Place the new versioned APK inside `downloads/` (e.g., `downloads/question-timer-v1.1.0.apk`).
2. Update `version.json` with the new `version`, `versionCode`, `apkFileName`, `apkUrl`, `apkSize`, and `releaseDate`.
3. Update fallback attributes in `index.html` if desired.

## Deploying to GitHub Pages

1. Open your repository on GitHub (`https://github.com/Kunal18sm/QuestionTimer`).
2. Go to **Settings → Pages**.
3. Under **Build and deployment → Source**, choose **GitHub Actions** (this repository already includes [`.github/workflows/pages.yml`](../.github/workflows/pages.yml) configured to publish `./website` automatically on push to `main`).
4. Trigger or wait for the workflow to finish, then open `https://kunal18sm.github.io/QuestionTimer/`. All asset and APK paths are relative (`./`), so subpath hosting works out of the box.
