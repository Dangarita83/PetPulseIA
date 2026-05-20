package com.proyecto.petpulseia.data

import java.util.Locale
import kotlin.math.abs

object WeightInsightsHelper {

    fun insight(pet: PetProfile): String {
        val history = pet.weightHistory
        val current = pet.weight ?: history.lastOrNull()?.weight
        if (current == null) {
            return "Registra el peso de ${pet.name} para detectar cambios tempranos (sobrepeso o pérdida)."
        }
        if (history.size < 2) {
            return "Peso actual: ${current} kg. Añade otra medición en 2–4 semanas para ver la tendencia."
        }
        val last = history.last().weight
        val prev = history[history.size - 2].weight
        val diff = last - prev
        val pct = if (prev > 0) abs(diff / prev * 100) else 0f
        return when {
            pct >= 8f && diff > 0 ->
                "⚠️ ${pet.name} subió ${"%.1f".format(Locale.US, diff)} kg desde la última medición. Revisa porciones y paseos."
            pct >= 8f && diff < 0 ->
                "⚠️ Bajó ${"%.1f".format(Locale.US, abs(diff))} kg. Si no hay dieta nueva, conviene consultar al veterinario."
            diff > 0 ->
                "Tendencia al alza leve (+${"%.1f".format(Locale.US, diff)} kg). Mantén rutina y monitorea."
            diff < 0 ->
                "Tendencia a la baja leve (${"%.1f".format(Locale.US, diff)} kg). Vigila apetito y energía."
            else -> "Peso estable en ${last} kg. ¡Buen control!"
        }
    }
}
