package com.proyecto.petpulseia.data.ai

import com.proyecto.petpulseia.ui.main.SuggestionContent
import java.util.Locale

/**
 * Detecta cuando el modelo inventa raza genérica (criollo/mestizo) pese a un perfil con raza concreta.
 */
object AiBreedGuard {

    fun declaredBreedIsGeneric(declaredBreed: String): Boolean {
        val b = declaredBreed.lowercase(Locale.getDefault()).trim()
        if (b.isBlank() || b == "otra" || b.contains("otra raza")) return true
        return listOf("criollo", "mestizo", "metizo", "mezcla", "cruce", "sin raza", "mestizos", "criollos")
            .any { b.contains(it) }
    }

    fun responseImpliesWrongGenericBreed(combinedText: String, declaredBreed: String): Boolean {
        if (declaredBreedIsGeneric(declaredBreed)) return false
        val t = combinedText.lowercase(Locale.getDefault())
        val genericMentions = listOf(
            "criollo",
            "criollos",
            "mestizo",
            "mestizos",
            "metizo",
            "metizos",
            "sin raza",
            "perro mestizo",
            "gato mestizo",
            "perro criollo",
            "gato criollo",
        )
        return genericMentions.any { t.contains(it) }
    }

    fun quickSuggestionLooksWrongBreed(content: SuggestionContent, declaredBreed: String): Boolean {
        val parts = buildList {
            add(content.title)
            add(content.description)
            addAll(content.recommendations)
            addAll(content.warnings)
            content.funFact?.let { add(it) }
        }
        return responseImpliesWrongGenericBreed(parts.joinToString("\n"), declaredBreed)
    }
}
