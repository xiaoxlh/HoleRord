package com.xiaoxlh.holerord.ui.navigation

sealed interface Route {
    data object StarterBrand : Route
    data class StarterGuide(val standalone: Boolean = false) : Route
    data class StarterTerms(val standalone: Boolean = false) : Route
    data object StarterReady : Route
    data object Inbox : Route
    data class Reader(val messageId: Long) : Route
    data class Compose(
        val initialTo: String = "",
        val initialCc: String = "",
        val initialSubject: String = "",
        val initialBody: String = "",
        val inReplyTo: String = "",
        val draftId: Long = 0L,
        val isReply: Boolean = false
    ) : Route
    data object Folders : Route
    data object Search : Route
    data object Accounts : Route
    data class AddAccount(val providerId: String? = null) : Route
    data object Settings : Route
    data object Storage : Route
    data object AccentColor : Route
    data object About : Route
    data object OpenSourceLicenses : Route
}
