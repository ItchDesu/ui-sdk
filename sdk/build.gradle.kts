plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    `maven-publish`
}

android {
    namespace = "xyz.buzzster.unified.integrity.sdk"
    compileSdk = 34

    defaultConfig {
        minSdk = 30
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        aidl = true
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = project.properties["GROUP"].toString()
            artifactId = "unified-integrity-sdk"
            version = project.properties["VERSION_NAME"].toString()

            afterEvaluate {
                from(components["release"])
            }

            pom {
                name.set("Unified Integrity SDK")
                description.set("Android client SDK for the Unified Integrity attestation service.")
                url.set("https://github.com/UnifiedIntegrity/android-sdk")

                licenses {
                    license {
                        name.set("Apache-2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0")
                    }
                }

                developers {
                    developer {
                        id.set("UnifiedIntegrity")
                        name.set("Unified Integrity")
                    }
                }

                scm {
                    connection.set("scm:git:git://github.com/UnifiedIntegrity/android-sdk.git")
                    developerConnection.set("scm:git:ssh://github.com/UnifiedIntegrity/android-sdk.git")
                    url.set("https://github.com/UnifiedIntegrity/android-sdk")
                }
            }
        }
    }

    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/UnifiedIntegrity/android-sdk")
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}
