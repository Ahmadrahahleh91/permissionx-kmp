package io.github.ahmadrahahleh91.permissionx.android

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.ahmadrahahleh91.permissionx.ConfigurationIssue
import io.github.ahmadrahahleh91.permissionx.LimitedPermission
import io.github.ahmadrahahleh91.permissionx.LocationPrecision
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionRequestHistory
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.UnavailableReason
import org.xmlpull.v1.XmlPullParser

/** Reads fresh Android permission state and validates manifest declarations before request. */
public class AndroidPermissionChecker(
    context: Context,
    private val requestHistory: PermissionRequestHistory =
        SharedPreferencesPermissionRequestHistory(context),
) {
    private val appContext: Context = context.applicationContext
    private val resolver: AndroidPermissionResolver =
        AndroidPermissionResolver(targetSdk = appContext.applicationInfo.targetSdkVersion)

    /** Resolves [permission] for this installed application. */
    public fun resolution(permission: Permission): AndroidPermissionResolution =
        resolver.resolve(permission)

    /** Whether this library previously started a system request for [requirement]. */
    public fun hasRequested(requirement: Permission): Boolean =
        requestHistory.hasRequested(requirement)

    /** Records an imminent system request without persisting grant state or user-facing text. */
    public fun markRequestStarted(requirement: Permission) {
        requestHistory.markRequested(requirement)
    }

    /**
     * Whether Android's rationale signal and this library's attempt history both support showing a
     * rationale before a repeat runtime request. A false value does not imply permanent denial.
     */
    public fun shouldShowRationale(activity: Activity?, requirement: Permission): Boolean {
        val runtime =
            resolver.resolve(requirement) as? AndroidPermissionResolution.Runtime ?: return false
        if (activity == null || !requestHistory.hasRequested(requirement)) return false
        return runtime.permissions.any { permission ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }

    /** Returns a current status; it never relies on a previously cached grant. */
    public fun check(requirement: Permission): PermissionStatus = check(requirement, null)

    /**
     * Returns a current status and, when an Activity is available, conservatively infers whether a
     * runtime request can be shown again from Android's rationale signal plus request history.
     */
    public fun check(requirement: Permission, activity: Activity?): PermissionStatus =
        when (val resolution = resolver.resolve(requirement)) {
            AndroidPermissionResolution.NotRequired -> PermissionStatus.NotRequired
            is AndroidPermissionResolution.Unavailable ->
                PermissionStatus.Unavailable(resolution.reason)
            is AndroidPermissionResolution.ManifestOnly -> {
                manifestIssues(requirement).firstOrNull()?.let {
                    return PermissionStatus.Misconfigured(it)
                }
                PermissionStatus.Granted
            }
            is AndroidPermissionResolution.Special -> {
                manifestIssues(requirement).firstOrNull()?.let {
                    return PermissionStatus.Misconfigured(it)
                }
                checkSpecialAccess(resolution.type)
            }
            is AndroidPermissionResolution.Runtime ->
                checkRuntime(requirement, resolution, activity)
        }

    /** App-level notification capability, intentionally separate from POST_NOTIFICATIONS state. */
    public fun areAppNotificationsEnabled(): Boolean =
        NotificationManagerCompat.from(appContext).areNotificationsEnabled()

    /** Returns missing merged-manifest declarations needed to launch [requirement]. */
    public fun manifestIssues(requirement: Permission): List<ConfigurationIssue> {
        val resolution = resolver.resolve(requirement)
        val expected =
            when (resolution) {
                is AndroidPermissionResolution.Runtime -> resolution.permissions
                is AndroidPermissionResolution.Special -> resolution.requiredManifestPermissions
                is AndroidPermissionResolution.ManifestOnly -> resolution.permissions
                else -> emptyList()
            }
        val declared = declaredPermissions()
        val requiredIssues = expected.mapNotNull { permission ->
            declarationIssue(permission, declared, Build.VERSION.SDK_INT)
        }
        val alternatives =
            (resolution as? AndroidPermissionResolution.Special)
                ?.requiredAnyManifestPermission
                .orEmpty()
        val alternativesIssue =
            if (
                alternatives.isNotEmpty() &&
                    alternatives.none { permission ->
                        declarationIssue(permission, declared, Build.VERSION.SDK_INT) == null
                    }
            ) {
                ConfigurationIssue.MissingAnyManifestPermission(alternatives)
            } else {
                null
            }
        return requiredIssues + listOfNotNull(alternativesIssue)
    }

    /**
     * Runtime names to pass to Activity Result, including declared optional partial-access names.
     */
    public fun runtimePermissions(requirement: Permission): List<String> {
        val resolution =
            resolver.resolve(requirement) as? AndroidPermissionResolution.Runtime
                ?: return emptyList()
        val declared = declaredPermissions()
        return resolution.permissions +
            resolution.optionalPermissions.filter { permission ->
                declarationIssue(permission, declared, Build.VERSION.SDK_INT) == null
            }
    }

    private fun checkRuntime(
        requirement: Permission,
        resolution: AndroidPermissionResolution.Runtime,
        activity: Activity?,
    ): PermissionStatus {
        manifestIssues(requirement).firstOrNull()?.let {
            return PermissionStatus.Misconfigured(it)
        }

        if (
            requirement is Permission.Location &&
                !requirement.background &&
                requirement.precision == LocationPrecision.Precise &&
                hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION) &&
                !hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        ) {
            return PermissionStatus.Limited(
                detail = LimitedPermission.ApproximateLocation,
                nextAction = nextAction(requirement, resolution, activity),
            )
        }
        if (resolution.permissions.all(::hasPermission)) return PermissionStatus.Granted
        if (
            resolution.supportsSelectedVisualMedia && hasPermission(READ_MEDIA_VISUAL_USER_SELECTED)
        ) {
            return PermissionStatus.Limited(
                detail = LimitedPermission.SelectedVisualMedia,
                nextAction = nextAction(requirement, resolution, activity),
            )
        }
        return PermissionStatus.Denied(nextAction(requirement, resolution, activity))
    }

    private fun nextAction(
        requirement: Permission,
        resolution: AndroidPermissionResolution.Runtime,
        activity: Activity?,
    ): PermissionAction {
        if (!requestHistory.hasRequested(requirement) || activity == null) {
            return PermissionAction.Request
        }
        val rationaleRecommended =
            resolution.permissions.any { permission ->
                ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
            }
        return if (rationaleRecommended) PermissionAction.ShowRationale
        else PermissionAction.OpenSettings
    }

    @Suppress("DEPRECATION")
    private fun checkSpecialAccess(type: SpecialPermissionType): PermissionStatus =
        when (type) {
            SpecialPermissionType.BackgroundLocationSettings -> {
                if (hasPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
                    PermissionStatus.Granted
                } else {
                    PermissionStatus.Denied(PermissionAction.OpenSettings)
                }
            }
            SpecialPermissionType.DrawOverOtherApps ->
                if (Settings.canDrawOverlays(appContext)) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            SpecialPermissionType.ModifySystemSettings ->
                if (Settings.System.canWrite(appContext)) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            SpecialPermissionType.ExactAlarmSchedule -> {
                if (Build.VERSION.SDK_INT < 31) return PermissionStatus.NotRequired
                val alarmManager =
                    appContext.getSystemService(AlarmManager::class.java)
                        ?: return PermissionStatus.Unavailable(
                            UnavailableReason.MissingSystemService
                        )
                if (alarmManager.canScheduleExactAlarms()) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            }
            SpecialPermissionType.ManageAllFiles -> {
                if (Build.VERSION.SDK_INT < 30) return PermissionStatus.NotRequired
                if (Environment.isExternalStorageManager()) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            }
            SpecialPermissionType.InstallUnknownApps -> {
                if (Build.VERSION.SDK_INT < 26) return PermissionStatus.NotRequired
                if (appContext.packageManager.canRequestPackageInstalls()) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            }
            SpecialPermissionType.NotificationPolicy -> {
                val notificationManager =
                    appContext.getSystemService(NotificationManager::class.java)
                        ?: return PermissionStatus.Unavailable(
                            UnavailableReason.MissingSystemService
                        )
                if (notificationManager.isNotificationPolicyAccessGranted) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            }
            SpecialPermissionType.UsageAccess -> {
                val appOps =
                    appContext.getSystemService(AppOpsManager::class.java)
                        ?: return PermissionStatus.Unavailable(
                            UnavailableReason.MissingSystemService
                        )
                val mode =
                    if (Build.VERSION.SDK_INT >= 29) {
                        appOps.unsafeCheckOpNoThrow(
                            AppOpsManager.OPSTR_GET_USAGE_STATS,
                            appContext.applicationInfo.uid,
                            appContext.packageName,
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        appOps.checkOpNoThrow(
                            AppOpsManager.OPSTR_GET_USAGE_STATS,
                            appContext.applicationInfo.uid,
                            appContext.packageName,
                        )
                    }
                if (mode == AppOpsManager.MODE_ALLOWED) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            }
            SpecialPermissionType.NotificationListener -> {
                if (isNotificationListenerEnabled()) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            }
            SpecialPermissionType.FullScreenIntent -> {
                if (Build.VERSION.SDK_INT < 34) return PermissionStatus.NotRequired
                val notificationManager =
                    appContext.getSystemService(NotificationManager::class.java)
                        ?: return PermissionStatus.Unavailable(
                            UnavailableReason.MissingSystemService
                        )
                if (notificationManager.canUseFullScreenIntent()) PermissionStatus.Granted
                else PermissionStatus.Denied(PermissionAction.OpenSettings)
            }
            SpecialPermissionType.IgnoreBatteryOptimizations -> {
                val powerManager =
                    appContext.getSystemService(PowerManager::class.java)
                        ?: return PermissionStatus.Unavailable(
                            UnavailableReason.MissingSystemService
                        )
                if (powerManager.isIgnoringBatteryOptimizations(appContext.packageName)) {
                    PermissionStatus.Granted
                } else {
                    PermissionStatus.Denied(PermissionAction.OpenSettings)
                }
            }
        }

    private fun isNotificationListenerEnabled(): Boolean =
        Settings.Secure.getString(
                appContext.contentResolver,
                ENABLED_NOTIFICATION_LISTENERS,
            )
            ?.split(':')
            ?.any { component ->
                ComponentName.unflattenFromString(component)?.packageName == appContext.packageName
            } == true

    @Suppress("DEPRECATION")
    private fun declaredPermissions(): Map<String, Int?> {
        val declared =
            appContext.packageManager
                .getPackageInfo(appContext.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                ?.associate { permission -> permission to null as Int? }
                ?.toMutableMap() ?: mutableMapOf<String, Int?>()
        // PackageManager omits a declaration whose maxSdkVersion has already expired. The compiled
        // manifest remains the source of truth so the caller receives an incompatible-declaration
        // issue instead of a misleading missing-declaration issue.
        readManifestMaxSdkVersions().forEach { (permission, maxSdk) ->
            declared[permission] = maxSdk
        }
        return declared
    }

    /** Reads compiled manifest `maxSdkVersion` declarations without hidden APIs. */
    private fun readManifestMaxSdkVersions(): Map<String, Int?> =
        try {
            val parser = appContext.assets.openXmlResourceParser(ANDROID_MANIFEST_FILE)
            try {
                buildMap {
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        if (event == XmlPullParser.START_TAG && parser.name in PERMISSION_TAGS) {
                            val permission = parser.getAttributeValue(ANDROID_NAMESPACE, "name")
                            if (permission != null) {
                                val maxSdk =
                                    parser.getAttributeIntValue(
                                        ANDROID_NAMESPACE,
                                        "maxSdkVersion",
                                        NO_MAX_SDK,
                                    )
                                put(permission, maxSdk.takeUnless { it == NO_MAX_SDK })
                            }
                        }
                        event = parser.next()
                    }
                }
            } finally {
                parser.close()
            }
        } catch (_: Exception) {
            emptyMap()
        }

    private fun declarationIssue(
        permission: String,
        declaredPermissions: Map<String, Int?>,
        deviceSdk: Int,
    ): ConfigurationIssue? =
        when {
            permission !in declaredPermissions ->
                ConfigurationIssue.MissingManifestPermission(permission)
            declaredPermissions.getValue(permission)?.let { deviceSdk > it } == true ->
                ConfigurationIssue.IncompatibleManifestDeclaration(permission)
            else -> null
        }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) ==
            PackageManager.PERMISSION_GRANTED

    private companion object {
        const val READ_MEDIA_VISUAL_USER_SELECTED: String =
            "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
        const val ENABLED_NOTIFICATION_LISTENERS: String = "enabled_notification_listeners"
        const val ANDROID_MANIFEST_FILE: String = "AndroidManifest.xml"
        const val ANDROID_NAMESPACE: String = "http://schemas.android.com/apk/res/android"
        const val NO_MAX_SDK: Int = Int.MAX_VALUE
        val PERMISSION_TAGS: Set<String> = setOf("uses-permission", "uses-permission-sdk-23")
    }
}
