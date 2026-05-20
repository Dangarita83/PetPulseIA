package com.proyecto.petpulseia.data.groq

import com.proyecto.petpulseia.data.PetProfile
import com.proyecto.petpulseia.data.WeatherInfo
import com.proyecto.petpulseia.data.ai.SafeWalkRecommendation

object SafeWalkLocalEngine {

    fun build(
        pet: PetProfile?,
        info: WeatherInfo,
        heatRisk: String
    ): SafeWalkRecommendation {
        val petName = pet?.name ?: "tu mascota"
        val petBreed = pet?.breed ?: "su raza"
        val breedLower = petBreed.lowercase()
        val isBrachycephalic = breedLower.contains("bulldog") || breedLower.contains("pug") ||
            breedLower.contains("boxer") || breedLower.contains("shih") ||
            breedLower.contains("boston") || breedLower.contains("pequines")
        val isDoubleCoat = breedLower.contains("husky") || breedLower.contains("samoyedo") ||
            breedLower.contains("alaska") || breedLower.contains("chow") ||
            breedLower.contains("bernardo") || breedLower.contains("golden") ||
            breedLower.contains("pastor") || breedLower.contains("malamute") || breedLower.contains("collie")

        val temp = info.temperature
        val humidity = info.humidity
        val asphalt = info.asphaltTemp

        val recText = when {
            asphalt >= 45f || temp > 28f -> {
                val breedDetail = when {
                    isBrachycephalic ->
                        "¡PRECAUCIÓN CRÍTICA! Por la anatomía braquicéfala de $petName ($petBreed), tiene un riesgo extremadamente alto de sufrir un colapso respiratorio o golpe de calor."
                    isDoubleCoat ->
                        "El pelaje ultra-denso de tu $petBreed ($petName) actúa como un horno bajo este calor, atrapando el calor corporal peligrosamente."
                    else ->
                        "Debido a la alta temperatura de ${temp.toInt()}°C y la fuerte radiación, tu $petBreed corre riesgo de deshidratación acelerada."
                }
                "🚨 RIESGO EXTREMO: El asfalto está hirviendo a ${asphalt.toInt()}°C (¡puede causar quemaduras graves en 5 segundos!). $breedDetail Pospón el paseo de $petName hasta que el sol baje completamente (después de las 6:30 PM). Si es urgente, camina únicamente sobre césped de sombra y lleva agua helada."
            }
            temp >= 20f && humidity > 70 -> {
                val breedDetail = when {
                    isBrachycephalic ->
                        "Al ser $petName un $petBreed, la alta humedad del $humidity% dificulta severamente su capacidad de enfriamiento por jadeo. El riesgo de sofocación es alto."
                    isDoubleCoat ->
                        "El pelaje pesado de tu $petBreed ($petName) combinado con el bochorno húmedo de ${temp.toInt()}°C propicia el golpe de calor."
                    else ->
                        "La combinación de ${temp.toInt()}°C con una humedad alta del $humidity% reduce la evaporación del jadeo en tu $petBreed."
                }
                "⚠️ ALERTA DE BOCHORNO: Aunque el asfalto está aceptable (${asphalt.toInt()}°C), la alta humedad ambiental del $humidity% dificulta la termorregulación de $petName. $breedDetail Realiza una caminata muy corta de olfateo, evita correr y mantén la hidratación constante."
            }
            temp >= 20f || asphalt >= 35f -> {
                val breedDetail = when {
                    isBrachycephalic ->
                        "Como $petName es un $petBreed, prefiere caminar despacio y en la sombra, ya que a ${temp.toInt()}°C el esfuerzo físico continuado lo agota rápidamente."
                    isDoubleCoat ->
                        "El denso pelaje de tu $petBreed ($petName) acumulará calor gradualmente. Evita las horas de sol directo."
                    else ->
                        "El clima a ${temp.toInt()}°C con un agradable $humidity% de humedad es templado."
                }
                "Pasea a $petName con precaución moderada. El asfalto está templado a ${asphalt.toInt()}°C. $breedDetail Prefiere áreas con sombra, camina sobre césped y mantén a tu mascota bien hidratada."
            }
            else -> {
                val breedDetail = when {
                    isBrachycephalic ->
                        "Aunque $petName es de raza braquicéfala ($petBreed), la temperatura actual de ${temp.toInt()}°C es fresca e ideal para que respire sin dificultad."
                    isDoubleCoat ->
                        "A tu $petBreed ($petName) le encantará este clima fresco de ${temp.toInt()}°C, ya que su doble capa de pelo no acumulará calor excesivo."
                    else ->
                        "La temperatura ambiente de ${temp.toInt()}°C y la humedad del $humidity% son excelentes. No hay riesgo de fatiga térmica."
                }
                "¡Momento idóneo para pasear! $breedDetail El asfalto está frío (${asphalt.toInt()}°C), protegiendo completamente las almohadillas de $petName. ¡Disfruten el paseo sin preocupaciones! 🐾"
            }
        }

        val timerText = when {
            asphalt >= 45f || temp > 28f -> "Paseo sugerido: Después de las 6:30 PM (en ~3h)"
            temp >= 20f && humidity > 70 -> "Paseo sugerido: Al atardecer (en ~1h 30m)"
            else -> "¡Paseo sugerido ahora mismo!"
        }

        return SafeWalkRecommendation(
            recommendation = recText,
            suggestedWalkTiming = timerText,
            poweredByGroq = false
        )
    }
}
