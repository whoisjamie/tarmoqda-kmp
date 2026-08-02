package uz.tarmoqda.feature.auth.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val authPresentationModule: Module = module {
    // Lambda form: these constructors have defaulted parameters (validator, countdown) that
    // constructor-reference resolution would otherwise try — and fail — to inject.
    viewModel { LoginViewModel(get()) }
    viewModel { PasswordRecoveryViewModel(get()) }
    viewModelOf(::PhoneEntryViewModel)
    viewModel { (phone: String) -> OtpViewModel(phone, get()) }
    viewModel { (phone: String) -> CreateAccountViewModel(phone, get()) }
    viewModel { (clearUserData: suspend () -> Unit, beforeSignOut: suspend () -> Unit) ->
        SessionViewModel(get(), get(), clearUserData, beforeSignOut)
    }
}
