package uz.tarmoqda.feature.messaging.domain
import kotlin.test.*
class MessagingModelTest { @Test fun deliveryStatesNeverImplyPendingIsSent() { assertNotEquals(DeliveryState.SENT, DeliveryState.PENDING); assertNotEquals(DeliveryState.SENT, DeliveryState.FAILED) } }
