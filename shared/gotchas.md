# Gotchas

Short notes on non-obvious issues. Each entry lists what breaks, why, where it is handled/tested, and when it can be removed.

## Localization

- **Indonesian (and Hebrew/Yiddish) on Android <= 14:** `java.util.Locale.getLanguage()` returns legacy ISO 639-1 codes (`in`/`iw`/`ji`) on API 24–34, while Android 15+ returns modern codes (`id`/`he`/`yi`). Compose Multiplatform 1.13.0 matches `LanguageQualifier` by exact string equality (`CMP-4197` / `CMP-6614`), so `values-id/` strings silently fall back to English on Android <= 14.
  - Handled by `buildSrc/src/main/kotlin/compose-locale-aliases.gradle.kts` (mirrors compiled `.cvr` files under `values-in`/`iw`/`ji` at build time) and guarded by `IndonesianLocaleResourcesTest`.
  - Remove when `minSdk >= 35`, or once Compose Multiplatform normalizes legacy codes upstream and `IndonesianLocaleResourcesTest` passes without the plugin.

- **Chinese alias language codes in `quranapp.db`:** `surah_localizations` uses `zh`, `zh-CN`, and `zh-TW`, whereas `surah_search_aliases` / `surah_search_aliases_fts` use `zh-Hans` and `zh-Hant`. Keep both conventions in mind when querying or regenerating database tables.

- **Native Android strings for Indonesian:** `shared/src/androidMain/res/values-in/strings.xml` holds native widget/search strings under legacy `values-in`. Android's native `AssetManager` resolves it for both `in` and `id`.
