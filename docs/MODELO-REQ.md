Requisito:NFR-FE-001
Parte: frontend
Implementa únicamente esa parte de ese requisito.

1. ANTES DE ESCRIBIR CÓDIGO

* Lee docs/PROJECT_RULES.md, la ficha del requisito en docs/requisitos/
y las secciones relacionadas de SPEC.md, MODELO-DOMINIO.md y
MODELO-LOGICO.md.
* Revisa que sus dependencias estén terminadas en la parte que
necesitas. Si falta alguna, detente y dímelo.
* Si la tarea necesita un contrato OpenAPI o una decisión de
arquitectura (ADR) que no existe, propónlo y espera mi aprobación.
* Preséntame un plan corto: archivos, pruebas y documentos que vas a
tocar. **Espera mi confirmación**. si la apruebo registrala en /planes, y debe listar las tareas a realizar.

2. REGLAS

* No inventes reglas de negocio. Si hay un vacío o una contradicción,
detente y pregunta, con una recomendación.
* No hagas nada fuera del alcance. Si ves algo más, anótalo al final.
* Código, identificadores y comentarios en inglés; textos para el
usuario en español.

3. PRUEBAS

* Escribe primero la prueba, comprueba que falla y luego implementa.
* Cada criterio de aceptación tiene al menos una prueba, identificada
con el ID del requisito.
* Incluye casos de error y límites, no solo el caso correcto.
* Al menos 80 % de líneas y ramas en todo el código; el 100 % es la meta.
* No borres, saltes ni debilites pruebas para que pasen, ni excluyas
código de la cobertura para llegar al umbral.
* Ejecuta todas las pruebas del proyecto, no solo las nuevas.

4. DOCUMENTACIÓN (en el mismo cambio)

* Actualiza OpenAPI, ADR y el README del proyecto (backend/README.md
o frontend/README.md) si les afecta.
* Si cambió una regla o el modelo, no lo edites por tu cuenta:
propón el cambio y espera mi aprobación.
* Marca [x] la parte terminada en la ficha del requisito solo si todas
las pruebas pasan.

5. CIERRE
Entrégame:

* Qué hiciste y qué archivos cambiaron.
* Comandos ejecutados y su resultado real, con la cobertura.
* Una tabla: criterio de aceptación → prueba que lo demuestra.
* Pendientes, riesgos y lo que no pudiste verificar.
No hagas commit ni push sin que yo lo pida.