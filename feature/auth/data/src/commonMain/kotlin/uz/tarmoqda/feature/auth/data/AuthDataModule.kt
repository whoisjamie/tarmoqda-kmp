package uz.tarmoqda.feature.auth.data

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.feature.auth.domain.AuthRepository

val authDataModule: Module = module {
    single<AuthRemoteDataSource> { KtorAuthRemoteDataSource(get()) }
    single<AuthRepository> { SecureAuthRepository(remote = get(), storage = get()) }
}
