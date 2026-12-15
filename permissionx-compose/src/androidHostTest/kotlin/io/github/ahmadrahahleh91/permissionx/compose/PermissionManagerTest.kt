package io.github.ahmadrahahleh91.permissionx.compose

import androidx.lifecycle.SavedStateHandle
import io.github.ahmadrahahleh91.permissionx.ConfigurationIssue
import io.github.ahmadrahahleh91.permissionx.LimitedPermission
import io.github.ahmadrahahleh91.permissionx.LocationPrecision
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.PermissionsResult
import io.github.ahmadrahahleh91.permissionx.android.AndroidPermissionResolution
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PermissionManagerTest {
    @Test
    fun `activity holder returns one manager and updates its platform`() {
        val holder = PermissionManagerHolder(SavedStateHandle())
        val firstPlatform = ScriptedPlatform()
        val secondPlatform =
            ScriptedPlatform(initial = mapOf(Permission.Camera.id to PermissionStatus.Granted))

        val first = holder.manager(firstPlatform)
        val second = holder.manager(secondPlatform)

        assertSame(first, second)
        assertEquals(PermissionStatus.Granted, second.refresh(Permission.Camera))
    }

    @Test
    fun `background location uses a separate runtime stage on Android 10`() {
        val background = Permission.Location(LocationPrecision.Precise, background = true)
        val foreground = background.copy(background = false)
        val platform = ScriptedPlatform(backgroundUsesRuntimeDialog = true)
        val manager = PermissionManager(platform)
        val launches = mutableListOf<List<String>>()
        manager.bindRuntimeLauncher { launches += it.toList() }

        manager.request(required = setOf(background))

        assertEquals(
            listOf(
                "android.permission.ACCESS_COARSE_LOCATION",
                "android.permission.ACCESS_FINE_LOCATION",
            ),
            launches.single(),
        )
        platform.grant(foreground)
        manager.onRuntimeResult()
        assertEquals(
            listOf("android.permission.ACCESS_BACKGROUND_LOCATION"),
            launches.last(),
        )
    }

    @Test
    fun `denied foreground blocks background without recommending settings`() {
        val background = Permission.Location(LocationPrecision.Precise, background = true)
        val foreground = background.copy(background = false)
        val platform = ScriptedPlatform()
        val manager = PermissionManager(platform)
        var result: PermissionsResult? = null
        manager.bindRuntimeLauncher {}

        manager.request(required = setOf(background)) { result = it }
        platform.deny(foreground, PermissionAction.ShowRationale)
        manager.onRuntimeResult()

        val completed = requireNotNull(result)
        assertEquals(listOf(background), completed.items.map { it.permission })
        assertEquals(foreground, completed[background]?.blockedBy)
        assertTrue(completed.settingsRequired.isEmpty())
    }

    @Test
    fun `shared manager exposes a prompt only to the state that owns the request`() {
        val platform =
            ScriptedPlatform(
                initial =
                    mapOf(
                        Permission.Camera.id to
                            PermissionStatus.Denied(PermissionAction.ShowRationale)
                    )
            )
        val manager = PermissionManager(platform)
        val cameraState = PermissionState(manager, "camera-owner", Permission.Camera)
        val otherState = PermissionState(manager, "other-owner", Permission.Camera)

        cameraState.request()

        assertEquals(
            PermissionPrompt.Rationale(listOf(Permission.Camera)),
            cameraState.pendingPrompt,
        )
        assertEquals(null, otherState.pendingPrompt)
    }

    @Test
    fun `limited state follows its explicit recovery action`() {
        val limited =
            PermissionStatus.Limited(
                LimitedPermission.PlatformDefined("scoped"),
                PermissionAction.OpenSettings,
            )
        val manager =
            PermissionManager(ScriptedPlatform(initial = mapOf(Permission.Camera.id to limited)))

        manager.request(required = setOf(Permission.Camera))

        assertEquals(
            PermissionPrompt.SettingsRequired(listOf(Permission.Camera)),
            manager.pendingPrompt,
        )
    }

    @Test
    fun `restored manager reconciles an in-flight runtime request without callbacks`() {
        val platform = ScriptedPlatform()
        var saved: PermissionManagerSnapshot? = null
        val original =
            PermissionManager(
                platform = platform,
                saveState = { saved = it },
            )
        original.bindRuntimeLauncher {}
        original.request("restored-owner", required = setOf(Permission.Camera))

        val restored = PermissionManager(platform = platform, restoredState = saved)
        platform.grant(Permission.Camera)
        restored.onRuntimeResult()

        assertTrue(requireNotNull(restored.result("restored-owner")).canContinue)
    }

    @Test
    fun `denial flow moves from native request to rationale then settings recovery`() {
        val platform = ScriptedPlatform()
        val manager = PermissionManager(platform)
        var launches = 0
        manager.bindRuntimeLauncher { launches += 1 }

        manager.request(required = setOf(Permission.Camera))
        assertEquals(1, launches)
        platform.deny(Permission.Camera, PermissionAction.ShowRationale)
        manager.onRuntimeResult()

        manager.request(required = setOf(Permission.Camera))
        assertEquals(PermissionPrompt.Rationale(listOf(Permission.Camera)), manager.pendingPrompt)
        manager.confirmPrompt()
        assertEquals(2, launches)
        platform.deny(Permission.Camera, PermissionAction.OpenSettings)
        manager.onRuntimeResult()

        manager.request(required = setOf(Permission.Camera))
        assertEquals(
            PermissionPrompt.SettingsRequired(listOf(Permission.Camera)),
            manager.pendingPrompt,
        )
    }

    @Test
    fun `rapid identical requests coalesce into one Android launch`() {
        val platform = ScriptedPlatform()
        val manager = PermissionManager(platform)
        var launches = 0
        var callbacks = 0
        manager.bindRuntimeLauncher { launches += 1 }

        manager.request(required = setOf(Permission.Camera)) { callbacks += 1 }
        manager.request(required = setOf(Permission.Camera)) { callbacks += 1 }

        assertEquals(1, launches)
        platform.grant(Permission.Camera)
        manager.onRuntimeResult()
        assertEquals(2, callbacks)
    }

    @Test
    fun `compatible required and optional permissions launch in one batch`() {
        val platform = ScriptedPlatform()
        val manager = PermissionManager(platform)
        val launches = mutableListOf<List<String>>()
        var result: PermissionsResult? = null
        manager.bindRuntimeLauncher { launches += it.toList() }

        manager.request(
            required = setOf(Permission.Camera),
            optional = setOf(Permission.Microphone),
        ) {
            result = it
        }

        assertEquals(
            listOf("android.permission.CAMERA", "android.permission.RECORD_AUDIO"),
            launches.single(),
        )
        platform.grant(Permission.Camera)
        manager.onRuntimeResult()

        val completed = requireNotNull(result)
        assertTrue(completed.canContinue)
        assertEquals(
            PermissionStatus.Denied(PermissionAction.ShowRationale),
            completed[Permission.Microphone]?.status,
        )
    }

    @Test
    fun `second request exposes one rationale prompt then launches after confirmation`() {
        val platform =
            ScriptedPlatform(
                initial =
                    mapOf(
                        Permission.Camera.id to
                            PermissionStatus.Denied(PermissionAction.ShowRationale)
                    )
            )
        val manager = PermissionManager(platform)
        var launches = 0
        manager.bindRuntimeLauncher { launches += 1 }

        manager.request(required = setOf(Permission.Camera))

        assertEquals(PermissionPrompt.Rationale(listOf(Permission.Camera)), manager.pendingPrompt)
        assertEquals(0, launches)
        manager.confirmPrompt()
        assertEquals(1, launches)
    }

    @Test
    fun `blocked runtime permission exposes settings recovery and refreshes on return`() {
        val platform =
            ScriptedPlatform(
                initial =
                    mapOf(
                        Permission.Camera.id to
                            PermissionStatus.Denied(PermissionAction.OpenSettings)
                    )
            )
        val manager = PermissionManager(platform)
        var result: PermissionsResult? = null

        manager.request(required = setOf(Permission.Camera)) { result = it }

        assertEquals(
            PermissionPrompt.SettingsRequired(listOf(Permission.Camera)),
            manager.pendingPrompt,
        )
        manager.confirmPrompt()
        assertEquals(listOf<Permission>(Permission.Camera), platform.openedSettings)
        platform.grant(Permission.Camera)
        manager.onResume()

        assertTrue(requireNotNull(result).canContinue)
    }

    @Test
    fun `dismissing rationale completes without launching later permissions`() {
        val platform =
            ScriptedPlatform(
                initial =
                    mapOf(
                        Permission.Camera.id to
                            PermissionStatus.Denied(PermissionAction.ShowRationale),
                        Permission.Microphone.id to
                            PermissionStatus.Denied(PermissionAction.ShowRationale),
                    )
            )
        val manager = PermissionManager(platform)
        var result: PermissionsResult? = null

        manager.request(
            required = setOf(Permission.Camera),
            optional = setOf(Permission.Microphone),
        ) {
            result = it
        }
        manager.dismissPrompt()

        assertFalse(requireNotNull(result).completed)
        assertEquals(emptyList<Permission>(), platform.markedRequests)
    }

    @Test
    fun `background location automatically inserts and enforces foreground stage`() {
        val background = Permission.Location(LocationPrecision.Precise, background = true)
        val foreground = background.copy(background = false)
        val platform = ScriptedPlatform()
        val manager = PermissionManager(platform)
        val launches = mutableListOf<List<String>>()
        manager.bindRuntimeLauncher { launches += it.toList() }

        manager.request(required = setOf(background))

        assertEquals(
            listOf(
                "android.permission.ACCESS_COARSE_LOCATION",
                "android.permission.ACCESS_FINE_LOCATION",
            ),
            launches.single(),
        )
        platform.grant(foreground)
        manager.onRuntimeResult()
        assertEquals(PermissionPrompt.SettingsRequired(listOf(background)), manager.pendingPrompt)
    }

    @Test
    fun `first ask education waits for the owning state to confirm and coalesces taps`() {
        val platform = ScriptedPlatform()
        val manager = PermissionManager(platform)
        val state = PermissionState(manager, "camera", Permission.Camera)
        val sibling = PermissionState(manager, "sibling", Permission.Camera)
        var launches = 0
        var callbacks = 0
        manager.bindRuntimeLauncher { launches += 1 }

        repeat(2) { state.request(showRationaleBeforeRequest = true) { callbacks += 1 } }

        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(listOf(Permission.Camera)),
            state.pendingPrompt,
        )
        assertEquals(null, sibling.pendingPrompt)
        assertEquals(0, launches)
        assertTrue(platform.markedRequests.isEmpty())
        sibling.confirmPrompt()
        assertEquals(0, launches)
        state.confirmPrompt()
        state.confirmPrompt()
        assertEquals(1, launches)
        assertEquals(null, state.pendingPrompt)
        platform.grant(Permission.Camera)
        manager.onRuntimeResult()
        assertEquals(2, callbacks)
        assertEquals(PermissionStatus.Granted, state.lastResult?.status)
    }

    @Test
    fun `dismissing first ask education preserves history and advances queued requests`() {
        val platform = ScriptedPlatform()
        val manager = PermissionManager(platform)
        var cancelled: PermissionsResult? = null
        val launches = mutableListOf<List<String>>()
        manager.bindRuntimeLauncher { launches += it.toList() }
        manager.request(required = setOf(Permission.Camera), showRationaleBeforeRequest = true) {
            cancelled = it
        }
        manager.request(required = setOf(Permission.Microphone))

        manager.dismissPrompt()

        assertFalse(requireNotNull(cancelled).completed)
        assertEquals(
            PermissionStatus.Denied(PermissionAction.Request),
            cancelled[Permission.Camera]?.status,
        )
        assertEquals(listOf<Permission>(Permission.Microphone), platform.markedRequests)
        assertEquals(listOf(listOf("android.permission.RECORD_AUDIO")), launches)
    }

    @Test
    fun `education combines first ask and retry permissions in one runtime batch`() {
        val platform =
            ScriptedPlatform(
                initial =
                    mapOf(
                        Permission.Microphone.id to
                            PermissionStatus.Denied(PermissionAction.ShowRationale)
                    )
            )
        val manager = PermissionManager(platform)
        val state =
            PermissionsState(
                manager,
                "feature",
                setOf(Permission.Camera),
                setOf(Permission.Microphone),
            )
        val launches = mutableListOf<List<String>>()
        manager.bindRuntimeLauncher { launches += it.toList() }

        state.request(showRationaleBeforeRequest = true)
        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(
                listOf(Permission.Camera, Permission.Microphone)
            ),
            state.pendingPrompt,
        )
        assertTrue(launches.isEmpty())
        state.confirmPrompt()
        assertEquals(
            listOf("android.permission.CAMERA", "android.permission.RECORD_AUDIO"),
            launches.single(),
        )
        platform.grant(Permission.Camera)
        manager.onRuntimeResult()
        assertEquals(null, state.pendingPrompt)
        assertTrue(requireNotNull(state.lastResult).canContinue)
    }

    @Test
    fun `education skips satisfied permissions and retains settings recovery`() {
        val platform =
            ScriptedPlatform(
                initial =
                    mapOf(
                        Permission.Camera.id to PermissionStatus.Granted,
                        Permission.Microphone.id to
                            PermissionStatus.Denied(PermissionAction.OpenSettings),
                    )
            )
        val manager = PermissionManager(platform)
        var result: PermissionsResult? = null
        manager.request(required = setOf(Permission.Camera), showRationaleBeforeRequest = true) {
            result = it
        }
        assertTrue(requireNotNull(result).canContinue)
        assertEquals(null, manager.pendingPrompt)

        manager.request(
            required = setOf(Permission.Camera, Permission.Microphone),
            showRationaleBeforeRequest = true,
        )
        assertEquals(
            PermissionPrompt.SettingsRequired(listOf(Permission.Microphone)),
            manager.pendingPrompt,
        )
        assertTrue(platform.markedRequests.isEmpty())
    }

    @Test
    fun `restored education and queued opt in survive recreation`() {
        val platform = ScriptedPlatform()
        var saved: PermissionManagerSnapshot? = null
        val original = PermissionManager(platform, saveState = { saved = it })
        original.request(
            "camera",
            required = setOf(Permission.Camera),
            showRationaleBeforeRequest = true,
        )
        original.request(
            "microphone",
            required = setOf(Permission.Microphone),
            showRationaleBeforeRequest = true,
        )
        val restored = PermissionManager(platform, restoredState = saved)
        var launches = 0
        restored.bindRuntimeLauncher { launches += 1 }

        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(listOf(Permission.Camera)),
            restored.prompt("camera"),
        )
        assertEquals(0, launches)
        restored.confirmPrompt()
        platform.grant(Permission.Camera)
        restored.onRuntimeResult()
        assertEquals(1, launches)
        assertTrue(requireNotNull(restored.result("camera")).canContinue)
        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(listOf(Permission.Microphone)),
            restored.prompt("microphone"),
        )
        restored.confirmPrompt()
        assertEquals(2, launches)
    }

    @Test
    fun `each background location runtime stage gets education when opted in`() {
        val background = Permission.Location(LocationPrecision.Precise, background = true)
        val foreground = background.copy(background = false)
        val platform = ScriptedPlatform(backgroundUsesRuntimeDialog = true)
        val manager = PermissionManager(platform)
        var launches = 0
        manager.bindRuntimeLauncher { launches += 1 }
        manager.request(required = setOf(background), showRationaleBeforeRequest = true)
        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(listOf(foreground)),
            manager.pendingPrompt,
        )
        assertEquals(0, launches)
        manager.confirmPrompt()
        platform.grant(foreground)
        manager.onRuntimeResult()
        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(listOf(background)),
            manager.pendingPrompt,
        )
        assertEquals(1, launches)
        manager.confirmPrompt()
        assertEquals(2, launches)
    }

    @Test
    fun `requests with different education options do not coalesce`() {
        val manager = PermissionManager(ScriptedPlatform())
        var first: PermissionsResult? = null
        var second: PermissionsResult? = null
        var launches = 0
        manager.bindRuntimeLauncher { launches += 1 }
        manager.request(required = setOf(Permission.Camera), showRationaleBeforeRequest = true) {
            first = it
        }
        manager.request(required = setOf(Permission.Camera)) { second = it }
        manager.dismissPrompt()
        assertFalse(requireNotNull(first).completed)
        assertEquals(null, second)
        assertEquals(1, launches)
    }

    private class ScriptedPlatform(
        initial: Map<io.github.ahmadrahahleh91.permissionx.PermissionId, PermissionStatus> =
            emptyMap(),
        private val backgroundUsesRuntimeDialog: Boolean = false,
    ) : PermissionPlatform {
        val markedRequests = mutableListOf<Permission>()
        val openedSettings = mutableListOf<Permission>()
        private val statuses = initial.toMutableMap()

        fun grant(permission: Permission) {
            statuses[permission.id] = PermissionStatus.Granted
        }

        fun deny(permission: Permission, nextAction: PermissionAction) {
            statuses[permission.id] = PermissionStatus.Denied(nextAction)
        }

        override fun check(permission: Permission): PermissionStatus =
            statuses[permission.id] ?: PermissionStatus.Denied(PermissionAction.Request)

        override fun resolution(permission: Permission): AndroidPermissionResolution =
            when (permission) {
                Permission.Camera ->
                    AndroidPermissionResolution.Runtime(listOf("android.permission.CAMERA"))
                Permission.Microphone ->
                    AndroidPermissionResolution.Runtime(listOf("android.permission.RECORD_AUDIO"))
                is Permission.Location ->
                    if (permission.background) {
                        if (backgroundUsesRuntimeDialog) {
                            AndroidPermissionResolution.Runtime(
                                listOf("android.permission.ACCESS_BACKGROUND_LOCATION")
                            )
                        } else {
                            AndroidPermissionResolution.Special(
                                io.github.ahmadrahahleh91.permissionx.android.SpecialPermissionType
                                    .BackgroundLocationSettings
                            )
                        }
                    } else {
                        AndroidPermissionResolution.Runtime(
                            listOf(
                                "android.permission.ACCESS_COARSE_LOCATION",
                                "android.permission.ACCESS_FINE_LOCATION",
                            )
                        )
                    }
                else -> AndroidPermissionResolution.NotRequired
            }

        override fun manifestIssues(permission: Permission): List<ConfigurationIssue> = emptyList()

        override fun runtimePermissions(permission: Permission): List<String> =
            (resolution(permission) as? AndroidPermissionResolution.Runtime)?.permissions.orEmpty()

        override fun markRequestStarted(permission: Permission) {
            markedRequests += permission
            if (statuses[permission.id] == null) {
                statuses[permission.id] = PermissionStatus.Denied(PermissionAction.ShowRationale)
            }
        }

        override fun openSettings(permission: Permission): Boolean {
            openedSettings += permission
            return true
        }
    }
}
