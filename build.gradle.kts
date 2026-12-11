plugins {
    java
    id("org.springframework.boot") version "4.1.3"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.diffplug.spotless") version "8.11.0"
    id("io.freefair.lombok") version "9.8.3"
}

group = "dev.lindsayhill"
version = "0.0.1-SNAPSHOT"
description = "patient-service"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.mapstruct:mapstruct:1.6.3")
    implementation("org.apache.commons:commons-lang3:3.22.0")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1")
    implementation("com.blazebit:blaze-persistence-core-api-jakarta:1.6.20")
    implementation("com.blazebit:blaze-persistence-entity-view-api-jakarta:1.6.20")
    implementation("com.blazebit:blaze-persistence-entity-view-processor-jakarta:1.6.20")
    compileOnly("org.projectlombok:lombok")
    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("com.blazebit:blaze-persistence-core-impl-jakarta:1.6.20")
    runtimeOnly("com.blazebit:blaze-persistence-entity-view-impl-jakarta:1.6.20")
    runtimeOnly("com.blazebit:blaze-persistence-integration-hibernate-7.2:1.6.20")
    implementation("com.blazebit:blaze-persistence-integration-spring-data-4.0:1.6.20")
    developmentOnly("org.springframework.boot:spring-boot-docker-compose")
    annotationProcessor("org.projectlombok:lombok")
    annotationProcessor("org.mapstruct:mapstruct-processor:1.6.3")
    annotationProcessor("org.projectlombok:lombok-mapstruct-binding:0.2.0")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testCompileOnly("org.projectlombok:lombok")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("com.h2database:h2")
    testAnnotationProcessor("org.projectlombok:lombok")
}

spotless {
    java {
        // Automatically targets src/main/java and src/test/java
        googleJavaFormat() // or palantirJavaFormat()
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
        formatAnnotations()
    }

    kotlinGradle {
        target("*.gradle.kts")
        ktlint()
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
}
