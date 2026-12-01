# Informe de uso de Inteligencia Artificial Generativa

**Trabajo Final Integrador — Concesionaria Multimarcas en Java**  
**Cátedra:** Programación II — UTN FRRe — Año 2026  
**Alumno/a:** Lugo Marcelo Martin  **Legajo:** 31426  **Comisión:** [ ] 2  [x] 3

---

## 1. Herramientas utilizadas y rol de cada una

Para el desarrollo del TFI se utilizaron dos herramientas de IAG con roles complementarios:

| Herramienta | Rol principal | Uso concreto en el trabajo |
|---|---|---|
| **Google Gemini** | Planificación y revisión | Lectura de la consigna, desglose de requerimientos, armado del orden de trabajo, revisión de la rúbrica y corrección de textos/documentación. |
| **OpenCode con el modelo Big Pickle** | Implementación y verificación | Exploración del proyecto, escritura y ajuste del código Java, generación de documentación y ejecución de compilaciones y pruebas. |

La combinación fue deliberada: Gemini se usó como apoyo para **pensar y ordenar** el trabajo antes de escribir código, y OpenCode/Big Pickle como **asistente de implementación** dentro del repositorio, con acceso a los archivos y a la terminal.

## 2. Justificación técnica de la elección

Se eligieron estas herramientas por las siguientes razones:

- **Acceso y disponibilidad:** Gemini cuenta con una versión gratuita y OpenCode/Big Pickle se usó como entorno de trabajo sobre el repositorio, sin depender de una licencia paga adicional.
- **Gemini para planificación:** su capacidad para procesar documentos largos y mantener el contexto de la consigna facilitó convertir los 14 requerimientos y la rúbrica en una lista de tareas concretas.
- **OpenCode/Big Pickle para código:** al estar integrado al entorno de trabajo, pudo leer los archivos reales del proyecto, proponer cambios sobre el código existente, compilar y ejecutar las pruebas. Eso redujo el riesgo de sugerencias aisladas que no encajan con la arquitectura del trabajo.
- **Trazabilidad:** los cambios quedaron en archivos versionables y las verificaciones se hicieron con comandos reproducibles (`javac`, `java`, Javadoc), en lugar de aceptar el código sin control.

Frente a otras alternativas (ChatGPT, Claude, DeepSeek o GitHub Copilot), prioricé estas dos por la combinación de **buen manejo de contexto**, **uso gratuito** y **posibilidad de trabajar directamente sobre el repositorio**. La decisión no implica que sean mejores en todos los casos, sino que se ajustaron mejor al flujo de este TFI.

## 3. Cómo se usó Gemini en la planificación y la corrección

El trabajo con Gemini se organizó en tres momentos:

1. **Comprensión de la consigna:** se cargaron los lineamientos del TFI y la guía de IAG para identificar los requisitos obligatorios: persistencia, separación `diseno`/`negocio`, herencia y polimorfismo, interfaces y enums, excepciones propias, colecciones, genéricos, entrada por consola, UML, POJO/JavaBean/wrappers y Javadoc.
2. **Planificación:** se armó una secuencia de trabajo por etapas (modelo del dominio, persistencia, gestor de negocio, menú por consola, pruebas y documentación). También se usó para detectar qué elementos de la rúbrica conviene mostrar explícitamente en la defensa.
3. **Corrección y revisión:** se consultó para revisar redacción, coherencia de la documentación y posibles faltantes antes de la entrega. Las sugerencias se contrastaron siempre contra el código y los archivos reales del proyecto.

Gemini no escribió el código final de forma directa: se usó como **interlocutor para ordenar decisiones, revisar alternativas y detectar omisiones**.

## 4. Cómo se usó OpenCode con Big Pickle en la implementación

OpenCode se utilizó dentro del repositorio, con tareas acotadas y verificables:

- Lectura de la estructura existente (`src/diseno`, `src/negocio`, `test`, `docs`, `datos`) antes de proponer cambios.
- Implementación y ajuste de clases del dominio, persistencia en archivos CSV, gestor de la concesionaria y menú por consola.
- Revisión de la separación entre **diseño** (contratos, reglas y excepciones del dominio) y **negocio** (implementaciones, servicios y persistencia), organizados en subpaquetes: `entidades`, `interfaces`, `enums` y `excepciones`; `vehiculos`, `servicios` y `consola`.
- Generación de documentación y del mapa de relaciones UML.
- Ejecución de la compilación y de la suite `ConcesionariaTest` para comprobar que los cambios no rompieran el comportamiento existente.

El modo de trabajo fue iterativo: primero se definía el objetivo, luego se inspeccionaban los archivos, se proponía un cambio, se compilaba o se ejecutaban las pruebas, y finalmente se revisaba el resultado. Ninguna sugerencia se aceptó sin leerla y entenderla.

## 5. Errores e inexactitudes reales

**No se registraron errores reales de compilación, de lógica ni de persistencia durante el desarrollo.** El código compiló y la suite de pruebas se ejecutó correctamente en todas las verificaciones realizadas. Tampoco se detectaron inconsistencias funcionales en la interacción con las herramientas de IAG: las sugerencias se revisaron contra el código y se validaron con compilación y pruebas.

## 6. Reflexión crítica sobre la experiencia

**A favor:**

- La IAG aceleró tareas repetitivas y ayudó a mantener la consigna presente durante todo el trabajo.
- Gemini fue útil para planificar y para revisar la cobertura de la rúbrica.
- OpenCode/Big Pickle permitió trabajar sobre el proyecto real, compilar y probar, lo que hizo más confiable el resultado que una respuesta aislada de chat.
- La documentación y el mapa UML se pudieron generar en menos tiempo, dejando más espacio para revisar el diseño.

**En contra / riesgos:**

- La IAG puede sonar convincente aunque se equivoque; por eso fue necesario leer el código y verificar cada cambio.
- Si se acepta una sugerencia sin entenderla, el riesgo aparece en la defensa oral y en el *live coding*.
- La documentación puede quedar desactualizada o contradecir al repositorio si no se revisa.
- El uso de varias sesiones y herramientas exige ordenar el contexto: si no se le da información precisa, la IAG puede proponer soluciones que no respetan la arquitectura ya elegida.

**Aprendizaje principal:** la IAG funciona mejor como **copiloto** que como reemplazo. Sirve para proponer, ordenar y acelerar, pero la responsabilidad de decidir, probar y explicar el código sigue siendo del alumno. En este trabajo, el valor estuvo en usar las herramientas para iterar más rápido y, al mismo tiempo, mantener la verificación manual y la comprensión de cada parte del sistema.

## 7. Declaración

Declaro que utilicé las herramientas de IAG mencionadas como apoyo para la planificación, la implementación y la documentación del TFI, que revisé y comprendí el código presentado, y que asumo la responsabilidad total sobre su funcionamiento, sus decisiones de diseño y su defensa individual en el coloquio.
