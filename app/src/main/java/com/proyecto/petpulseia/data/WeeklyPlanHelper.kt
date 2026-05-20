package com.proyecto.petpulseia.data

import java.util.Calendar
import java.util.Locale

object WeeklyPlanHelper {

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance(Locale.getDefault())
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return "$year-W${week.toString().padStart(2, '0')}"
    }

    fun completedItemsForCurrentWeek(pet: PetProfile): List<String> {
        return if (pet.weeklyPlanWeekKey == currentWeekKey()) {
            pet.weeklyPlanCompletedItems
        } else {
            emptyList()
        }
    }

    fun isTaskCompleted(pet: PetProfile, taskText: String): Boolean {
        return taskText in completedItemsForCurrentWeek(pet)
    }

    fun allTasksCompleted(pet: PetProfile, planItems: List<String>): Boolean {
        if (planItems.isEmpty()) return false
        val done = completedItemsForCurrentWeek(pet)
        return planItems.all { it in done }
    }
}
