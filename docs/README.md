# Stock YuI Studio — iPhone PWA

Mobile-first Safari edition. The app runs client-side; photo selection, preview, basic corrections, metadata and exports happen in the browser.

## Test on iPhone
1. Publish the `docs/` folder with GitHub Pages (Settings → Pages → Deploy from a branch → `feat/stockyui-iphone-pwa` → `/docs`).
2. Open the published HTTPS URL in Safari.
3. Tap Share → Add to Home Screen.

## Current MVP
- Photo selection from the device.
- Basic technical checks (dimensions, megapixels, file size).
- Brightness, contrast, saturation, warmth and crop preview/export.
- Local chroma-key removal for a selected uniform background color, with tolerance and edge softness controls. This is not AI object segmentation.
- Stock metadata editor and CSV export.
- JPEG and PNG export; transparent background requires PNG.
- iOS share-sheet handoff when supported.
- Idea generator and shooting checklist.
- PWA manifest and offline app-shell caching.

## Replaced Android-only features
- GIMP desktop processing → built-in browser Canvas editor.
- PC bridge → removed; processing runs on the iPhone.
- SFTP upload → local file export and iOS share sheet.

## Not included yet
AI background segmentation for arbitrary objects, embedded IPTC/EXIF writing, cloud upload, and full-resolution non-destructive editing. The quality report is heuristic and is not a stock-agency acceptance guarantee.

All processing is local in the browser; photos are not uploaded to a server by this app.
