# ROKHOU CINEMA

Native Android application built with Kotlin, Jetpack Compose, and Material Design 3 — ported from the imported `rokhou-cinema` web/Capacitor repository.

## Features
- **Nocturnal Cinema Design**: Matte obsidian surfaces (`#08090D`), spotlight gold accents (`#E8B44A`), crimson live indicators (`#B93A3A`), with locally bundled `Tajawal` and `IBM Plex Sans Arabic` typography.
- **Multilingual & RTL**: Default Arabic (RTL) with instant switching to French (LTR) and English (LTR).
- **Screens**: Splash, Home (rotating cinematic hero & continue watching), Live TV (52 channels, 14 countries, 8 bouquets, favorites, parental PIN lock), Films (12 films with detail sheets), Series (8 series with seasons & episodes), Sport (live & upcoming matches), Kids, Subscriptions (Xtream Codes / M3U / M3U8 / Stalker CRUD + ZXing QR pairing), Settings, and About.
- **Media3 ExoPlayer**: Plays live IPTV streams when an active subscription URL is configured, with an animated cinema preview fallback.
- **Local Persistence**: Saved via Jetpack DataStore Preferences and `kotlinx.serialization`.