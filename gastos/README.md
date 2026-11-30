# Gastos

App web (PWA) minimalista para registrar gastos desde el celular.

- **+** registra un gasto en efectivo en segundos (monto → categoría → guardar).
- **SMS** lee los mensajes del banco (Bancolombia, Davivienda, Nequi, etc.): detecta monto, comercio, fecha y categoría.
- Automático: la app acepta `?sms=<texto del mensaje>`. Con una automatización de Atajos (iPhone) o MacroDroid (Android) cada SMS del banco se registra solo. Los pasos están en ⚙️ Ajustes dentro de la app.
- **Balance** semanal y mensual: total, comparación con el periodo anterior, gasto por día, por categoría, efectivo vs digital y comercios principales. Los lunes y los primeros días del mes aparece el cierre del periodo anterior.
- Aprende: si cambias la categoría de un comercio, la recuerda para la próxima vez.
- Los datos se guardan solo en el celular (exportar/importar JSON y CSV en Ajustes).

## Publicarla

Necesita HTTPS para instalarse. Con GitHub Pages: Settings → Pages → Deploy from branch → elige la rama y `/ (root)`. Queda en `https://<usuario>.github.io/<repo>/gastos/`. Ábrela en el celular → *Añadir a pantalla de inicio*.
