# Agenda Personal — Proyecto Android Nativo (`com.agendapersonal.app`)

Este directorio contiene el proyecto Android completo en **Kotlin + Jetpack Compose + Room + DataStore + AlarmManager + WorkManager**.

## Opción 1: Compilar el APK desde un teléfono Samsung sin PC (vía GitHub Actions gratis)
1. Descomprime `AgendaPersonal-Completo.zip` en **Mis Archivos** de Samsung (o con **ZArchiver**).
2. Crea un repositorio privado gratuito en GitHub desde Chrome/Samsung Internet y sube el contenido de la carpeta `AgendaPersonalAndroid/` (asegurándote de incluir `.github/workflows/build-apk.yml`).
   - Alternativamente, puedes subirlo rápido desde **Termux** con `git init && git add . && git commit -m "init" && git push`.
3. En tu repositorio de GitHub en el navegador del móvil, abre la pestaña **Actions → Compilar APK Agenda Personal → Run workflow**.
4. Cuando termine (~3 minutos), descarga el artefacto **AgendaPersonal-Debug-APK**, descomprime `app-debug.apk` y tócalo para instalarlo en tu Samsung (autorizando *Instalar aplicaciones desconocidas* cuando One UI lo solicite).

## Opción 2: Compilar localmente en tu teléfono Samsung (Termux / AndroidIDE)
- Con **AndroidIDE** (instalado desde GitHub Releases / F-Droid, requiere Android 8+ y suficiente RAM libre): abre la carpeta `AgendaPersonalAndroid/`, espera la sincronización de Gradle y ejecuta **Build Debug APK**.
- Si deseas correr `AgendaPersonalBackend` en tu mismo Samsung: instala **Termux** (desde F-Droid/GitHub), ejecuta `pkg install nodejs-lts`, entra a `AgendaPersonalBackend/`, crea `.env` con tu `GEMINI_API_KEY`, ejecuta `npm install && npm start` y en la app Android configura **Ajustes → URL del servidor seguro de IA** en `http://127.0.0.1:3000`.

## Opción 3: Compilar en computadora con Android Studio
1. Abrir `AgendaPersonalAndroid/` en **Android Studio** (SDK 35 + JDK 17).
2. Ejecutar `./gradlew test` (o `gradle test`) y **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## Módulos implementados
- `MainActivity.kt`, `AgendaPersonalApp.kt`, `di/AppContainer.kt`
- `ui/navigation/AgendaNavHost.kt`, `ui/components/TtsMiniPlayerBar.kt`
- `data/model/AgendaModels.kt`, `data/local/AgendaDatabase.kt`, `data/local/Daos.kt`, `data/local/PreferencesDataStore.kt`, `data/repository/Repositories.kt`
- `alarm/AlarmPolicy.kt`, `alarm/AlarmScheduler.kt`, `alarm/AlarmReceiver.kt`, `alarm/AlarmActionReceiver.kt`, `alarm/BootReceiver.kt`, `alarm/AlarmSyncWorker.kt`, `alarm/AlarmActivity.kt`
- `audio/SpeechToTextManager.kt`, `audio/TextToSpeechManager.kt`
- `ai/AiProvider.kt`, `ai/IsoDateParser.kt`
- `security/InputValidator.kt`, `security/SecurityManager.kt`
- `ui/viewmodel/ViewModels.kt` y `ui/screens/` (Inicio, Agenda, Apuntes, Asistente IA, Cursos, Biblioteca, Devocional, Ajustes)
- `app/src/test/java/com/agendapersonal/app/`: `AlarmPolicyTest.kt`, `BackupAndValidationTest.kt`, `AssistantDateParsingAndCourseTest.kt`
