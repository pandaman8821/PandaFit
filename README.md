# PandaFit

App de fitness para Android con pulsera inteligente (compatible DaFit / Moyoung) y entrenador personal con IA.

- Pasos, sueño con fases, pulso, presión arterial, SpO2 e hidratación.
- Clima de tu ciudad con consejo para entrenar.
- Entrenamientos con GPS, mapa, voz del entrenador y pausa automática.
- Asistente IA "Panda" (Gemini, OpenAI, DeepSeek o Claude con tu propia clave), con memoria y voz natural.
- Logros, retos semanales, análisis del sueño, informe PDF para el médico, copia de seguridad y Health Connect.
- En español, inglés, portugués, francés, italiano y alemán (según el idioma del teléfono).
- Estatura en el perfil: distancia de los pasos con tu zancada real e IMC.

## Capturas

| Inicio | Entrenar | Asistente IA | Salud |
|:---:|:---:|:---:|:---:|
| <img src="capturas/01-inicio.png" width="200"> | <img src="capturas/02-entrenar.png" width="200"> | <img src="capturas/03-asistente-ia.png" width="200"> | <img src="capturas/04-salud.png" width="200"> |

| Perfil | Metas y conexiones | Tus datos e IA |
|:---:|:---:|:---:|
| <img src="capturas/05-perfil.png" width="200"> | <img src="capturas/06-metas-y-conexiones.png" width="200"> | <img src="capturas/07-datos-e-ia.png" width="200"> |

## Descarga
Las versiones (APK) están en **[Releases](../../releases)**.

Desde la 0.3.10 los APK van en modo final y con firma propia, así que se instalan como una app nueva al lado de la anterior. Para pasar tus datos: haz una copia de seguridad en la app vieja, restáurala en la nueva, vuelve a poner tus claves de IA y borra la vieja solo cuando compruebes que está todo.

## Privacidad
Tus datos se guardan en el teléfono y las claves de IA, cifradas. Si usas el asistente con tu clave, el proveedor que elijas recibe lo que escribes y los datos de salud que necesita. El detalle está en la [política de privacidad](PRIVACIDAD.md).

## Dos versiones
| Versión | Qué lleva |
|---|---|
| `completa` | La de siempre: incluye las librerías de Firebase, sin nube configurada, y ubicación de Google Play Services. |
| `fdroid` | 100 % software libre para F-Droid: sin Firebase ni Google Play Services, sin nube y con la ubicación propia de Android. |

Solo cambia `app/src/<versión>/java/com/pandafit/app/servicios/ServiciosSabor.kt`; el resto del código es común.

## Compilar
Requiere JDK 17 o superior y el SDK de Android (compileSdk 36).

```
./gradlew :app:assembleCompletaDebug     # versión completa
./gradlew :app:assembleCompletaRelease   # versión completa final (sin firmar)
./gradlew :app:assembleFdroidRelease     # versión F-Droid final (sin firmar)
./gradlew :app:testCompletaDebugUnitTest # pruebas
```

La ficha para F-Droid está en `fastlane/metadata/android` y la receta en `fdroid/com.pandafit.app.yml`.

## Licencia
[GPL-3.0](LICENSE).
