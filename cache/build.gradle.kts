/*
 * Copyright (c) 2019-2020 Owain van Brakel <https://github.com/Owain94>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

import org.ajoberstar.grgit.Grgit
import org.apache.tools.ant.filters.ReplaceTokens

buildscript {
    repositories {
        mavenLocal()
        mavenCentral()
        //gradlePluginPortal()
        maven(url = "https://raw.githubusercontent.com/melxin/hosting/master")
        maven(url = "https://repo.runelite.net")
    }
    dependencies {
        classpath("org.ajoberstar.grgit:grgit-core:5.2.2")
    }
}

plugins {
    id("org.ajoberstar.grgit") version "5.2.2"
//    id("com.github.hauner.jarTest") version "1.0.1"

    application
}

val localGitCommit: String = try {
    val projectPath = rootProject.projectDir.absolutePath
    Grgit.open(mapOf("dir" to projectPath)).head().id
} catch (_: Exception) {
    "n/a"
}

group = "com.openosrs"
version = ProjectVersions.openosrsVersion
apply<MavenPublishPlugin>()


repositories {
    exclusiveContent {
        forRepository {
            maven {
                url = uri("https://repo.runelite.net")
            }
        }
        filter {
            includeGroup("net.runelite.rs")
        }
    }
    mavenCentral()
}

apply<JavaLibraryPlugin>()
//apply<MavenPublishPlugin>()

project.extra["gitCommit"] = localGitCommit
project.extra["rootPath"] = rootDir.toString().replace("\\", "/")

apply<CheckstylePlugin>()

configure<CheckstyleExtension> {
    maxWarnings = 0
    toolVersion = "9.1"
    isShowViolations = true
    isIgnoreFailures = false
}

configure<PublishingExtension> {
    repositories {
        maven {
            url = uri("$buildDir/repo")
        }
        if (System.getenv("REPO_URL") != null) {
            maven {
                url = uri(System.getenv("REPO_URL"))
                credentials {
                    username = System.getenv("REPO_USERNAME")
                    password = System.getenv("REPO_PASSWORD")
                }
            }
        }
    }
    publications {
        register("mavenJava", MavenPublication::class) {
            from(components["java"])
        }
    }
}

tasks {
    test {
        exclude("**/*")
    }

    java {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    withType<AbstractArchiveTask> {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
        dirMode = 493
        fileMode = 420
    }

    withType<JavaCompile> {
        options.encoding = "UTF-8"
    }

    withType<Checkstyle> {
        group = "verification"
        exclude("**/rs2asmParser.java")
        exclude("**/rs2asmLexer.java")
        exclude("**/rs2asmBaseListener.java")
        exclude("**/rs2asmListener.java")
        exclude("**/ScriptVarType.java")
    }

    withType<Jar> {
        doLast {
            // sign jar
            if (System.getProperty("signKeyStore") != null) {
                // ensure ant is initialized so we can copy the project variable later
                ant.invokeMethod("echo", mapOf("message" to "initializing ant"))

                for (file in outputs.files) {
                    org.apache.tools.ant.taskdefs.SignJar().apply {
                        // why is this required
                        project = ant.project

                        setKeystore(System.getProperty("signKeyStore"))
                        setStorepass(System.getProperty("signStorePass"))
                        setAlias(System.getProperty("signAlias"))
                        setJar(file)
                        setSignedjar(file)
                        execute()
                    }
                }
            }
        }
    }
    processTestResources {
        val tokens = mapOf(
            "rs.version" to ProjectVersions.rsversion.toString(),
            "cache.version" to ProjectVersions.cacheversion.toString()
        )

        inputs.properties(tokens)

        filesMatching("cache.properties") {
            filter(ReplaceTokens::class, "tokens" to tokens)
            filteringCharset = "UTF-8"
        }
    }
}

configurations.compileOnly.get().extendsFrom(configurations["annotationProcessor"])

description = "Cache"

dependencies {
    implementation("com.displee:rs-cache-library:7.1.5")

    annotationProcessor(group = "org.projectlombok", name = "lombok", version = ProjectVersions.lombokVersion)

    compileOnly(group = "org.projectlombok", name = "lombok", version = ProjectVersions.lombokVersion)

    implementation(group = "com.google.code.gson", name = "gson", version = "2.8.5")
    implementation(group = "com.google.guava", name = "guava", version = "30.1.1-jre")
    implementation(group = "commons-cli", name = "commons-cli", version = "1.4")
    implementation(group = "io.netty", name = "netty-buffer", version = "4.1.54.Final")
    implementation(group = "com.squareup.okhttp3", name = "okhttp", version = "4.9.1")
    implementation(group = "org.antlr", name = "antlr4-runtime", version = "4.13.1")
    implementation(group = "org.apache.commons", name = "commons-compress", version = "1.21")
    implementation(group = "org.slf4j", name = "slf4j-api", version = "1.7.32")
    implementation(group = "org.slf4j", name = "slf4j-simple", version = "1.7.32")
    implementation(group = "net.java.dev.jna", name = "jna", version = "5.9.0")

    testAnnotationProcessor(group = "org.projectlombok", name = "lombok", version = ProjectVersions.lombokVersion)

    testCompileOnly(group = "org.projectlombok", name = "lombok", version = ProjectVersions.lombokVersion)

    testImplementation(group = "junit", name = "junit", version = "4.13.1")
    testImplementation(group = "net.runelite.rs", name = "cache", version = "${ProjectVersions.cacheversion}")
}