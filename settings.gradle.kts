rootProject.name = "TarmoqdaKMP"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

include(":app")
include(":composeApp")
include(":core:common")
include(":core:model")
include(":core:designsystem")
include(":core:network")
include(":core:navigation")
include(":core:security")
include(":core:preferences")
include(":core:database")
include(":core:platform")
include(":feature:auth:domain")
include(":feature:auth:data")
include(":feature:auth:presentation")
include(":feature:profile:domain")
include(":feature:profile:data")
include(":feature:profile:presentation")
include(":feature:jobs:domain")
include(":feature:jobs:data")
include(":feature:jobs:presentation")
include(":feature:applications:domain")
include(":feature:applications:data")
include(":feature:applications:presentation")
include(":feature:interviews:domain")
include(":feature:interviews:data")
include(":feature:interviews:presentation")
include(":feature:notifications:domain")
include(":feature:notifications:data")
include(":feature:notifications:presentation")
include(":feature:messaging:domain")
include(":feature:messaging:data")
include(":feature:messaging:presentation")
include(":feature:settings:domain")
include(":feature:settings:data")
include(":feature:settings:presentation")
