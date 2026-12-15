package io.github.ahmadrahahleh91.permissionx.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import io.github.ahmadrahahleh91.permissionx.Permission

/** Builds and safely opens Settings screens for supported permissions. */
public class PermissionSettingsNavigator(private val context: Context) {
    /** Opens a requirement's best Settings screen and returns whether Android resolved it. */
    public fun open(requirement: Permission): Boolean {
        val intent =
            intentsFor(requirement).firstOrNull { candidate ->
                candidate.resolveActivity(context.packageManager) != null
            } ?: return false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    /**
     * Returns the preferred settings intent, or null when [requirement] has no supported screen.
     */
    public fun intentFor(requirement: Permission): Intent? = intentsFor(requirement).firstOrNull()

    /**
     * Returns specific and fallback Settings candidates in preference order.
     *
     * OEM Settings apps do not always resolve app-specific actions. [open] tries each candidate and
     * never launches an unresolved intent.
     */
    public fun intentsFor(requirement: Permission): List<Intent> =
        when (requirement) {
            is Permission.Location -> listOf(appDetailsIntent())
            Permission.Special.DrawOverOtherApps ->
                listOf(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri()),
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
                    appDetailsIntent(),
                )
            Permission.Special.ModifySystemSettings ->
                listOf(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri()),
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS),
                    appDetailsIntent(),
                )
            Permission.Special.ExactAlarms ->
                if (Build.VERSION.SDK_INT >= 31)
                    listOf(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri()),
                        appDetailsIntent(),
                    )
                else emptyList()
            Permission.Special.ManageAllFiles ->
                if (Build.VERSION.SDK_INT >= 30) {
                    listOf(
                        Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            packageUri(),
                        ),
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
                        appDetailsIntent(),
                    )
                } else {
                    emptyList()
                }
            Permission.Special.InstallUnknownApps ->
                if (Build.VERSION.SDK_INT >= 26) {
                    listOf(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri()),
                        appDetailsIntent(),
                    )
                } else {
                    emptyList()
                }
            Permission.Special.NotificationPolicy ->
                listOf(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                    appDetailsIntent(),
                )
            Permission.Special.UsageAccess ->
                listOf(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), appDetailsIntent())
            Permission.Special.NotificationListener ->
                listOf(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), appDetailsIntent())
            Permission.Special.FullScreenIntent ->
                if (Build.VERSION.SDK_INT >= 34) {
                    listOf(
                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri()),
                        appDetailsIntent(),
                    )
                } else {
                    emptyList()
                }
            Permission.Special.IgnoreBatteryOptimizations ->
                listOf(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri()),
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                    appDetailsIntent(),
                )
            else -> listOf(appDetailsIntent())
        }

    private fun packageUri(): Uri = Uri.parse("package:${context.packageName}")

    private fun appDetailsIntent(): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri())
}
