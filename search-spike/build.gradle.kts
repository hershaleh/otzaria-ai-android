plugins {
    kotlin("jvm") version "2.4.0"
}

dependencies {
    implementation("org.gnit.lucene-kmp:lucene-kmp-core:10.2.0-alpha14")
    implementation("org.gnit.lucene-kmp:lucene-kmp-analysis-hebmorph:10.2.0-alpha14")
    implementation("org.gnit.lucene-kmp:lucene-kmp-queryparser:10.2.0-alpha14")

    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.11.4")
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}
