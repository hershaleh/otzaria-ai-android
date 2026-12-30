plugins {
    id("com.android.application") version "9.1.1"
}

android {
    namespace = "il.co.hershaleh.search.runtime"
    compileSdk = 36

    defaultConfig {
        applicationId = "il.co.hershaleh.search.runtime"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("org.gnit.lucene-kmp:lucene-kmp-core:10.2.0-alpha14")
    implementation("org.gnit.lucene-kmp:lucene-kmp-analysis-hebmorph:10.2.0-alpha14")
    implementation("org.gnit.lucene-kmp:lucene-kmp-queryparser:10.2.0-alpha14")

    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("junit:junit:4.13.2")
}
