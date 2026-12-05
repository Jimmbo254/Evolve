# Front: confirmación de correo y recuperación de contraseña

Cambios del backend (`C:\back_evolve`) que **rompen el flujo de registro actual** de la app. Base de la API: `/api/v1`. Errores siempre como `{ "error": { "code", "message", "details" } }`.

---

## 1. Registro con confirmación de correo (CAMBIO QUE ROMPE)

La cuenta **ya no se crea al registrarse**. Se crea cuando el usuario toca el enlace que llega a su correo.

### `POST /auth/register`

Cuerpo (igual que antes): `{ email, password (8-128), name, timezone? }`

| Código | Significado |
|---|---|
| `202` | Se envió el correo. **No hay tokens ni `user`.** Cuerpo: `{ "data": { "verificationRequired": true, "email": "..." } }` |
| `400` | Validación |
| `409 EMAIL_TAKEN` | Ya existe una cuenta confirmada con ese email |
| `429` | Rate limit (10 por 15 min por IP en auth) |

Antes devolvía `201` con `accessToken`/`refreshToken`/`user`; **la app ya no debe guardar sesión tras registrarse**. Debe mostrar una pantalla tipo «Revisa tu correo (`email`) y toca el enlace para confirmar tu cuenta», con un botón **Reenviar correo** y un botón **Ya confirmé, iniciar sesión**.

Volver a llamar a `register` con el mismo email (aún sin confirmar) reemplaza los datos pendientes y envía un correo nuevo; el enlace anterior deja de servir.

### El enlace del correo

Apunta a una página web del propio backend: `https://back-evolve-yn3t.onrender.com/auth/verify-email?token=...`. Al abrirla crea la cuenta y muestra «Correo confirmado. Vuelve a la app e inicia sesión». **No requiere deep links ni cambios en el manifiesto**; el usuario regresa a la app y hace login normal.

- Vence a las **24 horas**; de un solo uso.
- Si está vencido o ya usado, la página muestra el error y el usuario debe pedir otro correo.

### Login antes de confirmar

`POST /auth/login` devuelve `401 INVALID_CREDENTIALS` si el correo aún no se confirmó (la cuenta no existe todavía). Sugerencia de UX: si el login falla justo después de registrarse, ofrecer «¿No confirmaste tu correo? Reenviar».

### `POST /auth/resend-verification`

Cuerpo: `{ "email": "..." }` → siempre `202 { "data": { "sent": true } }` (no revela si el email tiene registro pendiente). Genera un enlace nuevo e invalida el anterior. Sin límite propio más allá del rate limit de auth (10 / 15 min / IP); deshabilitar el botón unos 60 s tras pulsarlo.

### `POST /auth/verify-email` (opcional, para deep links)

Solo se necesita si más adelante se quiere abrir la app directamente desde el correo. Cuerpo `{ "token": "..." }` → `201` con `{ accessToken, refreshToken, tokenType, expiresIn, user }` (inicia sesión directo, igual que el antiguo `register`), `400 INVALID_VERIFICATION_TOKEN` si es inválido/vencido, `409 EMAIL_TAKEN`. Para usarlo, definir en el servidor `EMAIL_VERIFICATION_URL=evolve://verify-email` y registrar ese deep link en la app. **El flujo por defecto (página web) no lo necesita.**

---

## 2. Recuperar contraseña

Los endpoints ya existían; lo nuevo es que el enlace del correo ahora abre una **página web con formulario** del backend, así funciona en cualquier cliente de correo (antes era `evolve://reset-password`, que los correos no vuelven clicable).

### Pantalla «Olvidé mi contraseña»

`POST /auth/forgot-password` con `{ "email": "..." }` → siempre `202 { "data": { "sent": true } }`, exista o no el email. Mostrar «Si el correo está registrado, te enviamos un enlace». Rate limit 10 / 15 min / IP.

### El enlace del correo

`https://back-evolve-yn3t.onrender.com/auth/reset-password?token=...` → formulario HTML para elegir la nueva contraseña (8-128 caracteres). Vence a los **30 minutos**, un solo uso. Al terminar muestra «Contraseña actualizada» y el usuario vuelve a la app a iniciar sesión.

Al cambiarla se **revocan todas las sesiones**: cualquier `refresh` posterior devuelve `401`, así que la app debe mandar al login si recibe 401 en refresh.

### Alternativa con pantalla propia en la app (opcional)

Si se prefiere un formulario nativo: poner `PASSWORD_RESET_URL=evolve://reset-password` en el servidor, registrar el deep link y llamar `POST /auth/reset-password` con `{ token, password }` → `204`, o `400 INVALID_RESET_TOKEN`. No es necesario para el flujo por defecto.

---

## 3. Checklist del front

- [ ] `register`: tratar `202` como éxito, **no** guardar tokens, navegar a la pantalla «Revisa tu correo».
- [ ] Pantalla «Revisa tu correo» con botón **Reenviar** (`resend-verification`) y **Ir a iniciar sesión**.
- [ ] Manejar `409 EMAIL_TAKEN` y `429` en el registro.
- [ ] En login, mensaje útil ante `401` tras registrarse (posible correo sin confirmar).
- [ ] Pantalla «Olvidé mi contraseña» que llame `forgot-password` y muestre el mensaje genérico.
- [ ] Enlace «¿Olvidaste tu contraseña?» en el login.
- [ ] Ya no se necesitan deep links para estos dos flujos.

## 4. Para el entorno de desarrollo

Fuera de producción (`NODE_ENV != production`) las respuestas de `register`, `resend-verification` y `forgot-password` incluyen `debugVerificationToken` / `debugResetToken` y, sin `RESEND_API_KEY`, el correo se imprime en el log del servidor. **No depender de esos campos en la app**: no existen en producción.

## 5. Configuración del servidor (Render) para que lleguen los correos

| Variable | Valor |
|---|---|
| `RESEND_API_KEY` | API key de Resend. **Sin ella no se envía ningún correo** y el registro nunca podrá confirmarse |
| `MAIL_FROM` | Remitente de un dominio verificado en Resend (con el remitente de prueba `onboarding@resend.dev` Resend solo entrega al correo dueño de la cuenta) |
| `PUBLIC_URL` | `https://back-evolve-yn3t.onrender.com` (ya en `render.yaml`) |

Hay que ejecutar la migración `003_email_verification.sql` (ocurre sola: `npm run db:migrate` corre en el arranque). Las cuentas ya existentes siguen funcionando sin confirmar nada.
