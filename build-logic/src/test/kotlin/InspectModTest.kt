import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream

class InspectModTest {
    @TempDir lateinit var output: File

    private fun scan(name: String): String {
        val jar = output.resolve("fixture.jar")
        JarOutputStream(jar.outputStream()).use { out ->
            val path = "fixtures/$name.class"
            out.putNextEntry(JarEntry(path))
            requireNotNull(javaClass.getResourceAsStream("/$path")).use { it.copyTo(out) }
        }
        inspectMod(ModInput(jar, "fixture", "1"), output, null, null) { fail<Unit>(it) }
        return output.resolve("report.txt").readText()
    }

    @Test
    fun draftsOnlyObservedFallbacksWithoutLoadingTargetClasses() {
        val report = scan("Refresh")
        assertTrue(report.contains("[network hint]"))
        val patches = readYaml(output.resolve("fixture.yaml")).path("patches").associateBy {
            it.path("match").path("method").asString()
        }
        assertEquals(setOf("<clinit>", "profile", "types"), patches.keys)
        val refresh = patches.getValue("<clinit>")
        assertEquals("SKIP_STATIC_REFRESH", refresh.path("action").asString())
        assertEquals("SITES", refresh.at("/classMatch/fields/0/name").asString())
        assertEquals(listOf("of", "get", "body"), refresh.at("/match/contains").asSequence().map { it.path("name").asString() }.toList())
        val profile = patches.getValue("profile").at("/action/value")
        assertEquals("ARGUMENT", profile.path("preset").asString())
        assertEquals(1, profile.path("index").asInt())
        val types = patches.getValue("types").at("/action/value")
        assertEquals("EMPTY_ENUM_SET", types.path("preset").asString())
        assertEquals("java/lang/Thread\$State", types.path("enumType").asString())
    }

    @Test
    fun reportsAmbiguousOrStatefulMethodsInsteadOfDraftingNullOrEarlyReturns() {
        val report = scan("Changed")
        assertFalse(output.resolve("fixture.yaml").exists())
        assertEquals(6, report.lineSequence().count { it.contains("Not drafted:") })
        for (reason in listOf("SKIP_STATIC_REFRESH", "ARGUMENT", "field writes", "EMPTY_ENUM_SET")) {
            assertTrue(report.contains(reason), report)
        }
    }
}
