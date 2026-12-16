plugins {
    kotlin("jvm") version "1.9.25" apply false
    kotlin("plugin.spring") version "1.9.25" apply false
    kotlin("plugin.jpa") version "1.9.25" apply false
    id("org.springframework.boot") version "3.3.5" apply false
    id("io.spring.dependency-management") version "1.1.6" apply false
}

subprojects {
    group = "cl.mastermartini.club"
    version = "0.1.0"
    repositories { mavenCentral() }

    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "jacoco")

    extensions.configure<io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension> {
        imports { mavenBom("org.springframework.boot:spring-boot-dependencies:3.3.5") }
    }
    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> { jvmToolchain(17) }
    tasks.withType<Test> { useJUnitPlatform() }

    dependencies {
        "implementation"("org.jetbrains.kotlin:kotlin-reflect")
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
        "testImplementation"("io.mockk:mockk:1.13.12")
    }
}

val servicios = listOf("usuarios-service", "catalogo-service", "pedidos-service", "videos-service")
configure(subprojects.filter { it.name in servicios }) {
    apply(plugin = "org.springframework.boot")
    apply(plugin = "org.jetbrains.kotlin.plugin.jpa")
    apply(plugin = "jacoco")
    tasks.named<Jar>("jar") { enabled = false }   // solo el bootJar ejecutable

    dependencies {
        "implementation"(project(":common"))
        "implementation"("org.springframework.boot:spring-boot-starter-web")
        "implementation"("org.springframework.boot:spring-boot-starter-data-jpa")
        "implementation"("org.springframework.boot:spring-boot-starter-security")
        "implementation"("org.springframework.boot:spring-boot-starter-validation")
        "implementation"("org.springframework.boot:spring-boot-starter-actuator")
        "implementation"("com.fasterxml.jackson.module:jackson-module-kotlin")
        "implementation"("org.flywaydb:flyway-core")
        "implementation"("org.flywaydb:flyway-mysql")
        "runtimeOnly"("com.mysql:mysql-connector-j")
        "testImplementation"("org.springframework:spring-test")
    }
}

project(":common") {
    dependencies {
        "api"("org.springframework.boot:spring-boot-starter-web")
        "api"("org.springframework.boot:spring-boot-starter-security")
        "api"("io.jsonwebtoken:jjwt-api:0.12.6")
        "runtimeOnly"("io.jsonwebtoken:jjwt-impl:0.12.6")
        "runtimeOnly"("io.jsonwebtoken:jjwt-jackson:0.12.6")
        "api"("com.fasterxml.jackson.module:jackson-module-kotlin")
        "testImplementation"("org.springframework:spring-test")
    }
}

project(":usuarios-service") {
    dependencies { "implementation"("org.springframework.boot:spring-boot-starter-mail") }
}

// Cobertura: mínimo 80% por servicio, sin contar configuración, DTO ni la clase Application (ver diseño).
configure(subprojects.filter { it.name in servicios }) {
    val sinCobertura = listOf("**/config/**", "**/dto/**", "**/entidades/**", "**/repos/**", "**/*Application*")
    tasks.withType<JacocoReport> {
        reports { xml.required.set(true) }
        classDirectories.setFrom(files(classDirectories.files.map { fileTree(it) { exclude(sinCobertura) } }))
    }
    tasks.withType<JacocoCoverageVerification> {
        classDirectories.setFrom(files(classDirectories.files.map { fileTree(it) { exclude(sinCobertura) } }))
        violationRules { rule { limit { minimum = "0.80".toBigDecimal() } } }
    }
    tasks.named("jacocoTestReport") { dependsOn("test") }
    tasks.named("jacocoTestCoverageVerification") { dependsOn("test") }
    tasks.named("check") { dependsOn("jacocoTestCoverageVerification") }
}
