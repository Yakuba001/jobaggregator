plugins {
    application
}

group = "com.jobaggregator"
version = "0.1.0-SNAPSHOT"

val junitVersion = "6.1.3"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass.set("com.jobaggregator.Main")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("tools.jackson.core:jackson-databind:3.3.1")
    implementation("org.jsoup:jsoup:1.24.1")
    implementation("tools.jackson.dataformat:jackson-dataformat-xml:3.3.1")
    implementation("ch.qos.logback:logback-classic:1.6.9")
    implementation("com.github.ben-manes.caffeine:caffeine:3.3.1")

    testImplementation("org.assertj:assertj-core:3.27.7")
    testImplementation("org.mockito:mockito-junit-jupiter:5.25.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:5.5.1")
    testImplementation("org.junit.jupiter:junit-jupiter-api:$junitVersion")
    testImplementation("org.junit.platform:junit-platform-launcher:$junitVersion")
    testImplementation("org.junit.jupiter:junit-jupiter-engine:$junitVersion")
    testImplementation("org.junit.jupiter:junit-jupiter-params:$junitVersion")
}

tasks.test {
    useJUnitPlatform()
}