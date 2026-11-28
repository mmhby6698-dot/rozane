pluginManagement {
    repositories {
        // This network cannot reach dl.google.com / repo.maven.apache.org.
        // Huawei's mirror carries both Google and Maven Central artifacts.
        maven("https://repo.huaweicloud.com/repository/maven")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
    }

    resolutionStrategy {
        eachPlugin {
            // The KSP plugin marker is not published to the reachable mirrors;
            // point the id straight at its implementation module.
            if (requested.id.id == "com.google.devtools.ksp") {
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}")
            }
        }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://repo.huaweicloud.com/repository/maven")
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
    }
}

rootProject.name = "Roozaneh"
include(":app")
