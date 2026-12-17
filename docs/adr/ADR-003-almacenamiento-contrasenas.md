# ADR-003 · Almacenamiento de contraseñas con Argon2id

**Estado:** aceptado  
**Fecha:** 2026-12-10  
**Cambios:** 2026-12-14, nombres y ubicación según el scaffold de [ADR-004](ADR-004-estructura-scaffold-backend.md) (el puerto `PasswordHasherPort` pasa a ser el gateway `PasswordHasherGateway`); la decisión no cambia. 2026-12-15, el hash de los enlaces de contraseña se adelanta a `FR-ACC-009` ([ADR-006](ADR-006-administrador-inicial-y-enlaces.md#3-enlaces-de-contraseña)). 2026-12-15, [ADR-007](ADR-007-modelo-por-tipo-de-pieza.md) renombra el gateway a `PasswordHasherService` (en `model.access.gateways.service`) y `RawPassword` a `RawPasswordValue` (`record` en `model.access.value`); la decisión no cambia. 2026-12-17, el inicio de sesión de `FR-ACC-001` comprueba la contraseña con `passwordMatchesHash` y, si el correo no tiene cuenta, la compara contra un hash Argon2id fijo con los mismos parámetros, para que el tiempo no delate qué correos existen ([ADR-009](ADR-009-autenticacion-y-sesion.md#4-inicio-de-sesión-fr-acc-001)).  
**Requisitos relacionados:** [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial), [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

`NFR-SEC-001` pide guardar las contraseñas con un hash adecuado y que nunca queden en texto plano ni en los logs. [MODELO-LOGICO](../MODELO-LOGICO.md) ya prevé `User.passwordHash` y prohíbe guardar la contraseña. [PROJECT_RULES](../PROJECT_RULES.md) deja la autenticación para un ADR; este solo decide **cómo se guarda y se comprueba una contraseña**. La sesión, los tokens y el inicio de sesión quedan para el ADR de autenticación y sesión, antes de `FR-ACC-001` (hoy [ADR-009](ADR-009-autenticacion-y-sesion.md)).

Lo que pesa en la decisión:

- Si alguien roba la base de datos, no debe poder recuperar las contraseñas ni probar millones por segundo.
- El backend es reactivo (WebFlux): un cálculo pesado en el event loop frena a todos los usuarios ([BlockHound](../GUIA-SENIOR.md#22-blockhound) lo detecta en las pruebas).
- Son de 10 a 30 usuarios a la vez (`NFR-OPS-003`): un inicio de sesión puede tardar decenas de milisegundos sin problema.
- Los parámetros recomendados suben con los años; deben poder cambiarse sin obligar a nadie a crear otra contraseña.

## Decisión

### 1. Algoritmo: Argon2id con los mínimos de OWASP

| Parámetro | Valor |
|---|---|
| Variante | Argon2id, versión 19 |
| Memoria | 19 MiB (19.456 KiB) |
| Iteraciones | 2 |
| Paralelismo | 1 hilo |
| Sal | 16 bytes aleatorios por hash |
| Largo del hash | 32 bytes |

Son los mínimos de la [guía de OWASP para almacenar contraseñas](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html). El hash se guarda en el formato estándar, que incluye algoritmo, parámetros y sal: `$argon2id$v=19$m=19456,t=2,p=1$<sal>$<hash>`. Por eso un hash viejo se sigue comprobando con sus propios parámetros aunque se suban más adelante.

### 2. Implementación

- `Argon2PasswordEncoder` de **Spring Security Crypto**, con **BouncyCastle** para el cálculo. Solo se agrega la parte de criptografía, no la configuración de seguridad ni los filtros web de Spring Security.
- En el módulo `access`: el gateway `PasswordHasherService` (`hash` y `matches`, con `Mono`), en `model.access.gateways.service`, y el adaptador `Argon2PasswordHasherAdapter`, en `drivenadapter.argon2.access` (subproyecto `:password-hasher`, [ADR-004](ADR-004-estructura-scaffold-backend.md)). Los casos de uso que creen o comprueben contraseñas (`FR-ACC-009`, `FR-ACC-002`, `FR-ACC-001`) usan el puerto, no el algoritmo.
- El cálculo corre en `Schedulers.boundedElastic()`: consume CPU y lee la fuente de aleatoriedad del sistema, que es una llamada bloqueante.
- Un hash ausente, dañado o de otro algoritmo nunca coincide.

### 3. La contraseña no llega a los logs

- La contraseña viaja dentro del modelo como `RawPasswordValue`, cuyo texto siempre es `***`. Así, imprimir un comando o un error que la contenga no la muestra.
- Como red de seguridad, `logback-spring.xml` reemplaza el conversor del mensaje (`%m`, `%msg` y `%message`) por `SensitiveDataMaskingConverter`, que oculta el valor de todo campo cuyo nombre contiene "password" en las formas `nombre=valor`, `nombre: valor` y `"nombre":"valor"`.
- La configuración repite la salida por consola de Spring Boot (`defaults.xml` y `console-appender.xml`).

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| bcrypt | Sigue siendo aceptable, pero solo usa la contraseña hasta 72 bytes y no exige memoria, así que es más barato de atacar con tarjetas gráficas. OWASP lo deja para sistemas heredados. |
| scrypt | Exige memoria como Argon2id, pero sus parámetros son menos claros y OWASP lo pone en segundo lugar. |
| PBKDF2 | Solo exige tiempo de CPU; OWASP lo recomienda cuando hace falta certificación FIPS, que aquí no aplica. |
| SHA-256 con sal | Es rápido a propósito: permite probar miles de millones de contraseñas por segundo. No es un hash de contraseñas. |
| Cifrar la contraseña | Si se filtra la llave, se recuperan todas. Un hash no tiene llave que robar. |
| `DelegatingPasswordEncoder` con prefijo `{argon2}` | Sirve para migrar entre algoritmos. Hoy no hay contraseñas viejas, y el formato de Argon2 ya guarda sus parámetros. Se puede agregar si algún día se cambia de algoritmo. |
| Solo `RawPasswordValue`, sin filtro en los logs | Protege la contraseña en el modelo, pero no un DTO, un mapa o un JSON escrito en el log por error. El filtro cuesta poco y cubre esos casos. |

## Consecuencias

**Positivas**

- Una base robada no revela contraseñas, y cada intento de adivinar cuesta 19 MiB y decenas de milisegundos.
- Los parámetros se pueden subir sin romper las contraseñas que ya existen.
- Los casos de uso no conocen el algoritmo: dependen de `PasswordHasherService`.

**Negativas y riesgos**

- Cada hash ocupa 19 MiB mientras se calcula. Con 30 inicios de sesión simultáneos serían unos 570 MiB por un instante; con el tráfico esperado no ocurre, pero se revisa en `NFR-OPS-003`.
- El filtro de logs no oculta las trazas de excepciones ni una contraseña escrita en un campo con otro nombre. La primera protección sigue siendo no escribirla nunca en el log.
- El filtro solo oculta la primera palabra de un valor sin comillas que tenga espacios (`password=dos palabras`).
- Si se configura un log a archivo (`logging.file.name`), hay que agregar su appender en `logback-spring.xml`, porque el archivo de configuración reemplaza el de Spring Boot.

## Seguimiento

- Plan de implementación: [NFR-SEC-001, backend](../planes/NFR-SEC-001-backend.md) y [NFR-SEC-001, frontend](../planes/NFR-SEC-001-frontend.md). En el frontend la contraseña también viaja como `RawPassword` y no se guarda en el navegador ni se escribe en la consola ([ADR-001, sección 2](ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)).
- La tabla `users` con `password_hash` y la prueba de que la base no guarda la contraseña llegan con `FR-ACC-009`. *Precisión del 2026-12-15:* la tabla `access.users` llegó con `FR-ACC-009`, con `password_hash` vacío mientras el usuario no crea su contraseña. La prueba de que la base no guarda la contraseña llega con `FR-ACC-002`, que guarda la primera. *Precisión del 2026-12-15:* llegó con `FR-ACC-002` (`PasswordResetTests`): la base guarda solo el hash Argon2id y ninguna tabla contiene la contraseña ni el token.
- El hash de los tokens de recuperación (`PasswordResetToken.tokenHash`) y de sesión (`Session.refreshTokenHash`) se decide con `FR-ACC-002` y el ADR de autenticación y sesión. *Precisión del 2026-12-15:* el de los enlaces de contraseña se adelantó a `FR-ACC-009`: SHA-256 de un token aleatorio de 256 bits ([ADR-006](ADR-006-administrador-inicial-y-enlaces.md#3-enlaces-de-contraseña)). El de sesión sigue pendiente.
- Revisar los parámetros contra la guía de OWASP una vez al año, o si los inicios de sesión superan los tiempos de `NFR-PERF-001`.
