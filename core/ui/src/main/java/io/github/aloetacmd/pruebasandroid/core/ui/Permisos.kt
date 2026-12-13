package io.github.aloetacmd.pruebasandroid.core.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** En Android 13+ hace falta el permiso POST_NOTIFICATIONS; antes, basta con no tenerlas bloqueadas. */
fun notificacionesPermitidas(context: Context): Boolean =
    (
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) && NotificationManagerCompat.from(context).areNotificationsEnabled()
