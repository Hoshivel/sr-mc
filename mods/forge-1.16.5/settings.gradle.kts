rootProject.name = "sr-mc-forge-1.16.5"

pluginManagement {
    repositories {
        maven {
            name = "Forge Maven"
            url = uri("https://maven.minecraftforge.net/")
        }
        maven {
            name = "Google Maven Central Mirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        gradlePluginPortal()
        mavenCentral()
    }
}
