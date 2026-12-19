# Stock YuI Studio — iPhone PWA

Mobile-first Safari edition. The app runs client-side; image selection, preview, basic corrections, metadata and exports happen in the browser.

## Test on iPhone
1. Publish the `docs/` folder with GitHub Pages (Settings → Pages → Deploy from a branch → `feat/stockyui-iphone-pwa` → `/docs`).
2. Open the published HTTPS URL in Safari.
3. Tap Share → Add to Home Screen.

## Current MVP
- Photo selection from the device.
- Basic technical checks (dimensions, megapixels, file size).
- Brightness, contrast, saturation, warmth and crop preview/export.
- Stock metadata editor and CSV export.
- Idea generator and shooting checklist.
- PWA manifest and offline app-shell caching.

## Not included yet
Native ONNX background removal, GIMP desktop bridge, direct SFTP upload, embedded IPTC/EXIF writing, and full-resolution non-destructive editing. The quality report is heuristic and is not a stock-agency acceptance guarantee.

All processing is local in the browser; files are not uploaded to a server by this app.
