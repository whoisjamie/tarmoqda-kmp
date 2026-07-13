package uz.tarmoqda.feature.interviews.domain
import kotlin.test.*
class InterviewRulesTest {
    @Test fun classifiesStatusAndTimeWithoutDeviceTimezone() { val upcoming = Interview("i", "Call", InterviewType.VIDEO, InterviewStatus.SCHEDULED, 2_000, 30, "https://meet.example/x", null, null, null); assertEquals(InterviewBucket.UPCOMING, upcoming.bucket(1_000)); assertEquals(InterviewBucket.PAST, upcoming.bucket(2_000 + 31 * 60_000)); assertEquals(InterviewBucket.CANCELLED, upcoming.copy(status = InterviewStatus.CANCELLED).bucket(1_000)) }
    @Test fun actionsRequireTypeSpecificSafeValues() { val base = Interview("i", "Call", InterviewType.VIDEO, InterviewStatus.SCHEDULED, 2_000, null, "javascript:bad", null, null, null); assertNull(base.safeWebLink); assertEquals("https://meet.example/x", base.copy(location = "https://meet.example/x").safeWebLink); assertEquals("+998901234567", base.copy(type = InterviewType.PHONE, location = "+998 90 123 45 67").safePhone); assertNull(base.copy(type = InterviewType.PHONE, location = "12").safePhone) }
}
