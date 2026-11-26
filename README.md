# ArtDrop Auto Claim — Dual Mode

Android WebView starter app for AdBidCoin with two selectable modes:

- **SEMI AUTO:** scans the visible page for Art Drop codes in banner/image text using on-device ML Kit OCR, then fills the code field. The user handles the remaining steps.
- **FULL AUTO:** monitors the visible WebView viewport repeatedly, automatically copies a newly detected code and fills the code field.

Both modes intentionally stop before Cloudflare verification, Phantom wallet connection/signature, and pressing Claim USDC. Those steps require the user. The app never requests or stores a seed phrase/private key and does not bypass anti-bot controls.

## Build with GitHub Actions
1. Create a GitHub repository.
2. Upload the contents of this folder to its root.
3. Open **Actions** and run **Build Android APK** (or push to `main`).
4. Download the `ArtDropAutoClaim-debug` artifact.

## Notes
- OCR scans only the currently rendered WebView viewport; scroll banners into view.
- No official AdBidCoin API/endpoint has been verified. This starter uses visible-page OCR, not private server monitoring.
- Website markup changes may require adjusting the claim input selector.
