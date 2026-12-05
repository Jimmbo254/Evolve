# Backend: lo que falta agregar para publicar EVOLVE en Google Play

Repo del backend: `C:\back_evolve` (Express 5 + TypeScript + Postgres). Revisado contra el commit `a58da52`.

Google Play exige que las apps con cuentas permitan **borrar la cuenta y sus datos desde la app**. La app Android ya tiene el botón **Perfil → Eliminar cuenta** y llama a `DELETE /api/v1/profile`, pero ese endpoint **no existe** todavía (hoy `src/routes/profile.ts` solo tiene `GET` y `PATCH`). Hasta que se agregue, la app mostrará un error al intentar borrar la cuenta.

---

## 1. Obligatorio: `DELETE /api/v1/profile`

### Contrato

| | |
|---|---|
| Ruta | `DELETE /api/v1/profile` |
| Auth | `Authorization: Bearer <accessToken>` (`authRequired`) |
| Cuerpo | ninguno |
| Éxito | `204 No Content`, sin cuerpo |
| Errores | `401 UNAUTHORIZED` (token ausente o inválido), `404 USER_NOT_FOUND` (el usuario ya no existe) |

La app interpreta cualquier `2xx` como éxito y entonces borra sus tokens locales; ante un error conserva la sesión y muestra el mensaje.

### Implementación

Todas las tablas que cuelgan del usuario ya tienen `ON DELETE CASCADE` hacia `users` (`refresh_tokens`, `plans`, `workouts`, `password_reset_tokens`, y por ellas `plan_days`, `plan_exercises` y `workout_sets`). **No hace falta migración**: basta borrar la fila de `users`.

En `src/routes/profile.ts`, antes de `export const profileRouter`:

```ts
router.delete('/', authRequired, async (req, res) => {
  const userId = currentUserId(req);
  const result = await query('DELETE FROM users WHERE id = $1', [userId]);
  if (result.rowCount === 0) {
    throw new HttpError(404, 'USER_NOT_FOUND', 'Usuario no encontrado');
  }
  res.set('Cache-Control', 'private, no-store');
  res.status(204).end();
});
```

Comprobar que `query` devuelve `rowCount` (viene de `pg`); si el wrapper de `src/db.ts` no lo expone, usar `RETURNING id` y revisar `rows.length`.

### Consideraciones

- **Access token ya emitido:** `authRequired` solo verifica la firma del JWT, así que el token seguirá siendo "válido" hasta que expire. No es un problema: cualquier ruta que lea al usuario responderá `404`, y el refresh token se elimina por cascada, por lo que no se puede renovar.
- **Rate limit:** ya aplica `apiLimiter` (120/min) a todo `/api`. No se requiere un limitador adicional.
- **CORS:** `DELETE` ya está en `methods` (`src/app.ts`).
- **Reautenticación (opcional):** si se quiere pedir la contraseña antes de borrar, aceptar `{ "password": "..." }` en el cuerpo y verificarla con `verifyPassword`. La app actual **no** envía contraseña; si se agrega este requisito, avisar para actualizar el cliente.
- **Borrado inmediato y definitivo:** la política de privacidad publicada dice que se borran cuenta, planes, entrenamientos y progreso de forma permanente. Si se prefiere un borrado diferido (soft delete), hay que cambiar el texto de `docs/privacidad.html` y `docs/eliminar-cuenta.html`.

### Tests

En `test/api.test.ts` (requiere `TEST_DATABASE_URL`, ver `npm run test:db`), agregar un caso con el helper `api` existente:

1. Registrar un usuario, crear un plan y un entrenamiento.
2. `DELETE /api/v1/profile` → `204`.
3. `GET /api/v1/profile` con el mismo access token → `404`.
4. `POST /api/v1/auth/refresh` con el refresh token anterior → `401`.
5. Verificar en la base que no quedan filas en `plans`, `workouts` ni `refresh_tokens` de ese `user_id`.
6. `DELETE /api/v1/profile` sin token → `401`.

### OpenAPI

En `openapi.yaml`, bajo `/api/v1/profile` (después de `patch`):

```yaml
    delete:
      tags: [Perfil]
      summary: Eliminar la cuenta y todos sus datos
      description: >
        Borra de forma permanente el usuario y, en cascada, sus planes,
        entrenamientos, series, sesiones y tokens. Requerido por Google Play.
      security: [{ bearerAuth: [] }]
      responses:
        '204': { description: Cuenta eliminada }
        '401': { $ref: '#/components/responses/Unauthorized' }
        '404': { $ref: '#/components/responses/NotFound' }
```

Y documentarlo también en el README del backend / guía de integración.

---

## 2. Opcional pero recomendado: servir las páginas legales desde el propio backend

Play necesita **URLs públicas** para la política de privacidad y para la página de borrado de cuenta. Los HTML ya están hechos en `C:\Evolve\docs\` (`privacidad.html`, `eliminar-cuenta.html`, `estilo.css`). Se pueden publicar en GitHub Pages **o** servirse desde este backend, lo que evita depender de otro servicio:

1. Copiar los tres archivos a `C:\back_evolve\public\legal\`.
2. En `src/app.ts`, junto al `express.static` de `/media`:

```ts
app.use('/legal', express.static(path.join(config.publicDir, 'legal'), { maxAge: '1h', extensions: ['html'] }));
```

   (importar `path` de `node:path`). Quedan en `https://back-evolve-yn3t.onrender.com/legal/privacidad` y `/legal/eliminar-cuenta`.
3. Ajustar `helmet` si bloquea el CSS (no debería: los estilos son un archivo propio, sin inline ni terceros).
4. La app ya muestra la política dentro de la app (`PrivacyPolicyScreen`); la URL pública solo se usa en la ficha de Play. Si se elige esta opción, actualizar `DELETE_ACCOUNT_URL` en `app/src/main/java/com/evolve/app/data/api/ApiConfig.kt`.

**Limitación:** el plan gratuito de Render duerme tras 15 min sin tráfico; la primera visita de un revisor de Play a la política podría tardar hasta un minuto. GitHub Pages no tiene ese problema, así que es preferible si no hay otra razón para alojarlo en Render.

---

## 3. Antes de publicar, en los HTML legales

- Reemplazar `CORREO_DE_CONTACTO` por un correo real en `privacidad.html` y `eliminar-cuenta.html`.
- Confirmar que lo que dicen coincide con el comportamiento real del backend (borrado inmediato, sin analítica de terceros, alojamiento en Render, correo transaccional solo para recuperar la contraseña vía `src/mailer.ts`; si el proveedor de correo es un tercero, mencionarlo en la sección "Con quién se comparten").

---

## Resumen de cambios

| Cambio | Archivo(s) | Obligatorio |
|---|---|---|
| `DELETE /api/v1/profile` | `src/routes/profile.ts` | Sí |
| Test del borrado | `test/api.test.ts` | Recomendado |
| Documentar el endpoint | `openapi.yaml`, README | Recomendado |
| Servir `/legal` | `src/app.ts`, `public/legal/*` | No (alternativa: GitHub Pages) |
| Correo real en los HTML | `docs/*.html` | Sí |
