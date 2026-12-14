# Pruebas del Capítulo V — AcademiaIdiomas

Esta carpeta contiene lo necesario para ejecutar las pruebas reales de la tesis.

| Archivo | Para qué sirve |
| --- | --- |
| `01_datos_pruebas.sql` | Crea las Academias A y B de prueba con sus administradores, un estudiante y un candidato en B. |
| `AcademiaIdiomas_Pruebas.postman_collection.json` | 34 peticiones con sus verificaciones automáticas (PF, PS y PA). |
| `AcademiaIdiomas_Pruebas.postman_environment.json` | Variables: URL del backend y credenciales de prueba. |

## Pasos

1. Arrancar el backend (IntelliJ → `AcademiaIdiomasApplication`).
2. Abrir `01_datos_pruebas.sql` en SQL Server Management Studio y ejecutarlo una vez (F5).
3. En Postman: **Import** → seleccionar los dos archivos `.json`.
4. Elegir el entorno **AcademiaIdiomas - Pruebas** (ya trae las credenciales de prueba).
5. Clic derecho en la colección → **Run collection** → **Run**.
6. Tomar captura del resumen del Runner y de cada carpeta.

Los casos PI-01 a PI-05, PS-04, PS-06 y PA-07 se verifican fuera de Postman (consola de IntelliJ, SSMS, Maven y navegador).
