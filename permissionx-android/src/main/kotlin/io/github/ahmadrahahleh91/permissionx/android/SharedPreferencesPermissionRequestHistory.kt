package io.github.ahmadrahahleh91.permissionx.android

import android.content.Context
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionRequestHistory

/** Persistent request-attempt storage backed by private application preferences. */
public class SharedPreferencesPermissionRequestHistory(context: Context) :
    PermissionRequestHistory {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun hasRequested(permission: Permission): Boolean =
        preferences.getBoolean(key(permission), false)

    override fun markRequested(permission: Permission) {
        preferences.edit().putBoolean(key(permission), true).apply()
    }

    private fun key(permission: Permission): String = "request-attempt:${permission.id.value}"

    private companion object {
        const val PREFERENCES_NAME: String = "permissionx-request-history"
    }
}
