package io.github.taetae98coding.diary.core.model.contact

public data class ContactPhoneNumber(
    val number: String,
)

public fun ContactPhoneNumber.trimmed(): ContactPhoneNumber = copy(number = number.trim())
