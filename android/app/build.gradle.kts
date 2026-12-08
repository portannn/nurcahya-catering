plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.uts.nurcahyacatering"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.uts.nurcahyacatering"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Alamat server API (harus diakhiri "/").
        // - Emulator Android Studio : http://10.0.2.2:3000/api/  (10.0.2.2 = alias ke laptop)
        // - HP asli (satu Wi-Fi)    : ganti dengan IP laptop, mis. http://192.168.1.10:3000/api/
        //   (cek IP lewat `ipconfig`, atau lihat teks "Jaringan:" saat `npm run dev` di folder api)
        // Alamat file upload (foto menu) diturunkan dari BASE_URL di kode, jadi cukup ubah di sini.
        buildConfigField("String", "BASE_URL", "\"http://192.168.1.65:3000/api/\"")
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    // Jaringan: Retrofit + Gson + log OkHttp
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    // Coroutines + ViewModel/LiveData
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    // Penyimpanan token lokal
    implementation(libs.androidx.datastore.preferences)
    // Menampilkan gambar dari URL
    implementation(libs.glide)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}