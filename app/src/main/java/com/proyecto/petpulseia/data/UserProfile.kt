package com.proyecto.petpulseia.data

data class UserProfile(
    val firstName: String,
    val lastName: String,
    val homeAddress: String = ""
) {
    val displayName: String
        get() = listOf(firstName.trim(), lastName.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
}
