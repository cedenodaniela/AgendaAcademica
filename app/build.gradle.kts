import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.agendaacademica"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.agendaacademica"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        // Datos del proyecto de Firebase, leídos de local.properties (no se versiona).
        // Así el repositorio no lleva google-services.json ni claves del proyecto.
        buildConfigField("String", "FIREBASE_APP_ID", "\"${propiedadLocal("firebase.app_id")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${propiedadLocal("firebase.api_key")}\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${propiedadLocal("firebase.project_id")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    debugImplementation(libs.compose.ui.tooling)

    // Servicios en la nube: autenticación y base de datos NoSQL con caché sin conexión.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
}

/** Una clave de local.properties, o vacío si no está. */
fun propiedadLocal(clave: String): String {
    val propiedades = Properties()
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.reader(Charsets.UTF_8).use { propiedades.load(it) }
    return propiedades.getProperty(clave)?.trim().orEmpty()
}
