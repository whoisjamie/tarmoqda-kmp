package uz.tarmoqda.feature.settings.data

import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import uz.tarmoqda.feature.settings.domain.AccountRepository

val settingsDataModule: Module = module {
    singleOf(::KtorAccountRepository) { bind<AccountRepository>() }
}
