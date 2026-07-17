package uz.tarmoqda.core.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.core.net.toUri

class AndroidExternalActions(private val context: Context) : ExternalActions {
    override val canAddCalendar = true
    override fun openWeb(url: String) = launch(Intent(Intent.ACTION_VIEW, url.toUri()))
    override fun call(phone: String) = launch(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
    override fun email(address: String) = launch(Intent(Intent.ACTION_SENDTO, "mailto:$address".toUri()))
    override fun openAppSettings() = launch(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri()))
    override fun directions(address: String) = launch(Intent(Intent.ACTION_VIEW,
        "geo:0,0?q=${Uri.encode(address)}".toUri()))
    override fun addToCalendar(event: CalendarEvent) = launch(Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI).putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startEpochMillis).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endEpochMillis).putExtra(CalendarContract.Events.TITLE, event.title).putExtra(CalendarContract.Events.EVENT_LOCATION, event.location))
    private fun launch(intent: Intent): Boolean = runCatching { intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent); true }.getOrDefault(false)
}
