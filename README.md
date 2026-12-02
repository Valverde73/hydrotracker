# HydroTrack

Aplicación nativa de Android (**100% offline**, sin backend) para el seguimiento científico de la hidratación diaria, construida en **Kotlin** con **Jetpack Compose**, **Material 3 (Material You)**, **Room (KSP)**, **Jetpack DataStore**, **Jetpack Glance** y **WorkManager**.

## Características principales

### Fase 1 — Core e Hidratación Científica (BHI)
- **Arquitectura MVVM limpia:** `UI (Compose)` → `ViewModel (StateFlow)` → `Repository` → `Room / DataStore`.
- **Cálculo personalizado del objetivo diario (`CalculateDailyGoalUseCase`):**
  - Fórmula basal configurable (`pesoKg × mlPerKgFactor`, con suelo mínimo opcional `minFloorMl`).
  - Modificadores diarios independientes para **Día de entreno** (`+500 ml` por defecto) y **Calor** (`+350 ml` por defecto) sin alterar días pasados.
- **Índice de Hidratación por Bebida (BHI — Maughan et al.):**
  - Categorías integradas: `AGUA` (`1.00`), `TE_INFUSION` (`0.95`), `CAFE` (`0.90`), `ISOTONICA` (`1.15`), `LECHE_BATIDO` (`1.20`, ajustable entre `0.50` y `1.50`), `ZUMO_NATURAL` (`1.05`) y `REFRESCO` (`0.90`).
  - Pre-carga de 4 presets iniciales y constructor CRUD completo (`DrinkBuilderSheet`) para crear, editar y eliminar bebidas o recetas multi-ingrediente con previsualización en vivo.
- **Pantallas Compose con Material You & Edge-to-Edge:**
  - **Onboarding:** configuración inicial de peso (kg) y factor basal (`30–35 ml/kg`).
  - **Hoy (Home):** anillo de progreso animado en `Canvas` (con soporte >100%), chip de racha diaria, filtros de entreno/calor, cuadrícula adaptativa de ingesta rápida con feedback háptico y `Snackbar` **"Deshacer"** de 5 segundos, y lista de tomas del día.
  - **Histórico:** selector de 7 o 14 días, KPIs y gráfico de barras nativo en `Canvas` comparando hidratación efectiva frente al objetivo.
  - **Ajustes:** edición del perfil con recálculo inmediato del objetivo de hoy.

### Fase 2 — Widget nativo y Notificaciones inteligentes
- **Widget de pantalla de inicio (Jetpack Glance):**
  - Redimensionable (`2x2` y `4x2`) con diseño adaptable a **Material You (Dynamic Color)**.
  - Muestra hidratación efectiva frente al objetivo, barra de progreso, racha actual (`🔥 X días`) y 2 botones de acción directa (**+250 ml** y **+500 ml** de agua) sincronizados bidireccionalmente con Room.
- **Notificaciones inteligentes (WorkManager):**
  - `HydrationReminderWorker` periódico cada 15 minutos que solo notifica si las notificaciones están activas, la hora está dentro de la franja configurada (`08:30–22:00` por defecto), no se ha alcanzado el 100% del objetivo de hoy y ha pasado el intervalo configurado (`60`, `90` o `120` min) desde la última ingesta.
  - Acción rápida **"+250 ml Agua"** directamente desde la notificación (`QuickHydrateNotificationReceiver`) y botón **"Probar notificación"** en Ajustes con gestión de permiso `POST_NOTIFICATIONS` (Android 13+).

## Stack técnico
- **Lenguaje:** Kotlin `2.1.0` (JVM 17)
- **SDK:** `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`
- **UI:** Jetpack Compose (BOM `2025.02.00`), Material 3, Navigation Compose
- **Persistencia:** Room `2.7.1` con **KSP** (`2.1.0-1.0.29`, sin `kapt`), Jetpack DataStore Preferences, Kotlinx Serialization
- **Sistema:** Jetpack Glance `1.1.1`, WorkManager `2.10.0`

## Compilación y pruebas (Windows)
1. Asegúrate de tener `local.properties` en la raíz apuntando a tu Android SDK:
   ```properties
   sdk.dir=C\:\\Users\\<TU_USUARIO>\\AppData\\Local\\Android\\Sdk
   ```
2. Ejecutar pruebas unitarias:
   ```powershell
   .\gradlew.bat testDebugUnitTest
   ```
3. Generar el APK de depuración:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
   El APK se generará en `app\build\outputs\apk\debug\app-debug.apk`.
