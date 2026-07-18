package uz.tarmoqda.feature.notifications.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val notificationsPresentationModule: Module = module {
    viewModel { (accountId: String) -> NotificationCenterViewModel(accountId, get()) }
}
