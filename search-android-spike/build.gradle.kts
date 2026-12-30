plugins {
    kotlin("multiplatform") version "2.4.10"
    id("com.android.kotlin.multiplatform.library") version "9.1.1"
}

kotlin {
    android {
        namespace = "il.co.hershaleh.search.spike"
        compileSdk = 36
        minSdk = 26
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation("org.gnit.lucene-kmp:lucene-kmp-core:10.2.0-alpha14")
            implementation("org.gnit.lucene-kmp:lucene-kmp-analysis-hebmorph:10.2.0-alpha14")
            implementation("org.gnit.lucene-kmp:lucene-kmp-queryparser:10.2.0-alpha14")
        }
    }
}
