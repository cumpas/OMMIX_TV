# OMMIX_TV – Android source project

## Included in this first build
- Android TV / Android launcher entry point
- OMMIX_TV home navigation: Live TV, Movies, Series, Platforms, Favorites
- M3U parser and HLS playback using AndroidX Media3
- Turkey playlist configured as a sample public playlist
- Channel search, basic group filtering, favorites
- Platform launch attempts for TV+, Exxen, HBO Max, Prime Video, S Sport, Tivibu, beIN SPORTS and DAZN
- Opens the service website if the Android app package is not installed

## Build
1. Install Android Studio (current stable) and Android SDK 35.
2. Install JDK 17.
3. Open this folder in Android Studio.
4. Let Gradle sync complete.
5. Select the `app` run configuration and build/run on an Android TV device or emulator.

## Important implementation status
This is a runnable foundation, not a finished commercial product.
- The configured M3U playlist is a sample public source. Replace it with your own authorized M3U/M3U8 sources.
- Service package identifiers can vary by device/region. Verify and update them for the target devices.
- The app currently launches installed platform apps or their websites. Native in-app playback for subscription services requires each provider's supported integration interface, authentication flow, DRM configuration and test credentials.
- Movies and Series pages are currently UI/catalog placeholders. Connect a licensed metadata/content API and authorized playback sources to populate them.
- Electronic programme guide (EPG), poster/logo downloading, user profiles, parental controls, multi-device sync and backend administration are not included yet.
- Some public M3U entries may be offline, geo-restricted, or not licensed for your territory. Use sources you are authorized to distribute.
