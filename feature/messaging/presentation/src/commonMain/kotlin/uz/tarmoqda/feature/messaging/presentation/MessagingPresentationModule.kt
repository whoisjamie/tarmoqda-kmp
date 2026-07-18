package uz.tarmoqda.feature.messaging.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock

val messagingPresentationModule: Module = module {
    viewModel { (accountId: String) -> ConversationsViewModel(accountId, get()) }
    viewModel { (accountId: String, conversationId: String) ->
        ChatViewModel(accountId, conversationId, get(), get<EpochClock>()::now)
    }
}
