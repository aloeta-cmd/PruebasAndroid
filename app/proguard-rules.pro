# Reglas para R8 (el optimizador del build release).
#
# Glance crea las acciones de los widgets (ActionCallback) por reflexión, usando el nombre de la clase
# y su constructor vacío. R8 no ve esa llamada y borraba el constructor: el botón "+" del widget no
# hacía nada en release (NoSuchMethodException ... SumarDesdeWidget.<init>). Esta regla lo conserva.
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    <init>();
}
