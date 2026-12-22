# Satr (سطر) v2

Bangla, English and Arabic typing with paged A4/A5/Letter layout, formatting and PDF export.

## APK (GitHub Actions)
1. Upload all files in this folder to a GitHub repo (branch `main`).
2. Open **Actions → Build APK**. It runs automatically on push.
3. Download the `satr-debug-apk` artifact, which contains `app-debug.apk`.
4. On the phone, allow "Install unknown apps" and install the APK.

## Local development
`npm install` then `npx cap add android && npx cap sync android` (after copying the files from `node_modules` into `www/vendor`, as the workflow does).

## Security
- Content Security Policy blocks inline scripts and all network requests.
- Saved and pasted content is sanitised to a small allowlist of tags and styles.
- Font files are checked by signature and size before loading.
- PDF is created locally; nothing leaves the device.
