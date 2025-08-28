plugins {
    id("java")
}

group = "dev.onechris.bahnscraping"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // https://mvnrepository.com/artifact/org.seleniumhq.selenium/selenium-java
    implementation("org.seleniumhq.selenium:selenium-java:4.34.0")

    // jsoup HTML parser library @ https://jsoup.org/
    implementation("org.jsoup:jsoup:1.21.2")

    // printing to CSV using apache-commons-csv
    implementation("org.apache.commons:commons-csv:1.14.1")

    // Java data class -> gson conversion
    implementation("com.google.code.gson:gson:2.13.1")

    // quality-of-life annotations generating java boilerplate code
    compileOnly("org.projectlombok:lombok:1.18.38")
    annotationProcessor("org.projectlombok:lombok:1.18.38")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
}

tasks.test {
    useJUnitPlatform()
}