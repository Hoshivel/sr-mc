plugins {
    id("java-library")
    id("net.minecraftforge.gradle") version "6.0.54"
}

group = "com.hoshivel.srmc"
version = "0.3.0"

base {
    archivesName.set("sr-mc-0.3.0-mc1.16.5-forge-mod")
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

dependencies {
    minecraft("net.minecraftforge:forge:1.16.5-36.2.42")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

val datapackZip = file("../../dist/sr-mc-0.3.0-mc1.16.5-datapack.zip")

tasks.processResources {
    inputs.file(datapackZip)
    from(zipTree(datapackZip)) {
        exclude("META-INF/**")
    }
}

tasks.named<Jar>("jar") {
    archiveBaseName.set("sr-mc-0.3.0-mc1.16.5-forge-mod")
    archiveVersion.set("")
    manifest {
        attributes(
            mapOf(
                "Specification-Title" to "sr_mc",
                "Specification-Vendor" to "Hoshivel",
                "Specification-Version" to "0.3.0",
                "Implementation-Title" to "Shattered Realms (sr-mc)",
                "Implementation-Version" to "0.3.0",
                "Implementation-Vendor" to "Hoshivel"
            )
        )
    }
    finalizedBy("reobfJar")
}
