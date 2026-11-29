package com.example.studentappgpm.ui.screens.about

/**
 * One developer credited on the About MyGPM screen.
 *
 * [github] and [linkedIn] are null when the developer has not supplied a profile yet.
 * The screen omits a row entirely rather than printing an empty link, so a half-filled
 * entry still looks deliberate. Set either to a full URL, for example
 * "https://github.com/username", and the row becomes tappable.
 */
data class DeveloperCredit(
    val name: String,
    val enrollmentNumber: String,
    val role: String,
    val github: String? = null,
    val linkedIn: String? = null
)

/**
 * Developer credits, in display order.
 *
 * Add a new entry here and it appears on the About screen automatically; no other file
 * needs to change.
 */
val DEVELOPER_CREDITS: List<DeveloperCredit> = listOf(
    DeveloperCredit(
        name = "Aman Agarwal",
        enrollmentNumber = "SS24IF002",
        role = "Developer",
        github = null,
        linkedIn = null
    )
)
