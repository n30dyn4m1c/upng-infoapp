package app.upnghub.core.network

/**
 * Decides which collections must be downloaded: those whose hash differs from the one stored
 * on the device, or that the device has never stored. Unknown collection names are ignored
 * so that older app versions keep working when a newer bundle adds collections.
 */
fun changedCollections(
    manifest: ManifestDto,
    storedHashes: Map<String, String>,
): List<String> = Collections.ALL.filter { name ->
    val ref = manifest.collections[name] ?: return@filter false
    storedHashes[name] != ref.hash
}

/** Whether this app build can apply the bundle at all. */
fun ManifestDto.isCompatible(appVersionCode: Int): Boolean =
    schemaVersion == SUPPORTED_SCHEMA_VERSION && appVersionCode >= minAppVersion
