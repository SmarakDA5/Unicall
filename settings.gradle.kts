pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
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

rootProject.name = "Unicall"

include(
    ":app",
    ":core:common",
    ":core:communication",
    ":core:datastore",
    ":core:design",
    ":core:permissions",
    ":core:rust",
    ":feature:dialer",
    ":feature:contacts",
    ":feature:calllog",
    ":feature:incall",
)
