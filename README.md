# File Manager Pro

Dark glassmorphism Android file manager (Kotlin, Jetpack Compose, Material 3, MVVM).
Built in parts; all five parts are now in this repo (Foundation, Files, Recycle Bin + Search, Apps + Storage Analyzer, Tools + viewers).

## Build the APK (no Android Studio needed)
1. Create a new GitHub repository and upload everything in this folder (keep the `.github` folder).
2. Open the repo's **Actions** tab. The workflow "Build File Manager Pro APK" runs on every push
   (or press **Run workflow**).
3. When it finishes, open the run and download **FileManagerPro-debug-apk** from *Artifacts*.
   Unzip it and install `app-debug.apk`.
4. If a build fails, open the failed step in the run log; a `build-reports` artifact is also uploaded.

## Parts
1. Foundation (this one): Gradle, workflow, theme, navigation, permissions, settings, home storage ring, developer page
2. Files: browser, categories, file operations, favourites (done)
3. Recycle Bin + global search (done)
4. App Manager + Storage Analyzer + cleanup tools (done)
5. ZIP tools, hash checker, viewers, sharing, Home shortcuts (done)


## What is new in 1.5.0
- Light, Dark and Gradient themes (custom gradient and accent colors)
- Files home with storage volumes (Internal, SD card, OTG), categories, Android/data access, Vault
- Per-folder sort order and view mode; actions (copy, cut, delete, share) at the bottom
- PDF pinch zoom, video gestures (seek, brightness, volume boost up to 200%), audio seek fix
- Set as wallpaper (home, lock or both) with preview, text editor, APK backup, batch rename, junk cleaner
- Tap a storage category in the analyzer to see its files; search on every list screen
- Crash reports saved in Settings > Privacy and data > Last crash report
