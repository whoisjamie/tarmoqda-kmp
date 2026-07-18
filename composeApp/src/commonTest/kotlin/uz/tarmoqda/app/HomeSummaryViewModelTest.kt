package uz.tarmoqda.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.applications.domain.Application
import uz.tarmoqda.feature.applications.domain.ApplicationPage
import uz.tarmoqda.feature.applications.domain.ApplicationStage
import uz.tarmoqda.feature.applications.domain.ApplicationsRepository
import uz.tarmoqda.feature.applications.domain.SubmitApplication
import uz.tarmoqda.feature.interviews.domain.Interview
import uz.tarmoqda.feature.interviews.domain.InterviewSnapshot
import uz.tarmoqda.feature.interviews.domain.InterviewStatus
import uz.tarmoqda.feature.interviews.domain.InterviewType
import uz.tarmoqda.feature.interviews.domain.InterviewsRepository
import uz.tarmoqda.feature.messaging.domain.ConversationSnapshot
import uz.tarmoqda.feature.messaging.domain.Message
import uz.tarmoqda.feature.messaging.domain.MessagingRepository
import uz.tarmoqda.feature.notifications.domain.NotificationPage
import uz.tarmoqda.feature.notifications.domain.NotificationsRepository

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HomeSummaryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test fun `counts active applications and upcoming interviews while excluding terminal and past ones`() = runTest(dispatcher) {
        val applications = listOf(
            Application("a1", ApplicationStage.APPLIED, null, null),
            Application("a2", ApplicationStage.INTERVIEW, null, null),
            Application("a3", ApplicationStage.HIRED, null, null), // terminal: must not count
            Application("a4", ApplicationStage.REJECTED, null, null), // terminal: must not count
        )
        val interviews = listOf(
            interview("i1", InterviewStatus.SCHEDULED, scheduledAtEpochMillis = 5_000L), // upcoming
            interview("i2", InterviewStatus.COMPLETED, scheduledAtEpochMillis = 1_000L), // past: must not count
            interview("i3", InterviewStatus.CANCELLED, scheduledAtEpochMillis = 5_000L), // cancelled: must not count
        )
        val viewModel = HomeSummaryViewModel(
            accountId = "u1",
            notificationsRepository = FakeNotifications(3),
            messagingRepository = FakeMessaging(2),
            applicationsRepository = FakeApplications(applications),
            interviewsRepository = FakeInterviews(interviews),
            nowEpochMillis = { 2_000L },
        )

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(3, state.unreadNotifications)
        assertEquals(2, state.unreadMessages)
        assertEquals(2, state.activeApplications)
        assertEquals(1, state.upcomingInterviews)
    }

    @Test fun `a failed source leaves its own count at the default without affecting the others`() = runTest(dispatcher) {
        val viewModel = HomeSummaryViewModel(
            accountId = "u1",
            notificationsRepository = FakeNotifications(5),
            messagingRepository = FakeMessaging(1),
            applicationsRepository = FakeApplications(emptyList(), fails = true),
            interviewsRepository = FakeInterviews(emptyList()),
            nowEpochMillis = { 0L },
        )

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(5, state.unreadNotifications)
        assertEquals(1, state.unreadMessages)
        assertEquals(0, state.activeApplications) // failed source: stays at the default, not surfaced as an error
        assertEquals(0, state.upcomingInterviews)
    }
}

private fun interview(id: String, status: InterviewStatus, scheduledAtEpochMillis: Long) =
    Interview(id, "Title", InterviewType.VIDEO, status, scheduledAtEpochMillis, durationMinutes = 30, location = null, interviewer = null, postTitle = null, company = null)

private class FakeNotifications(private val count: Int) : NotificationsRepository {
    override suspend fun list(accountId: String, unreadOnly: Boolean, page: Int, limit: Int): Result<NotificationPage, DataError.Network> = Result.Failure(DataError.Network.UNKNOWN)
    override suspend fun markRead(accountId: String, ids: List<String>): Result<Unit, DataError.Network> = Result.Success(Unit)
    override suspend fun delete(accountId: String, id: String): Result<Unit, DataError.Network> = Result.Success(Unit)
    override suspend fun unreadCount(accountId: String): Result<Int, DataError.Network> = Result.Success(count)
}

private class FakeMessaging(private val count: Int) : MessagingRepository {
    override suspend fun conversations(accountId: String): Result<ConversationSnapshot, DataError.Network> = Result.Failure(DataError.Network.UNKNOWN)
    override suspend fun send(accountId: String, conversationId: String, text: String): Result<Message, DataError.Network> = Result.Failure(DataError.Network.UNKNOWN)
    override suspend fun markRead(accountId: String, conversationId: String): Result<Unit, DataError.Network> = Result.Success(Unit)
    override suspend fun toggleArchive(accountId: String, conversationId: String): Result<Unit, DataError.Network> = Result.Success(Unit)
    override suspend fun unreadMessagesCount(accountId: String): Result<Int, DataError.Network> = Result.Success(count)
}

private class FakeApplications(private val items: List<Application>, private val fails: Boolean = false) : ApplicationsRepository {
    override suspend fun list(accountId: String, stage: ApplicationStage?, page: Int, limit: Int): Result<ApplicationPage, DataError.Network> =
        if (fails) Result.Failure(DataError.Network.SERVER) else Result.Success(ApplicationPage(PageData(items, page, limit, items.size, 1, false)))
    override suspend fun detail(accountId: String, applicationId: String): Result<Application, DataError.Network> = Result.Failure(DataError.Network.UNKNOWN)
    override suspend fun submit(accountId: String, request: SubmitApplication): Result<Application?, DataError.Network> = Result.Failure(DataError.Network.UNKNOWN)
    override suspend fun withdraw(accountId: String, applicationId: String, currentStage: ApplicationStage): Result<Unit, DataError.Network> = Result.Success(Unit)
}

private class FakeInterviews(private val items: List<Interview>) : InterviewsRepository {
    override suspend fun mine(accountId: String): Result<InterviewSnapshot, DataError.Network> = Result.Success(InterviewSnapshot(items))
}
