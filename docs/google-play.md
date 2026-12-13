# Cómo se publicaría en Google Play (lección 7, solo explicación)

Esto **no está activado**. Explica qué faltaría para que cada Release también se subiera a Google Play.

## APK vs AAB

| | APK | AAB (Android App Bundle) |
|---|---|---|
| ¿Se instala directo? | Sí (lo que bajas de la Release) | No |
| ¿Quién lo usa? | Tú, F-Droid, tiendas alternativas | Google Play (obligatorio para apps nuevas) |
| Tamaño en el teléfono | Lleva todo (todas las pantallas y CPUs) | Play genera un APK a medida de cada dispositivo, más pequeño |

El workflow `release.yml` ya genera y firma los dos, y los adjunta a la Release.

## Pasos que faltarían

1. **Cuenta de desarrollador de Google Play.** Pago único de 25 USD y verificación de identidad.
2. **Crear la app en Play Console** con el mismo `applicationId` (`io.github.aloetacmd.pruebasandroid`).
   La primera subida se hace a mano: se sube el `.aab` de una Release desde el navegador.
3. **Play App Signing.** Google guarda la clave final de la app. Nuestro keystore pasa a ser la *clave de subida*
   (*upload key*). Ventaja: si se pierde la clave de subida, Google permite cambiarla. Sin Play, perder el keystore no tiene arreglo.
4. **Cuenta de servicio** en Google Cloud con acceso a la API de Play Console. Su JSON se guardaría como secret
   (`PLAY_SERVICE_ACCOUNT_JSON`), igual que el keystore. Nunca va en el repo.
5. **Un paso más en `release.yml`**, por ejemplo con la acción `r0adkll/upload-google-play`:

   ```yaml
   - name: Subir a Google Play (track interno)
     uses: r0adkll/upload-google-play@v1
     with:
       serviceAccountJsonPlainText: ${{ secrets.PLAY_SERVICE_ACCOUNT_JSON }}
       packageName: io.github.aloetacmd.pruebasandroid
       releaseFiles: PruebasAndroid-${{ github.ref_name }}.aab
       track: internal        # internal -> closed (alpha) -> open (beta) -> production
       status: completed
   ```

   La alternativa es **fastlane** (`fastlane supply --aab ... --track internal`). Hace lo mismo y además gestiona textos y capturas de la ficha.

## Tracks (pistas)

- **internal**: hasta 100 testers, disponible en minutos, sin revisión completa. Es el punto de partida.
- **closed / open testing**: grupos más grandes. Las cuentas personales nuevas deben pasar un periodo de prueba cerrada antes de producción.
- **production**: público. Se puede liberar de forma gradual (por ejemplo al 10 % de los usuarios).

Recuerda: Play rechaza un `versionCode` repetido o menor. Nuestro esquema (major·10000 + minor·100 + patch) siempre sube.
