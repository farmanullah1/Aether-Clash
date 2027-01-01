# Aether Clash APK

The debug build (`Aether-Clash-debug.apk`, ~49 MB) is placed in this folder inside the build container, and `.gitignore` skips `*.apk` so large binaries don't block GitHub pushes or project exports.

Because the AI Studio web file explorer does not display or persist large binary `.apk` files across container restarts, you can always download a working APK via:

1. **AI Studio Settings Menu** — generate/download the APK or AAB directly.
2. **GitHub Actions** — after pushing to GitHub, open the **Actions** tab, select the latest **Android CI** run, and download the `aether-clash-debug-apk` artifact.
