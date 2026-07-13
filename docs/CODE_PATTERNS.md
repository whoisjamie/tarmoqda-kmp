# Code patterns

- State is immutable; actions and events are sealed interfaces.
- ViewModels own application state. `remember` is limited to Compose-owned state such as list or scroll state.
- Data-source interfaces and repository interfaces live in domain. Implementations are named for their behavior, such as `OfflineFirstJobsRepository`, never `Impl`.
- DTO/entity/domain/UI mapping is explicit extension code beside the source type.
- Expected failures return `Result`; cancellation is rethrown and never converted into an unknown error.
- Lazy lists use stable keys. Searches cancel stale requests and debounce input.
- Cross-feature navigation is a callback. Complex objects are not navigation arguments.
- Constructor injection is mandatory. Koin `singleOf`, `factoryOf` and `viewModelOf` are preferred.
- Tests use fakes, coroutine test dispatchers, Turbine and AssertK. Screens with three or more UI scenarios use robots.

