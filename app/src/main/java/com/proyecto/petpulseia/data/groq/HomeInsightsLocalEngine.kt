package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.DailyLog
import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.ai.HomeInsightsContent

object HomeInsightsLocalEngine {

    fun build(
        pet: PetProfile,
        ownerName: String,
        weekLogs: List<DailyLog>
    ): HomeInsightsContent {
        val breed = pet.breed.lowercase()
        val funFacts = listOf(
            "Los perros tienen un órgano olfativo hasta 40 veces más grande que el de los humanos: por eso los paseos de olfateo los cansan mentalmente.",
            "Los gatos pasan entre 12 y 16 horas al día durmiendo; no es flojera, es estrategia de cazadores.",
            "El hocico frío de tu mascota no siempre indica salud: lo importante es que esté húmedo y sin grietas dolorosas.",
            "Rotar 2-3 juguetes cada semana mantiene el interés como si fueran nuevos (efecto 'juguete de Navidad')."
        )
        val tryIdeas = listOf(
            "Esconde premios en una toalla enrollada para un 'treasure hunt' casero de 10 minutos.",
            "Prueba un paseo de olfateo sin prisa: deja que ${pet.name} elija la ruta.",
            "Graba sonidos de pájaros en el celular y reprodúcelos durante un juego de búsqueda en casa.",
            "Congela caldo bajo en sal sin cebolla en cubitos: snack refrescante para días templados.",
            "Enseña un truco nuevo ('choca esos cinco' o 'gira') con 5 minutos de premios."
        )

        val breedTip = when {
            breed.contains("golden") || breed.contains("labrador") ->
                "¿Sabías que ${pet.name} (${pet.breed}) suele llevar mejor los juegos de recuperación que los de resistencia larga en calor?"
            breed.contains("bulldog") || breed.contains("pug") || breed.contains("shih") ->
                "Dato curioso: las razas braquicéfalas como ${pet.breed} disfrutan más juegos mentales que carreras intensas."
            breed.contains("gato") || pet.species.lowercase().contains("gato") ->
                "Los gatos ${pet.breed} adoran rutinas de caza simulada: un juguete con pluma 2 veces al día cambia su ánimo."
            else ->
                funFacts.random()
        }

        val loggedDays = weekLogs.size
        val insightBody = if (loggedDays >= 3) {
            "$breedTip Llevas $loggedDays registros esta semana: ¡sigue así para descubrir patrones divertidos de ${pet.name}!"
        } else {
            "$breedTip Registra el ánimo de ${pet.name} unos días y la app te sorprenderá con más datos personalizados."
        }

        return HomeInsightsContent(
            insightTitle = "¿Sabías que…?",
            insightBody = insightBody,
            greeting = "¡Hola $ownerName! 👋",
            assistantMessage = "Hoy propongo algo distinto para ${pet.name}: actividades ligeras, curiosas y sin estrés. ¿Te animas?",
            suggestions = tryIdeas.shuffled().take(2),
            poweredByGroq = false
        )
    }
}
