import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "Yuri"
    versionCode = 32
    contentWarning = ContentWarning.SAFE

    source {
        lang = "all"
        baseUrl = "https://yuri.grass.moe"
        id = 323910630341645598
    }

    deeplink {
        path("/series/..*")
        path("/multi/..*")
    }
}
