# Deploying `crosslinedarts.co.uk`

Everything in this `/website` folder is pure static HTML/CSS/JS — no build step or server required.

## Included Files
- `index.html` — Main landing page with direct Android APK download, interactive 10-line Crossline dartboard demo, features, Free vs. Pro vs. Pub Team 10-Pack comparison, and Pub Team code join bar.
- `styles.css` — Shared championship-pub dark theme stylesheet.
- `privacy.html` — Google Play Store required Privacy Policy (`https://crosslinedarts.co.uk/privacy.html`).
- `pub-team/index.html` — Pub Team 10-Pack invite deep-link landing page (`https://crosslinedarts.co.uk/pub-team?code=PUBXXXXX`).
- `downloads/CrosslineDarts.apk` — Drop your exported Android APK here so the website's **Download Android APK** buttons work directly.
- `_headers` — Netlify response headers so `.apk` files download cleanly on Android and `assetlinks.json` serves as `application/json`.
- `.well-known/assetlinks.json` — Android App Links verification file so invite links open directly into Crossline Darts.

## Before Uploading to Netlify
1. **Add your APK file** (so direct downloads work immediately):
   - Export your APK from AI Studio's **Settings** menu (or copy `app/build/outputs/apk/debug/app-debug.apk` from your project ZIP for testing).
   - Rename it to **`CrosslineDarts.apk`** and place it inside **`website/downloads/CrosslineDarts.apk`**.
2. **Optional (once on Google Play):** Open `.well-known/assetlinks.json` and replace `REPLACE_WITH_YOUR_PLAY_APP_SIGNING_SHA256_FINGERPRINT` with your **App signing key certificate SHA-256 fingerprint** from Google Play Console (*Setup → App signing*).

## Fast Free Hosting (Netlify Drop + Squarespace Domain)
1. Go to [app.netlify.com/drop](https://app.netlify.com/drop) and drag-and-drop this `website/` folder.
2. In Netlify → **Domain management** → **Add a domain** → enter `crosslinedarts.co.uk`.
3. In **Squarespace Domains** (`domains.squarespace.com` → `crosslinedarts.co.uk` → **DNS Settings**):
   - Add an **A** record: Host `@` → Data `75.2.60.5`
   - Add a **CNAME** record: Host `www` → Data `your-site-name.netlify.app`
4. In **Google Play Console**, set:
   - **Privacy Policy URL:** `https://crosslinedarts.co.uk/privacy.html`
   - **Website URL:** `https://crosslinedarts.co.uk`
