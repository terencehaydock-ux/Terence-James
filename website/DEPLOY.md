# Deploying `crosslinedarts.co.uk`

Everything in this `/website` folder is pure static HTML/CSS/JS — no build step or server required.

## Included Files
- `index.html` — Main landing page with interactive 10-line Crossline dartboard demo, features, Free vs. Pro vs. Pub Team 10-Pack comparison, and Pub Team code join bar.
- `styles.css` — Shared championship-pub dark theme stylesheet.
- `privacy.html` — Google Play Store required Privacy Policy (`https://crosslinedarts.co.uk/privacy.html`).
- `pub-team/index.html` — Pub Team 10-Pack invite deep-link landing page (`https://crosslinedarts.co.uk/pub-team?code=PUBXXXXX`).
- `.well-known/assetlinks.json` — Android App Links verification file so invite links open directly into Crossline Darts.

## Fast Free Hosting (Recommended: Cloudflare Pages or Netlify)
1. **Before uploading**, open `.well-known/assetlinks.json` and replace `REPLACE_WITH_YOUR_PLAY_APP_SIGNING_SHA256_FINGERPRINT` with your **App signing key certificate SHA-256 fingerprint** from Google Play Console (*Setup → App signing*).
2. **Option A — Netlify Drop (fastest, 60 seconds):**
   - Go to [app.netlify.com/drop](https://app.netlify.com/drop) and drag-and-drop this `website/` folder.
   - Connect your custom domain `crosslinedarts.co.uk` in Site Settings → Domain management (free HTTPS included).
3. **Option B — Cloudflare Pages (free, unlimited bandwidth):**
   - Push this repo to GitHub, create a Cloudflare Pages project, set the **Build output directory** to `website` (no build command needed), and attach `crosslinedarts.co.uk`.
4. **Google Play Console:**
   - Set your app's **Privacy Policy URL** to `https://crosslinedarts.co.uk/privacy.html`.
   - Set your app's **Website URL** to `https://crosslinedarts.co.uk`.
