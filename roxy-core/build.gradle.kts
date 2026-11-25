plugins {
    `java-library`
}

group = rootProject.group
version = rootProject.version

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

dependencies {
    api("org.ow2.asm:asm:9.7.1")
    api("org.ow2.asm:asm-commons:9.7.1")
    api("org.ow2.asm:asm-tree:9.7.1")
    api("org.ow2.asm:asm-util:9.7.1")
    api("com.google.code.gson:gson:2.10.1")
    api("org.slf4j:slf4j-api:2.0.12")
    compileOnly("org.joml:joml:1.10.5")
    compileOnly("org.lwjgl:lwjgl:3.3.3")
    compileOnly("org.lwjgl:lwjgl-opengl:3.3.3")
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
