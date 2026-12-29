plugins {
    id("java-library")
    id("com.gtnewhorizons.retrofuturagradle") version "1.4.9"
}

group = "com.hoshivel.srmc"
version = "0.3.0"

base {
    archivesName.set("sr-mc-0.3.0-mc1.7.10-forge-mod")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

minecraft {
    mcVersion.set("1.7.10")
    mcpMappingChannel.set("stable")
    mcpMappingVersion.set("12")
}

sourceSets {
    main {
        java {
            srcDir("../core/src/main/java")
        }
    }
}

repositories {
    maven {
        name = "Google Maven Central Mirror"
        url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
    }
    maven {
        name = "Forge Maven"
        url = uri("https://maven.minecraftforge.net/")
    }
    maven {
        name = "GTNH Maven"
        url = uri("https://nexus.gtnewhorizons.com/repository/public/")
    }
    mavenCentral()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    from("../../LICENSE")
    from("build/sr-assets")
}

tasks.named<Jar>("jar") {
    archiveBaseName.set("sr-mc-0.3.0-mc1.7.10-forge-mod")
    archiveVersion.set("")
}
