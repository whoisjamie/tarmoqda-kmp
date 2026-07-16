package uz.tarmoqda.core.platform

/**
 * Parameter payload for requesting a platform calendar event registration.
 */
data class CalendarEvent(
    val title: String, 
    val startEpochMillis: Long, 
    val endEpochMillis: Long, 
    val location: String? = null
)

/**
 * Interface coordinating platform-specific interactions and intents with the parent OS.
 *
 * Implemented natively on Android using Intents and on iOS using UIApplication openURL and
 * EventKit APIs. All functions return a [Boolean] indicating whether the request was
 * successfully initiated or accepted by the host operating system.
 */
interface ExternalActions {
    /** True if the device platform supports writing to the system calendar (requires permissions on some platforms). */
    val canAddCalendar: Boolean

    /** Opens a URL inside the platform's default web browser. */
    fun openWeb(url: String): Boolean

    /** Launches the platform telephone dialer pre-filled with the specified [phone] number. */
    fun call(phone: String): Boolean

    /** Opens the native email client compose screen addressing the specified email [address]. */
    fun email(address: String): Boolean

    /** Redirects the user to the application's system settings page (useful for permission overrides). */
    fun openAppSettings(): Boolean

    /** Opens external native map application requesting navigation directions to the specified [address]. */
    fun directions(address: String): Boolean

    /**
     * Attempts to register a new event on the native system calendar database.
     * @param event The calendar event details payload.
     * @return True if the event was successfully scheduled.
     */
    fun addToCalendar(event: CalendarEvent): Boolean
}

