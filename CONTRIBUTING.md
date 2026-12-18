# Contributing to QuranApp

Thank you for considering contributing to QuranApp! May Allah reward you for any beneficial contribution. We welcome contributions of all kinds:

- Quran translations and tafsirs
- App interface translations
- Recitations and translation audio
- Bug reports and verse/translation error reports
- Feature requests
- Code contributions
- Documentation improvements
- Design suggestions

## Before You Start

- **Codebase**: QuranApp uses Kotlin and Compose Multiplatform across `shared/` and `androidApp/`. All code contributions must be written in Kotlin.
- **Code Style**: Follow the [Kotlin Coding Conventions](https://kotlinlang.org/docs/coding-conventions.html) and the [Android Kotlin Style Guide](https://developer.android.com/kotlin/style-guide).
- **Performance**: Keep changes lightweight and mindful of memory and frame times on low-end devices.

## Getting Started (Code)

1. Fork the repository and clone it locally.
2. Open the project in Android Studio with the Android SDK configured.
3. Create a new branch for your changes.
4. Make your changes and run relevant tests (for example, `./gradlew :shared:testAndroidHostTest`) to verify nothing is broken.
5. Commit your changes with clear, descriptive messages.
6. Push to your fork and open a pull request explaining what changed and why.

## Quran Translations

Quran translations use a UTF-8 JSON format found in [inventory/translations](/inventory/translations). Full schema, validation rules, and escaping details are documented in [Import a custom translation](/docs/custom-translation/README.md).

Key points when preparing a translation:

1. **Valid JSON & Escaping**: Escape quotes (`\"`) and backslashes (`\\`) in JSON strings, and escape literal `&` (`&amp;`) or `<` (`&lt;`) in text.
2. **Footnotes**: Mark footnote references in verse text using `<fn index="[index]">[display_text]</fn>` (no `id` attribute is needed).
   - `[index]` is a positive integer, unique within that verse, matching the corresponding entry in the verse's `footnotes` array.
   - Example: `<fn index="1">1</fn>` links to footnote `1` of that verse.
3. **Verse References**: Mark cross-references using `<reference chapter="[chapter_no]" verses="[verses]">[display_text]</reference>` (`verses` is optional):
   - Single verse: `<reference chapter="1" verses="1">1:1</reference>`
   - Verse range: `<reference chapter="1" verses="1-5">1:1-5</reference>`
   - Multiple verses: `<reference chapter="2" verses="1,5,29">2:1,5,29</reference>`
   - Mixed forms are also supported (e.g. `12,15,18-20`).

## Custom Translations & Tafsirs

You can import your own translation or tafsir JSON files directly into the app (useful for personal use or testing before contributing). Enable **Developer mode** in **Settings → Advanced settings**, then import from **Settings → Translations** or **Settings → Tafsirs**:

- [Import a custom translation](/docs/custom-translation/README.md)
- [Import a custom tafsir](/docs/custom-tafsir/README.md)

## Recitations

To suggest or contribute a new Quran recitation or translation audio track, please [open a GitHub issue](https://github.com/AlfaazPlus/QuranApp/issues/new/choose) (or submit a pull request) with free, reliable audio source URLs and metadata matching:

- [available_recitations_info_v2.json](/inventory/recitations/available_recitations_info_v2.json) for Quran recitations
- [available_recitation_translations_info_v2.json](/inventory/recitations/available_recitation_translations_info_v2.json) for translation audio tracks

## App Translations

App interface translations are hosted on Weblate. You can improve existing translations or request a new language at [Weblate](https://hosted.weblate.org/projects/QuranApp/#languages).

<a href="https://hosted.weblate.org/projects/QuranApp/#languages">
<img src="https://hosted.weblate.org/widgets/QuranApp/-/horizontal-auto.svg" alt="Translation status" />
</a>

## Reporting Issues

Use the [GitHub issue templates](https://github.com/AlfaazPlus/QuranApp/issues/new/choose) to report bugs, flag verse or translation errors, request features, or ask questions.

## Community

Join the discussion on [Discord](https://discord.com/invite/vtutnwzxRb), [Matrix](https://matrix.to/#/#quranapp:matrix.org), or [Telegram](https://t.me/thequranapp).
