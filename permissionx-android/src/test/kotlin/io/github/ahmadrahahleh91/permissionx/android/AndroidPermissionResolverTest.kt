package io.github.ahmadrahahleh91.permissionx.android

import io.github.ahmadrahahleh91.permissionx.LocationPrecision
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionId
import io.github.ahmadrahahleh91.permissionx.UnavailableReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AndroidPermissionResolverTest {
    @Test
    fun `local network is only a runtime permission on Android 17 target 37`() {
        val Android17 = AndroidPermissionResolver(deviceSdk = 37, targetSdk = 37)
        val legacyTarget = AndroidPermissionResolver(deviceSdk = 37, targetSdk = 36)

        assertEquals(
            listOf("android.permission.ACCESS_LOCAL_NETWORK"),
            assertIs<AndroidPermissionResolution.Runtime>(
                    Android17.resolve(Permission.LocalNetwork)
                )
                .permissions,
        )
        assertEquals(
            AndroidPermissionResolution.NotRequired,
            legacyTarget.resolve(Permission.LocalNetwork),
        )
    }

    @Test
    fun `precise location keeps coarse and fine permissions in the same runtime stage`() {
        val resolution =
            assertIs<AndroidPermissionResolution.Runtime>(
                AndroidPermissionResolver(deviceSdk = 37, targetSdk = 37)
                    .resolve(Permission.Location(LocationPrecision.Precise))
            )

        assertEquals(
            listOf(
                "android.permission.ACCESS_COARSE_LOCATION",
                "android.permission.ACCESS_FINE_LOCATION",
            ),
            resolution.permissions,
        )
    }

    @Test
    fun `visual media identifies Android 14 selected-media behavior`() {
        val modern =
            assertIs<AndroidPermissionResolution.Runtime>(
                AndroidPermissionResolver(deviceSdk = 34, targetSdk = 34)
                    .resolve(Permission.VisualMedia(images = true, videos = true))
            )
        val legacy =
            assertIs<AndroidPermissionResolution.Runtime>(
                AndroidPermissionResolver(deviceSdk = 32, targetSdk = 32)
                    .resolve(Permission.VisualMedia())
            )

        assertEquals(
            listOf(
                "android.permission.READ_MEDIA_IMAGES",
                "android.permission.READ_MEDIA_VIDEO",
            ),
            modern.permissions,
        )
        assertEquals(true, modern.supportsSelectedVisualMedia)
        assertEquals(
            listOf("android.permission.READ_MEDIA_VISUAL_USER_SELECTED"),
            modern.optionalPermissions,
        )
        assertEquals(listOf("android.permission.READ_EXTERNAL_STORAGE"), legacy.permissions)
        assertEquals(emptyList(), legacy.optionalPermissions)
    }

    @Test
    fun `special permissions expose their dedicated settings mechanism`() {
        val resolver = AndroidPermissionResolver(deviceSdk = 37, targetSdk = 37)

        val allFiles =
            assertIs<AndroidPermissionResolution.Special>(
                resolver.resolve(Permission.Special.ManageAllFiles)
            )
        val usage =
            assertIs<AndroidPermissionResolution.Special>(
                resolver.resolve(Permission.Special.UsageAccess)
            )
        val fullScreen =
            assertIs<AndroidPermissionResolution.Special>(
                resolver.resolve(Permission.Special.FullScreenIntent)
            )

        assertEquals(SpecialPermissionType.ManageAllFiles, allFiles.type)
        assertEquals(
            listOf("android.permission.MANAGE_EXTERNAL_STORAGE"),
            allFiles.requiredManifestPermissions,
        )
        assertEquals(SpecialPermissionType.UsageAccess, usage.type)
        assertEquals(SpecialPermissionType.FullScreenIntent, fullScreen.type)
        assertEquals(
            listOf("android.permission.USE_FULL_SCREEN_INTENT"),
            fullScreen.requiredManifestPermissions,
        )
    }

    @Test
    fun `exact alarms permit either valid Android 13 declaration`() {
        val resolution =
            assertIs<AndroidPermissionResolution.Special>(
                AndroidPermissionResolver(deviceSdk = 33, targetSdk = 33)
                    .resolve(Permission.Special.ExactAlarms)
            )

        assertEquals(emptyList(), resolution.requiredManifestPermissions)
        assertEquals(
            listOf(
                "android.permission.SCHEDULE_EXACT_ALARM",
                "android.permission.USE_EXACT_ALARM",
            ),
            resolution.requiredAnyManifestPermission,
        )
    }

    @Test
    fun `background location switches from runtime to settings stage on Android 11`() {
        val android10 =
            assertIs<AndroidPermissionResolution.Runtime>(
                AndroidPermissionResolver(deviceSdk = 29, targetSdk = 29)
                    .resolve(Permission.Location(LocationPrecision.Precise, background = true))
            )
        val android11 =
            assertIs<AndroidPermissionResolution.Special>(
                AndroidPermissionResolver(deviceSdk = 30, targetSdk = 30)
                    .resolve(Permission.Location(LocationPrecision.Precise, background = true))
            )

        assertEquals(listOf("android.permission.ACCESS_BACKGROUND_LOCATION"), android10.permissions)
        assertEquals(SpecialPermissionType.BackgroundLocationSettings, android11.type)
        assertEquals(
            listOf("android.permission.ACCESS_BACKGROUND_LOCATION"),
            android11.requiredManifestPermissions,
        )
    }

    @Test
    fun `telephony sms and body sensor requirements resolve to explicit runtime names`() {
        val resolver = AndroidPermissionResolver(deviceSdk = 37, targetSdk = 37)

        assertEquals(
            listOf("android.permission.READ_PHONE_STATE"),
            assertIs<AndroidPermissionResolution.Runtime>(
                    resolver.resolve(Permission.ReadPhoneState)
                )
                .permissions,
        )
        assertEquals(
            listOf("android.permission.READ_PHONE_NUMBERS"),
            assertIs<AndroidPermissionResolution.Runtime>(
                    resolver.resolve(Permission.ReadPhoneNumbers)
                )
                .permissions,
        )
        assertEquals(
            listOf("android.permission.ANSWER_PHONE_CALLS"),
            assertIs<AndroidPermissionResolution.Runtime>(
                    resolver.resolve(Permission.AnswerPhoneCalls)
                )
                .permissions,
        )
        assertEquals(
            listOf("android.permission.READ_CALL_LOG"),
            assertIs<AndroidPermissionResolution.Runtime>(resolver.resolve(Permission.ReadCallLog))
                .permissions,
        )
        assertEquals(
            listOf("android.permission.READ_SMS"),
            assertIs<AndroidPermissionResolution.Runtime>(resolver.resolve(Permission.ReadSms))
                .permissions,
        )
        assertEquals(
            listOf("android.permission.BODY_SENSORS"),
            assertIs<AndroidPermissionResolution.Runtime>(resolver.resolve(Permission.BodySensors))
                .permissions,
        )
    }

    @Test
    fun `manifest-only and privileged requirements never resolve to a runtime dialog`() {
        val resolver = AndroidPermissionResolver(deviceSdk = 37, targetSdk = 37)

        assertEquals(
            listOf("android.permission.INTERNET"),
            assertIs<AndroidPermissionResolution.ManifestOnly>(
                    resolver.resolve(
                        Permission.ManifestOnly(
                            PermissionId("network"),
                            "android.permission.INTERNET",
                        )
                    )
                )
                .permissions,
        )
        assertEquals(
            AndroidPermissionResolution.Unavailable(UnavailableReason.PolicyRestricted),
            resolver.resolve(Permission.Privileged(PermissionId("vendor-control"))),
        )
    }
}
