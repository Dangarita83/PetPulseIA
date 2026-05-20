package com.proyecto.petpulseia.ui.main

data class SymptomOption(
    val id: String,
    val label: String,
    val emoji: String,
    val questions: List<String>
)

object SymptomGuide {
    val options = listOf(
        SymptomOption(
            "vomit",
            "Vómito",
            "🤢",
            listOf(
                "¿Cuántas veces vomitó en las últimas 24 h?",
                "¿El vómito tiene sangre o es amarillo/verde?",
                "¿Sigue tomando agua?"
            )
        ),
        SymptomOption(
            "diarrhea",
            "Diarrea",
            "💩",
            listOf(
                "¿Cuántas deposiciones líquidas hoy?",
                "¿Hay sangre o mucosidad?",
                "¿Come algo o rechaza todo?"
            )
        ),
        SymptomOption(
            "limp",
            "Cojera",
            "🦴",
            listOf(
                "¿Qué pata parece afectada?",
                "¿Empezó después de paseo o salto?",
                "¿Apoya la pata al caminar?"
            )
        ),
        SymptomOption(
            "appetite",
            "Sin apetito",
            "🍽️",
            listOf(
                "¿Cuántas comidas ha rechazado?",
                "¿Bebe agua con normalidad?",
                "¿Está decaído o solo no come?"
            )
        ),
        SymptomOption(
            "itch",
            "Picazón / rascado",
            "🐾",
            listOf(
                "¿Dónde se rasca más (orejas, patas, lomo)?",
                "¿Ves enrojecimiento o pérdida de pelo?",
                "¿Es estacional o empezó de repente?"
            )
        ),
        SymptomOption(
            "breathing",
            "Dificultad respiratoria",
            "😮‍💨",
            listOf(
                "¿Jadea en reposo o solo al moverse?",
                "¿Color de encías normal (rosadas)?",
                "¿Tos o sonidos al respirar?"
            )
        )
    )

    fun buildTriageMessage(
        petName: String,
        symptom: SymptomOption,
        answers: List<String>
    ): String {
        val qa = symptom.questions.zip(answers).joinToString("\n") { (q, a) ->
            "- $q → ${a.ifBlank { "no indicado" }}"
        }
        return """
            Triaje guiado para $petName — síntoma: ${symptom.label}
            $qa
            Por favor evalúa urgencia y qué hacer en casa.
        """.trimIndent()
    }
}
