package io.github.ahmadrahahleh91.permissionx.compose

import io.github.ahmadrahahleh91.permissionx.LocationPrecision
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionId
import java.io.Serializable
import kotlin.io.encoding.Base64

internal data class PermissionManagerSnapshot(
    val active: PermissionRequestSnapshot?,
    val pending: List<PermissionRequestSnapshot>,
    val runtimeBatch: List<String>,
    val awaitingSettings: String?,
    val promptOwner: String?,
    val promptKind: String?,
    val promptPermissions: List<String>,
) : Serializable

internal data class PermissionRequestSnapshot(
    val ownerKey: String,
    val required: List<String>,
    val optional: List<String>,
    val remaining: List<String>,
    val blockedIds: List<String>,
    val blockedPermissions: List<String>,
    val showRationaleBeforeRequest: Boolean = false,
) : Serializable

internal fun encodePermission(permission: Permission): String =
    when (permission) {
        is Permission.Location -> "location|${permission.precision.name}|${permission.background}"
        is Permission.VisualMedia -> "visual|${permission.images}|${permission.videos}"
        is Permission.Runtime ->
            "runtime|${encodeText(permission.id.value)}|${encodeText(permission.manifestPermission)}"
        is Permission.ManifestOnly ->
            "manifest|${encodeText(permission.id.value)}|${encodeText(permission.manifestPermission)}"
        is Permission.Privileged -> "privileged|${encodeText(permission.id.value)}"
        else -> "known|${encodeText(permission.id.value)}"
    }

internal fun decodePermission(encoded: String): Permission? = runCatching {
    decodePermissionValue(encoded)
}
    .getOrNull()

private fun decodePermissionValue(encoded: String): Permission? {
    val parts = encoded.split('|')
    return when (parts.firstOrNull()) {
        "location" ->
            Permission.Location(
                precision = parts.getOrNull(1)?.let(LocationPrecision::valueOf) ?: return null,
                background = parts.getOrNull(2)?.toBooleanStrictOrNull() ?: return null,
            )
        "visual" ->
            Permission.VisualMedia(
                images = parts.getOrNull(1)?.toBooleanStrictOrNull() ?: return null,
                videos = parts.getOrNull(2)?.toBooleanStrictOrNull() ?: return null,
            )
        "runtime" ->
            Permission.Runtime(
                id = PermissionId(decodeText(parts.getOrNull(1) ?: return null)),
                manifestPermission = decodeText(parts.getOrNull(2) ?: return null),
            )
        "manifest" ->
            Permission.ManifestOnly(
                id = PermissionId(decodeText(parts.getOrNull(1) ?: return null)),
                manifestPermission = decodeText(parts.getOrNull(2) ?: return null),
            )
        "privileged" ->
            Permission.Privileged(PermissionId(decodeText(parts.getOrNull(1) ?: return null)))
        "known" -> decodeKnownPermission(decodeText(parts.getOrNull(1) ?: return null))
        else -> null
    }
}

private val permissionTextEncoding =
    Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

private fun encodeText(value: String): String =
    permissionTextEncoding.encode(value.encodeToByteArray())

private fun decodeText(value: String): String =
    permissionTextEncoding.decode(value).decodeToString()

private fun decodeKnownPermission(id: String): Permission? = KNOWN_PERMISSIONS.firstOrNull {
    it.id.value == id
}

private val KNOWN_PERMISSIONS: List<Permission> =
    listOf(
        Permission.Camera,
        Permission.Microphone,
        Permission.Notifications,
        Permission.AudioMedia,
        Permission.Contacts,
        Permission.WriteContacts,
        Permission.Calendar,
        Permission.ActivityRecognition,
        Permission.Bluetooth.Scan,
        Permission.Bluetooth.Connect,
        Permission.Bluetooth.Advertise,
        Permission.NearbyWifi,
        Permission.LocalNetwork,
        Permission.ReadPhoneState,
        Permission.ReadPhoneNumbers,
        Permission.CallPhone,
        Permission.AnswerPhoneCalls,
        Permission.ReadCallLog,
        Permission.WriteCallLog,
        Permission.ReadSms,
        Permission.ReceiveSms,
        Permission.SendSms,
        Permission.BodySensors,
        Permission.Special.DrawOverOtherApps,
        Permission.Special.ModifySystemSettings,
        Permission.Special.ExactAlarms,
        Permission.Special.ManageAllFiles,
        Permission.Special.InstallUnknownApps,
        Permission.Special.NotificationPolicy,
        Permission.Special.UsageAccess,
        Permission.Special.NotificationListener,
        Permission.Special.FullScreenIntent,
        Permission.Special.IgnoreBatteryOptimizations,
    )
