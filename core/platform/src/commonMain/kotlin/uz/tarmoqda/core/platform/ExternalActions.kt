package uz.tarmoqda.core.platform

data class CalendarEvent(val title: String, val startEpochMillis: Long, val endEpochMillis: Long, val location: String? = null)
interface ExternalActions {
    val canAddCalendar: Boolean
    fun openWeb(url: String): Boolean
    fun call(phone: String): Boolean
    fun email(address: String): Boolean
    fun openAppSettings(): Boolean
    fun directions(address: String): Boolean
    fun addToCalendar(event: CalendarEvent): Boolean
}
