package com.example

import com.example.engine.CombatEngine
import org.junit.Assert.assertFalse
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
}
