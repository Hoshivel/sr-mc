plugins {
    id("java-library")
    id("net.minecraftforge.gradle") version "6.0.54"
}

group = "com.hoshivel.srmc"
version = "2.0.0"

base {
    archivesName.set("sr-mc-2.0.0-mc1.16.5-forge-mod")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

minecraft {
    mappings("official", "1.16.5")
}

sourceSets {
    main {
        java {
            srcDir("../core/src/main/java")
        }
        resources {
            srcDir("../core/src/main/resources")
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
    mavenCentral()
}

repositories.all {
    if (this is MavenArtifactRepository) {
        val u = url.toString()
        if (u.contains("repo.maven.apache.org") || u.contains("repo1.maven.org")) {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
    }
}

dependencies {
    minecraft("net.minecraftforge:forge:1.16.5-36.2.42")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from("build/sr-resources")
}

tasks.named<Jar>("jar") {
    archiveBaseName.set("sr-mc-2.0.0-mc1.16.5-forge-mod")
    archiveVersion.set("")
    from("../../LICENSE")
    manifest {
        attributes(
            mapOf(
                "Specification-Title" to "sr_mc",
                "Specification-Vendor" to "Hoshivel",
                "Specification-Version" to "2.0.0",
                "Implementation-Title" to "Shattered Realms: Astral Sandbox",
                "Implementation-Version" to "2.0.0",
                "Implementation-Vendor" to "Hoshivel"
            )
        )
    }
    finalizedBy("reobfJar")
}
