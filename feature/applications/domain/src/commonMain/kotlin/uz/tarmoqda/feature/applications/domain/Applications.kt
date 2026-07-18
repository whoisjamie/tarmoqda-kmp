package uz.tarmoqda.feature.applications.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.model.PageData

enum class ApplicationStage(val wire: String) { APPLIED("applied"), SCREENING("screening"), INTERVIEW("interview"), OFFER("offer"), HIRED("hired"), REJECTED("rejected"), WITHDRAWN("withdrawn"), UNKNOWN("unknown");
    val canWithdraw get() = this == APPLIED || this == SCREENING
    /** True while the application is still progressing toward an outcome — excludes terminal stages and the unrecognised fallback. */
    val isActive get() = this != HIRED && this != REJECTED && this != WITHDRAWN && this != UNKNOWN
    companion object { fun from(value: String?) = entries.firstOrNull { it.wire == value } ?: UNKNOWN }
}
data class ApplicationCompany(val id: String?, val name: String, val logoUrl: String? = null)
data class ApplicationPost(val id: String?, val title: String, val company: ApplicationCompany? = null)
data class ScreeningAnswer(val question: String, val answer: String)
data class Application(val id: String, val stage: ApplicationStage, val appliedAtEpochMillis: Long?, val post: ApplicationPost?, val answers: List<ScreeningAnswer> = emptyList()) {
    fun progression(): List<ApplicationStage> = when (stage) {
        ApplicationStage.REJECTED, ApplicationStage.WITHDRAWN -> listOf(ApplicationStage.APPLIED, stage)
        ApplicationStage.UNKNOWN -> emptyList()
        else -> listOf(ApplicationStage.APPLIED, ApplicationStage.SCREENING, ApplicationStage.INTERVIEW, ApplicationStage.OFFER, ApplicationStage.HIRED).takeWhile { it.ordinal <= stage.ordinal }
    }
}
data class ApplicationPage(val data: PageData<Application>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)
data class SubmitApplication(val jobId: String, val answers: List<ScreeningAnswer>)

interface ApplicationsRepository {
    suspend fun list(accountId: String, stage: ApplicationStage?, page: Int, limit: Int): Result<ApplicationPage, DataError.Network>
    suspend fun detail(accountId: String, applicationId: String): Result<Application, DataError.Network>
    suspend fun submit(accountId: String, request: SubmitApplication): Result<Application?, DataError.Network>
    suspend fun withdraw(accountId: String, applicationId: String, currentStage: ApplicationStage): Result<Unit, DataError.Network>
}
