package io.github.ahmadrahahleh91.permissionx.android

import android.os.Build
import io.github.ahmadrahahleh91.permissionx.LocationPrecision
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.UnavailableReason

/** Android-specific resolution for a semantic [Permission]. */
public sealed interface AndroidPermissionResolution {
    /** One or more dangerous permissions that can use the runtime dialog flow. */
    public data class Runtime(
        public val permissions: List<String>,
        public val supportsSelectedVisualMedia: Boolean = false,
        /** Optional runtime names that enable a narrower platform grant when declared. */
        public val optionalPermissions: List<String> = emptyList(),
    ) : AndroidPermissionResolution

    /** A capability that requires an app-specific Settings flow. */
    public data class Special(
        public val type: SpecialPermissionType,
        public val requiredManifestPermissions: List<String> = emptyList(),
        /** One of these declarations is sufficient when the platform supports the alternatives. */
        public val requiredAnyManifestPermission: List<String> = emptyList(),
    ) : AndroidPermissionResolution

    /** A manifest-only normal/install-time declaration that has no runtime dialog. */
    public data class ManifestOnly(public val permissions: List<String>) :
        AndroidPermissionResolution

    /** No permission request is required for the active SDK and target SDK. */
    public data object NotRequired : AndroidPermissionResolution

    /** This library release cannot represent the requirement on this Android configuration. */
    public data class Unavailable(public val reason: UnavailableReason) :
        AndroidPermissionResolution
}

/** Selected Settings-gated mechanisms supported by the Android artifact. */
public enum class SpecialPermissionType {
    DrawOverOtherApps,
    ModifySystemSettings,
    ExactAlarmSchedule,
    BackgroundLocationSettings,
    ManageAllFiles,
    InstallUnknownApps,
    NotificationPolicy,
    UsageAccess,
    NotificationListener,
    FullScreenIntent,
    IgnoreBatteryOptimizations,
}

/** Resolves semantic permissions using the active device and target SDK versions. */
public class AndroidPermissionResolver(
    private val deviceSdk: Int = Build.VERSION.SDK_INT,
    private val targetSdk: Int,
) {
    /** Resolves [permission] to its Android request mechanism. */
    public fun resolve(permission: Permission): AndroidPermissionResolution =
        when (permission) {
            Permission.Camera -> runtime("android.permission.CAMERA")
            Permission.Microphone -> runtime("android.permission.RECORD_AUDIO")
            Permission.Notifications ->
                if (deviceSdk >= 33) runtime("android.permission.POST_NOTIFICATIONS")
                else AndroidPermissionResolution.NotRequired
            is Permission.Location ->
                if (permission.background) resolveBackgroundLocation()
                else resolveLocation(permission.precision)
            is Permission.VisualMedia -> resolveVisualMedia(permission)
            Permission.AudioMedia ->
                if (deviceSdk >= 33) runtime("android.permission.READ_MEDIA_AUDIO")
                else runtime("android.permission.READ_EXTERNAL_STORAGE")
            Permission.Contacts -> runtime("android.permission.READ_CONTACTS")
            Permission.WriteContacts -> runtime("android.permission.WRITE_CONTACTS")
            Permission.Calendar ->
                runtime(
                    "android.permission.READ_CALENDAR",
                    "android.permission.WRITE_CALENDAR",
                )
            Permission.ActivityRecognition ->
                if (deviceSdk >= 29) runtime("android.permission.ACTIVITY_RECOGNITION")
                else AndroidPermissionResolution.NotRequired
            Permission.ReadPhoneState -> runtime("android.permission.READ_PHONE_STATE")
            Permission.ReadPhoneNumbers ->
                if (deviceSdk >= 26) runtime("android.permission.READ_PHONE_NUMBERS")
                else AndroidPermissionResolution.NotRequired
            Permission.CallPhone -> runtime("android.permission.CALL_PHONE")
            Permission.AnswerPhoneCalls ->
                if (deviceSdk >= 26) runtime("android.permission.ANSWER_PHONE_CALLS")
                else AndroidPermissionResolution.NotRequired
            Permission.ReadCallLog -> runtime("android.permission.READ_CALL_LOG")
            Permission.WriteCallLog -> runtime("android.permission.WRITE_CALL_LOG")
            Permission.ReadSms -> runtime("android.permission.READ_SMS")
            Permission.ReceiveSms -> runtime("android.permission.RECEIVE_SMS")
            Permission.SendSms -> runtime("android.permission.SEND_SMS")
            Permission.BodySensors -> runtime("android.permission.BODY_SENSORS")
            Permission.Bluetooth.Scan ->
                if (deviceSdk >= 31) runtime("android.permission.BLUETOOTH_SCAN")
                else runtime("android.permission.ACCESS_FINE_LOCATION")
            Permission.Bluetooth.Connect ->
                if (deviceSdk >= 31) runtime("android.permission.BLUETOOTH_CONNECT")
                else AndroidPermissionResolution.NotRequired
            Permission.Bluetooth.Advertise ->
                if (deviceSdk >= 31) runtime("android.permission.BLUETOOTH_ADVERTISE")
                else AndroidPermissionResolution.NotRequired
            Permission.NearbyWifi ->
                if (deviceSdk >= 33) runtime("android.permission.NEARBY_WIFI_DEVICES")
                else AndroidPermissionResolution.NotRequired
            Permission.LocalNetwork -> resolveLocalNetwork()
            Permission.Special.DrawOverOtherApps ->
                AndroidPermissionResolution.Special(SpecialPermissionType.DrawOverOtherApps)
            Permission.Special.ModifySystemSettings ->
                AndroidPermissionResolution.Special(SpecialPermissionType.ModifySystemSettings)
            Permission.Special.ExactAlarms ->
                if (deviceSdk >= 31)
                    AndroidPermissionResolution.Special(
                        type = SpecialPermissionType.ExactAlarmSchedule,
                        requiredManifestPermissions =
                            if (deviceSdk < 33) listOf("android.permission.SCHEDULE_EXACT_ALARM")
                            else emptyList(),
                        requiredAnyManifestPermission =
                            if (deviceSdk >= 33) {
                                listOf(
                                    "android.permission.SCHEDULE_EXACT_ALARM",
                                    "android.permission.USE_EXACT_ALARM",
                                )
                            } else {
                                emptyList()
                            },
                    )
                else AndroidPermissionResolution.NotRequired
            Permission.Special.ManageAllFiles ->
                if (deviceSdk >= 30)
                    AndroidPermissionResolution.Special(
                        type = SpecialPermissionType.ManageAllFiles,
                        requiredManifestPermissions =
                            listOf("android.permission.MANAGE_EXTERNAL_STORAGE"),
                    )
                else AndroidPermissionResolution.NotRequired
            Permission.Special.InstallUnknownApps ->
                if (deviceSdk >= 26)
                    AndroidPermissionResolution.Special(
                        type = SpecialPermissionType.InstallUnknownApps,
                        requiredManifestPermissions =
                            listOf("android.permission.REQUEST_INSTALL_PACKAGES"),
                    )
                else AndroidPermissionResolution.NotRequired
            Permission.Special.NotificationPolicy ->
                AndroidPermissionResolution.Special(SpecialPermissionType.NotificationPolicy)
            Permission.Special.UsageAccess ->
                AndroidPermissionResolution.Special(SpecialPermissionType.UsageAccess)
            Permission.Special.NotificationListener ->
                AndroidPermissionResolution.Special(SpecialPermissionType.NotificationListener)
            Permission.Special.FullScreenIntent ->
                if (deviceSdk >= 34)
                    AndroidPermissionResolution.Special(
                        type = SpecialPermissionType.FullScreenIntent,
                        requiredManifestPermissions =
                            listOf("android.permission.USE_FULL_SCREEN_INTENT"),
                    )
                else AndroidPermissionResolution.NotRequired
            Permission.Special.IgnoreBatteryOptimizations ->
                AndroidPermissionResolution.Special(
                    type = SpecialPermissionType.IgnoreBatteryOptimizations,
                    requiredManifestPermissions =
                        listOf("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"),
                )
            is Permission.Runtime -> runtime(permission.manifestPermission)
            is Permission.ManifestOnly ->
                AndroidPermissionResolution.ManifestOnly(listOf(permission.manifestPermission))
            is Permission.Privileged ->
                AndroidPermissionResolution.Unavailable(UnavailableReason.PolicyRestricted)
        }

    private fun resolveBackgroundLocation(): AndroidPermissionResolution =
        when {
            deviceSdk >= 30 ->
                AndroidPermissionResolution.Special(
                    type = SpecialPermissionType.BackgroundLocationSettings,
                    requiredManifestPermissions =
                        listOf("android.permission.ACCESS_BACKGROUND_LOCATION"),
                )
            deviceSdk >= 29 -> runtime("android.permission.ACCESS_BACKGROUND_LOCATION")
            else -> AndroidPermissionResolution.NotRequired
        }

    private fun resolveLocation(precision: LocationPrecision): AndroidPermissionResolution =
        when (precision) {
            LocationPrecision.Approximate -> runtime("android.permission.ACCESS_COARSE_LOCATION")
            LocationPrecision.Precise ->
                runtime(
                    "android.permission.ACCESS_COARSE_LOCATION",
                    "android.permission.ACCESS_FINE_LOCATION",
                )
        }

    private fun resolveVisualMedia(
        requirement: Permission.VisualMedia
    ): AndroidPermissionResolution {
        if (deviceSdk < 33) return runtime("android.permission.READ_EXTERNAL_STORAGE")
        val permissions = buildList {
            if (requirement.images) add("android.permission.READ_MEDIA_IMAGES")
            if (requirement.videos) add("android.permission.READ_MEDIA_VIDEO")
        }
        return AndroidPermissionResolution.Runtime(
            permissions = permissions,
            supportsSelectedVisualMedia = deviceSdk >= 34,
            optionalPermissions =
                if (deviceSdk >= 34) {
                    listOf("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
                } else {
                    emptyList()
                },
        )
    }

    private fun resolveLocalNetwork(): AndroidPermissionResolution =
        if (deviceSdk >= 37 && targetSdk >= 37) runtime("android.permission.ACCESS_LOCAL_NETWORK")
        else AndroidPermissionResolution.NotRequired

    private fun runtime(vararg permissions: String): AndroidPermissionResolution.Runtime =
        AndroidPermissionResolution.Runtime(permissions.toList())
}
