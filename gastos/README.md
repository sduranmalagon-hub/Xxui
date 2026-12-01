# Gastos

App minimalista para registrar gastos e ingresos desde el celular, en pesos y dólares.

- **+ (amarillo)**: gasto en segundos. Toca `COP` para cambiar a dólares; se guarda con la tasa del día.
- **Medio de pago**: al registrar eliges 💵 Efectivo o una tarjeta. Las tarjetas se crean solas con los últimos 4 dígitos de cada SMS (crédito/débito/cuenta) y en Ajustes les pones nombre y color. El balance muestra cuánto salió de cada una.
- **Compartido / Splitwise**: marca un gasto como compartido y pon tu parte (½ ⅓ ¼), o carga en Ajustes el archivo que exporta Splitwise (grupo → ⚙️ → Exportar como hoja de cálculo, .xlsx o .csv): el cobro del banco queda con tu parte, lo que pagó otro se agrega como tu parte y los pagos para saldar no cuentan como gasto ni ingreso. Se puede cargar varias veces sin duplicar. (Con Splitwise Pro también hay conexión automática.)
- **Ingreso (verde)**: salario, pagos recibidos, reembolsos.
- **Mensajes del banco**: en la app Android se leen solos (compras, pagos, transferencias, retiros y abonos; ignora códigos y promociones). En el navegador se pueden pegar.
- **Balance** semanal y mensual: gastos, ingresos, neto, por día, por categoría, efectivo vs digital, en dólares y comercios principales. Los lunes y los primeros días del mes aparece el cierre del período anterior.
- El chip `COP $3.951` de arriba cambia los totales entre pesos y dólares. La tasa se actualiza sola (o se fija a mano en Ajustes).
- **Filtros** en la lista: todo, efectivo, tarjetas, cada tarjeta, ingresos, compartidos, o una categoría (tocando la leyenda).
- **Presupuestos** por categoría y total del mes, con aviso al 80 % y al pasarse.
- **Sin abrir la app** (Android): cada SMS del banco se registra al llegar y avisa con una notificación; los lunes y el día 1 llega el cierre de la semana y del mes.
- **Misiones** diaria, semanal y mensual (transporte, comida, café en casa, ahorro, mercado, plan $0, ahorro del 10 %, +5 % de ingresos, sin crédito); cada misión lograda da una estampita, y con 3, 6 y 10 se desbloquean Billete, Tarjetín y Osito gomita. Tips diarios.
- **Interfaz**: fondo rosa/blanco/rojo, modo claro u oscuro y tamaño de letra.
- **Ahorro**: tercer tipo al registrar (Guardé / Saqué) con metas de ahorro (monto, fecha y cuánto guardar por mes o semana). No cuenta como gasto. Los SMS de bolsillos, colchón o CDT se marcan como ahorro.
- **Gastos fijos**: la app busca en los SMS de los últimos 6 meses los pagos que se repiten cada mes (monto y fecha parecidos) y los propone; los marca como pagados cuando llega el cobro, avisa el día antes y calcula lo libre tras fijos.
- **Deudas**: tarjetas de crédito (el saldo sube con cada compra y baja con cada abono) y préstamos (cuota, día, interés y fecha estimada para terminar). Los abonos no son gasto; los SMS de pago a la tarjeta se registran solos como abono.
- **Copia automática** cada 3 días en Descargas/Gastos/gastos-respaldo.json (se restaura con Importar).
- Los datos se guardan solo en el celular (exportar/importar y CSV en Ajustes).

## App Android

GitHub Actions compila `android/` (un WebView que carga esta carpeta) y publica **Gastos.apk** en
https://github.com/sduranmalagon-hub/xxui/releases/tag/gastos-app

Opcional: para fijar la clave de firma para siempre, agrega los secretos `KEYSTORE_BASE64` y `KEYSTORE_PASSWORD` en el repositorio. Sin ellos se usa una clave guardada en la caché privada de Actions.

- **Ánimo de Monedita**: feliz, normal, preocupada o en crisis según el ritmo del mes (sin contar los fijos). Si existen `chars/<personaje>-<ánimo>.png` se usan esas caras.
- **Afiche del mes**: collage para guardar en la galería o compartir (Balance → Mes, el banner del día 1 o la notificación de cierre).

## Ilustraciones

Los personajes (`chars/`) y los íconos de categoría (`icons/`) son ilustraciones originales de la autora de la app.
