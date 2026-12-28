plugins {
	java
	id("org.springframework.boot") version "4.1.1"
	id("io.spring.dependency-management") version "1.1.7"
}

group = "io.github.xandergi"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(17)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-kafka")
	implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("org.springframework.boot:spring-boot-starter-jackson")
	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")
	testImplementation("org.springframework.boot:spring-boot-starter-kafka-test")
	testImplementation("org.springframework.boot:spring-boot-starter-restclient-test")
	testCompileOnly("org.projectlombok:lombok")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
	testAnnotationProcessor("org.projectlombok:lombok")
}

tasks.withType<Test> {
	useJUnitPlatform()
}

tasks.named<Jar>("jar") {
    enabled = false
}

tasks.named<Test>("test") {
    useJUnitPlatform {
        excludeTags("live-llm")
    }
}

tasks.register<Test>("liveLlmTest") {
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath

    doFirst {
        val apiKey = System.getenv("GEMINI_API_KEY")
        val geminiModel = System.getenv("GEMINI_MODEL")

        if (apiKey.isNullOrBlank()) {
            throw GradleException("Environment variable GEMINI_API_KEY is missing or blank.")
        }

        if (geminiModel.isNullOrBlank()) {
            throw GradleException("Environment variable GEMINI_MODEL is missing or blank.")
        }
    }

    useJUnitPlatform {
        includeTags("live-llm")
    }
}