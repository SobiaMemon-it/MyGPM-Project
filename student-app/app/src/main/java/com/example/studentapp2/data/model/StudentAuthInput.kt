package com.example.studentapp2.data.model

import java.util.Locale

object StudentEnrollmentNumber {
    private val pattern = Regex("^([A-Z]{2}\\d{2}[A-Z]{2})(\\d{1,3})$")

    fun normalize(value: String): Result<String> = runCatching {
        val normalizedInput = value.trim().uppercase(Locale.ROOT)
        if (normalizedInput.isEmpty()) {
            throw InvalidEnrollmentNumberException("Enter your enrollment number")
        }

        val match = pattern.matchEntire(normalizedInput)
            ?: throw InvalidEnrollmentNumberException(
                "Enter a valid enrollment number, for example SS24IF002"
            )

        buildString {
            append(match.groupValues[1])
            append(match.groupValues[2].padStart(3, '0'))
        }
    }
}

object StudentLoginIdentifier {
    private const val INTERNAL_DOMAIN = "gpm.ac.in"

    fun normalize(value: String): Result<String> = StudentEnrollmentNumber.normalize(value)
        .map { enrollment -> "${enrollment.lowercase(Locale.ROOT)}@$INTERNAL_DOMAIN" }
}

object StudentEmail {
    private val pattern = Regex(
        "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
        RegexOption.IGNORE_CASE
    )

    fun normalize(value: String): Result<String> = runCatching {
        val normalized = value.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) {
            throw InvalidEmailException("Enter your email")
        }
        if (!pattern.matches(normalized)) {
            throw InvalidEmailException("Enter a valid email, for example student@gmail.com")
        }
        normalized
    }
}

class InvalidEnrollmentNumberException(message: String) : IllegalArgumentException(message)

class InvalidEmailException(message: String) : IllegalArgumentException(message)
