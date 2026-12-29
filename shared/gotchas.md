# Gotchas

Short notes on non-obvious issues. Each entry lists what breaks, why, where it is handled/tested, and when it can be removed.

## Localization

- **Indonesian (and Hebrew/Yiddish) on Android <= 14:** `java.util.Locale.getLanguage()` returns legacy ISO 639-1 codes (`in`/`iw`/`ji`) on API 24–34, while Android 15+ returns modern codes (`id`/`he`/`yi`). Compose Multiplatform 1.13.0 matches `LanguageQualifier` by exact string equality (`CMP-4197` / `CMP-6614`), so `values-id/` strings silently fall back to English on Android <= 14.
  - Handled by `buildSrc/src/main/kotlin/compose-locale-aliases.gradle.kts` (applied through `quranapp.shared`; mirrors compiled `.cvr` files under `values-in`/`iw`/`ji` at build time) and guarded by `IndonesianLocaleResourcesTest`.
  - Remove when `minSdk >= 35`, or once Compose Multiplatform normalizes legacy codes upstream and `IndonesianLocaleResourcesTest` passes without the plugin.

- **Chinese alias language codes in `quranapp.db`:** `surah_localizations` uses `zh`, `zh-CN`, and `zh-TW`, whereas `surah_search_aliases` / `surah_search_aliases_fts` use `zh-Hans` and `zh-Hant`. Keep both conventions in mind when querying or regenerating database tables.

- **Native Android strings for Indonesian:** `shared/src/androidMain/res/values-in/strings.xml` holds native widget/search strings under legacy `values-in`. Android's native `AssetManager` resolves it for both `in` and `id`.

## Release obfuscation

Play Store builds use the `play` build type (`bundlePlay` / `assemblePlay`) and R8 obfuscation. GitHub/IzzyOnDroid `release` keeps `-dontobfuscate` in `androidApp/proguard-rules-reproducible.pro` because obfuscated rebuilds were not byte-identical. On `play`, anything looked up by original name, persisted as a name, or decoded from JSON/Room/WorkManager can break unless it is kept or encoded with a stable `@SerialName`. Rules live in `androidApp/proguard-rules.pro` and `shared/consumer-rules.pro`. Upload `mapping.txt` to retrace Play crashes.

- **kotlinx.serialization:** R8 full mode can strip `@Serializable` / `@SerialName` and serializer metadata. Keep `RuntimeVisibleAnnotations`, `InnerClasses`, and `Signature`. Prefer `@SerialName` on persisted JSON fields, sealed subclasses, and enum entries (`ReaderChapterIndexFilters`, `PlayerInterationSource` still use raw names). kotlinx.serialization ships consumer rules for generated serializers.
- **Enum names:** Room converters, `valueOf`, and some JSON use enum constant names (`RevelationType`, `RecitationAudioKind`). Keep enum fields in `proguard-rules.pro`.
- **Class names at runtime:** `TaskWorker` implementations are created with `Class.forName` from WorkManager input; keep them in `consumer-rules.pro`. Activities, services, and receivers used by `setClassName` stay because they are in the manifest. Do not hardcode other class names.
- **Coroutines:** keep `kotlin.coroutines.Continuation` with `allowobfuscation` so suspend type arguments survive R8 full mode.
- **R8 rebuild drift:** R8 9.5 can type the same synthetic helper as `Object` in one rebuild and `AutoCloseable` in another, which changes `classes.dex` and `baseline.prof`. Keep `android.r8.threadPoolSize=1` and the deterministic R8 JVM flags in `gradle.properties` (`com.android.tools.r8.deterministicdebugging`, `-XX:hashCode=3`).

## Edge-to-edge bottom chrome

- **Mini player vs system navigation bar:** `RecitationPlayerSheet` lifts the collapsed player by `collapsedBottomInset` (bottom tabs or other chrome) and by any remaining navigation-bar inset. The leftover system-bar gap is a black cover, so list content cannot show through the gesture area. Keep the mini player itself above that cover: extending the dismissible player into the gesture inset makes a downward swipe hide it. Pass only the visible chrome height. Main tabs keep a background scrim on the navigation bar so content stays covered when the tab bar hides and the player is closed.
  - Handled in `RecitationPlayerSheet`, `MainScreen`, `ReaderScreen`, and `ReferenceScreen`.

## Resources

- **`composeResources` strings are not Android-escaped:** Compose Multiplatform only unescapes `\n`, `\t`, `\uXXXX`, and `\\`; anything else (`\'`, `\"`, `\?`, `\@`) renders with a literal backslash, and quote-wrapping is kept verbatim. Write `'`, `"`, `?`, `@` plainly in `shared/src/commonMain/composeResources/**/strings.xml` (only XML escapes like `&amp;`/`&lt;` are needed). Native `shared/src/androidMain/res/` strings still need Android escaping, so don't copy strings between the two without converting.

- **Catalog and verse copy live in `i18n/`:** edit `i18n/catalog/{lang}.json` and `i18n/verses/{collection}/{lang}.json`. Domains, inventory catalogs, and language aliases are declared in `i18n/config.json`. Add a language by adding `{lang}.json` files. Add a verse collection by adding `i18n/verses/{collection}/`. `assembleI18n` writes inventory `translations` maps, which installed apps fetch from `master`, and generates asset `lang_*.json` files under `shared/build/generated/`. `prepareI18nResources` packs those files with the rest of `composeResources`. Do not hand-edit the generated files.

- **Packaged `available_fonts_info.json` is generated:** edit catalog metadata in `inventory/fonts/available_fonts_info.json` and display names in `i18n/catalog`. The APK copy is overwritten by `syncPackagedFontsCatalog` after `assembleI18n`.

- **jsDelivr `@master` can serve a stale script pack:** atlas zips on `ghraw://.../master/...` may still be the previous file after the inventory repo is updated. A pack without `ayah_words.tsv` / `mushaf_map.tsv` must fail download so another mirror can be tried. Handled in `AtlasDownloadWorker` via `downloadTo(..., validate)`. Remove when inventory URLs are pinned to a commit or content hash.

## `quranapp.db`

- **Do not replace the on-disk `quranapp` database before copying legacy script tables:** existing users still have `ayah_words` / `mushaf_map` there. `ScriptLegacyCopy` must run first; a failed copy must leave the old file in place. IndoPak with a blank variant used the 16-line map.

- **`surah_search_aliases` needs the Room index name:** a table-level `UNIQUE (surah_no, lang_code, alias)` is not enough. The bundled DB must also contain `index_surah_search_aliases_surah_no_lang_code_alias`, or Room crashes on open with `Pre-packaged database has an invalid schema`.

## Cold-start DataStore reads

- **Non-Activity entry points must await `DataStoreManager`:** `QuranApp.onCreate()` calls `DataStoreManager.initAsync()`, and `DataStoreManager.read()` returns default values until the first load finishes. `BaseActivity` awaits it for UI, but background entry points (WorkManager workers, Glance widgets) bypass `BaseActivity` and will silently read defaults (e.g., `votd_reminder_enabled = false`, wrong theme/script, or regenerating VOTD).
  - Handled by `DataStoreManager.awaitLoadedAsync()` in `AndroidTaskWorkerAdapter.doWork()`, `VotdGlanceWidget.provideGlance()`, and `RecitationPlayerGlanceWidget.provideGlance()`. Use `DataStoreManager.readFirst()` or call `awaitLoadedAsync()` in any new cold-start entry point.
