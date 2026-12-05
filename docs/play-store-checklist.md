# Lista para publicar EVOLVE en Google Play

## Antes de subir
- [ ] Crear el keystore (una sola vez) y guardarlo con respaldo fuera del repo:
      `keytool -genkeypair -v -keystore evolve-release.jks -alias evolve -keyalg RSA -keysize 2048 -validity 10000`
- [ ] Crear `keystore.properties` en la raíz (ya está en `.gitignore`):
      `storeFile=../evolve-release.jks`, `storePassword=...`, `keyAlias=evolve`, `keyPassword=...`
- [ ] Subir `versionCode` en `app/build.gradle.kts` en cada publicación.
- [ ] `gradlew.bat bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`
- [ ] Activar **Play App Signing** al crear la app en Play Console.
- [ ] Publicar la carpeta `docs/` (GitHub Pages) y confirmar que `PRIVACY_POLICY_URL` y
      `DELETE_ACCOUNT_URL` en `ApiConfig.kt` apuntan a las URLs reales.
- [ ] Reemplazar `CORREO_DE_CONTACTO` en `docs/*.html`.
- [ ] **Implementar en el backend `DELETE /api/v1/profile`** (ver abajo). Sin esto, "Eliminar cuenta" falla.
- [ ] Probar el AAB en un dispositivo real (login, planes, entrenar, eliminar cuenta).
- [ ] Si la cuenta de desarrollador es personal y nueva: prueba cerrada con 12 testers durante 14 días antes de producción.

## Contrato del endpoint de borrado de cuenta (backend)
`DELETE /api/v1/profile` con `Authorization: Bearer <accessToken>`.
- Borra al usuario y en cascada: planes, días, ejercicios del plan, entrenamientos, series, sesiones y refresh tokens.
- Respuesta `204 No Content`. `401` si el token no es válido.
- El token queda inválido tras el borrado.

## Ficha de la tienda
- Nombre: EVOLVE · Categoría: Salud y bienestar · Sin anuncios · Gratuita.
- Gráficos: ícono 512×512 PNG, gráfico de funciones 1024×500 y mínimo 2 capturas de teléfono (idealmente también tableta de 7" y 10").
- URL de política de privacidad: la de `docs/privacidad.html` ya publicada.

## Contenido de la app
- **Anuncios:** no contiene.
- **Clasificación de contenido:** cuestionario IARC; sin violencia, sin contenido sexual, sin compras.
- **Público objetivo:** 13+ (no dirigida a niños).
- **Apps de salud:** declarar que es de fitness; no es un dispositivo médico ni da consejo médico.
- **Acceso a la app:** proporcionar una cuenta de prueba (la app requiere iniciar sesión).

## Seguridad de los datos (Data safety)
| Categoría | Recopilado | Compartido | Obligatorio | Finalidad |
|---|---|---|---|---|
| Info personal: nombre, correo | Sí | No | Sí | Funcionalidad de la app, gestión de cuenta |
| Salud y fitness: peso, estatura, entrenamientos | Sí | No | Peso/estatura opcionales; entrenamientos sí | Funcionalidad de la app |
| Identificadores de dispositivo / publicidad | No | — | — | — |
| Ubicación, contactos, fotos, archivos | No | — | — | — |

- Datos cifrados en tránsito: **Sí** (HTTPS).
- El usuario puede solicitar el borrado: **Sí** (en la app y por la web).
- En «Eliminación de cuenta» usar la URL de `eliminar-cuenta.html`.

## Ya resuelto en el código
- targetSdk 35, minify + shrinkResources con reglas ProGuard, `allowBackup=false` + reglas de extracción, tráfico en claro bloqueado.
- Accesibilidad: objetivos táctiles de 48 dp, descripciones de contenido, gráfico con descripción, tema claro/oscuro, ancho máximo en tabletas.
- Texto en `strings.xml` (es-MX).
