package app.upnghub.core.data

/**
 * Build-time settings the app module provides through Hilt.
 *
 * @param baseUrl folder that holds the hosted manifest.json. Blank disables network sync,
 *   and the app runs on its bundled seed content only.
 * @param appVersionCode used to skip bundles that need a newer app (manifest minAppVersion).
 */
data class ContentConfig(
    val baseUrl: String,
    val appVersionCode: Int,
) {
    val syncEnabled: Boolean get() = baseUrl.isNotBlank()
}
