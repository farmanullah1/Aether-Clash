package com.example

import com.example.engine.CombatEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CombatArchitectureBoundaryTest {

    @Test
    fun combatEngineHasNoAndroidOrAndroidxReflectiveDependencies() {
        val clazz = CombatEngine::class.java
        val referencedTypes = buildList {
            clazz.declaredFields.forEach { add(it.type.name) }
            clazz.declaredConstructors.forEach { ctor ->
                ctor.parameterTypes.forEach { add(it.name) }
            }
            clazz.declaredMethods.forEach { method ->
                add(method.returnType.name)
                method.parameterTypes.forEach { add(it.name) }
            }
        }

        referencedTypes.forEach { typeName ->
            assertFalse(
                "CombatEngine must remain pure Kotlin/JVM without Android SDK type: $typeName",
                typeName.startsWith("android.") || typeName.startsWith("androidx.")
            )
        }
    }

    @Test
    fun combatEngineSourceHasNoAndroidImports() {
        val candidates = listOf(
            File("src/main/java/com/example/engine/CombatEngine.kt"),
            File("app/src/main/java/com/example/engine/CombatEngine.kt")
        )
        val sourceFile = candidates.firstOrNull { it.exists() }
        if (sourceFile != null) {
            val importLines = sourceFile.readLines().filter { it.trimStart().startsWith("import ") }
            importLines.forEach { line ->
                assertFalse(
                    "CombatEngine.kt must not import Android framework packages: $line",
                    line.contains("import android.") || line.contains("import androidx.")
                )
            }
        }
    }

    @Test
    fun engineAndModelPackagesHaveNoAndroidOrAndroidxImports() {
        val baseDir = listOf(
            File("src/main/java/com/example"),
            File("app/src/main/java/com/example")
        ).firstOrNull { it.isDirectory }
            ?: error("Could not locate com.example main source root")

        val ktFiles = listOf("engine", "model")
            .map { File(baseDir, it) }
            .flatMap { dir ->
                dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
            }
            .sortedBy { it.path }

        assertTrue("Expected Kotlin source files under engine/ and model/", ktFiles.isNotEmpty())

        ktFiles.forEach { file ->
            file.readLines()
                .map { it.trimStart() }
                .filter { it.startsWith("import ") }
                .forEach { line ->
                    assertFalse(
                        "${file.path} must remain pure Kotlin/JVM without Android imports: $line",
                        line.startsWith("import android.") || line.startsWith("import androidx.")
                    )
                }
        }
    }
}

