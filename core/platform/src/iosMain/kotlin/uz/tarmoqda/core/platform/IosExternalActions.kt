package uz.tarmoqda.core.platform

import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

class IosExternalActions : ExternalActions {
    override val canAddCalendar = false
    override fun openWeb(url: String) = open(url)
    override fun call(phone: String) = open("tel:$phone")
    override fun email(address: String) = open("mailto:$address")
    override fun openAppSettings() = open(UIApplicationOpenSettingsURLString)
    override fun directions(address: String): Boolean = open("https://maps.apple.com/?q=${address.replace(" ", "%20")}")
    override fun addToCalendar(event: CalendarEvent): Boolean = false // EventKit permission UI is added with signed-host integration.
    private fun open(value: String): Boolean { val url = NSURL.URLWithString(value) ?: return false; if (!UIApplication.sharedApplication.canOpenURL(url)) return false; UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any>(), null); return true }
}
