import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

/** Shared SDK levels. See the technical plan, section 3. */
internal object Sdk {
    const val COMPILE = 37
    /** Compose 1.13 requires compileSdk 37.1 or later. */
    const val COMPILE_MINOR = 1
    const val TARGET = 36
    const val MIN = 26
}
