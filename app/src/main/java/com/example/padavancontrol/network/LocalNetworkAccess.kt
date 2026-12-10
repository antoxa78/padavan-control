package com.example.padavancontrol.network

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Android 17 (API 37) gates connections to LAN devices behind the dangerous
 * ACCESS_LOCAL_NETWORK permission. Older Android versions do not know it.
 *
 * The permission name is kept as a string so the constant can be referenced
 * from code that runs on older API levels without an InlinedApi lint warning.
 */
object LocalNetworkAccess {
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"

    fun isRequired(): Boolean = Build.VERSION.SDK_INT >= 37

    fun isGranted(context: Context): Boolean =
        !isRequired() ||
            ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED
}
