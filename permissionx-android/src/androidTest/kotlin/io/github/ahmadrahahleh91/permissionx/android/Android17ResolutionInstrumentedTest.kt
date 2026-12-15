package io.github.ahmadrahahleh91.permissionx.android

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ahmadrahahleh91.permissionx.ConfigurationIssue
import io.github.ahmadrahahleh91.permissionx.Permission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises Android 17 local-network resolution against the target SDK of the installed test app.
 */
@RunWith(AndroidJUnit4::class)
class Android17ResolutionInstrumentedTest {
    @Test
    fun localNetworkResolutionMatchesInstalledDeviceAndTargetSdk() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolution = AndroidPermissionChecker(context).resolution(Permission.LocalNetwork)
        val requiresRuntimePermission =
            Build.VERSION.SDK_INT >= 37 && context.applicationInfo.targetSdkVersion >= 37

        if (requiresRuntimePermission) {
            assertTrue(resolution is AndroidPermissionResolution.Runtime)
            assertEquals(
                listOf("android.permission.ACCESS_LOCAL_NETWORK"),
                (resolution as AndroidPermissionResolution.Runtime).permissions,
            )
        } else {
            assertEquals(AndroidPermissionResolution.NotRequired, resolution)
        }
    }

    @Test
    fun compiledManifestMaxSdkVersionIsReportedAsMisconfigured() {
        if (Build.VERSION.SDK_INT <= 32) return
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals(
            listOf(ConfigurationIssue.IncompatibleManifestDeclaration("android.permission.CAMERA")),
            AndroidPermissionChecker(context).manifestIssues(Permission.Camera),
        )
    }
}
