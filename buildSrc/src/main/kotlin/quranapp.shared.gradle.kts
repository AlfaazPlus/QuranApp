// Project-owned build steps for the :shared module.
// Apply this plugin from shared/build.gradle.kts and add new shared plugins here.
plugins {
    // Mirrors values-id/he/yi .cvr files to legacy in/iw/ji for Android <= 14 (CMP-4197 / CMP-6614).
    id("compose-locale-aliases")
    // Copies inventory/fonts/available_fonts_info.json into compose resources and sets prebuilt
    // from packaged atlas zips.
    id("packaged-fonts-catalog")
}
