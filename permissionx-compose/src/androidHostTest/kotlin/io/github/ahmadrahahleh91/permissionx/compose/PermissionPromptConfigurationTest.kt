package io.github.ahmadrahahleh91.permissionx.compose

import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionPromptConfigurationTest {
    @Test
    fun `state configuration makes request show education before the first Android request`() {
        val manager = PermissionManager.preview(emptyMap())
        val state = PermissionState(manager, "camera", Permission.Camera)
        state.showRationaleBeforeRequest = true

        state.request()

        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(listOf(Permission.Camera)),
            state.pendingPrompt,
        )
    }

    @Test
    fun `grouped state configuration applies to required and optional permissions together`() {
        val manager = PermissionManager.preview(emptyMap())
        val state =
            PermissionsState(
                manager,
                "video-call",
                required = setOf(Permission.Camera),
                optional = setOf(Permission.Microphone),
            )
        state.showRationaleBeforeRequest = true

        state.request()

        assertEquals(
            PermissionPrompt.RationaleBeforeRequest(
                listOf(Permission.Camera, Permission.Microphone)
            ),
            state.pendingPrompt,
        )
    }

    @Test
    fun `prompt scope delegates confirm and dismissal to its state`() {
        val state = RecordingPromptState()
        val scope =
            PermissionPromptScope(
                PermissionPrompt.RationaleBeforeRequest(listOf(Permission.Camera)),
                state,
            )

        scope.confirm()
        scope.dismiss()

        assertTrue(state.confirmed)
        assertTrue(state.dismissed)
        assertFalse(state.openedSettings)
    }

    @Test
    fun `single permission convenience state distinguishes grants limits and recovery actions`() {
        val manager =
            PermissionManager.preview(
                mapOf(
                    Permission.Camera.id to PermissionStatus.Granted,
                    Permission.Microphone.id to
                        PermissionStatus.Limited(
                            detail =
                                io.github.ahmadrahahleh91.permissionx.LimitedPermission
                                    .PlatformDefined("scoped"),
                            nextAction = PermissionAction.Request,
                        ),
                    Permission.Contacts.id to
                        PermissionStatus.Denied(PermissionAction.OpenSettings),
                )
            )

        val granted = PermissionState(manager, "camera", Permission.Camera)
        val limited = PermissionState(manager, "microphone", Permission.Microphone)
        val settings = PermissionState(manager, "contacts", Permission.Contacts)

        assertTrue(granted.isGranted)
        assertTrue(granted.canUse)
        assertFalse(granted.needsRequest)
        assertTrue(limited.isLimited)
        assertFalse(limited.canUse)
        assertTrue(limited.needsRequest)
        assertTrue(settings.needsSettings)
    }

    @Test
    fun `grouped convenience state reports current required optional and settings state`() {
        val manager =
            PermissionManager.preview(
                mapOf(
                    Permission.Camera.id to PermissionStatus.Granted,
                    Permission.Microphone.id to PermissionStatus.NotRequired,
                    Permission.Contacts.id to
                        PermissionStatus.Denied(PermissionAction.OpenSettings),
                )
            )
        val state =
            PermissionsState(
                manager,
                "call",
                required = setOf(Permission.Camera, Permission.Microphone),
                optional = setOf(Permission.Contacts),
            )

        assertFalse(state.areRequiredGranted)
        assertTrue(state.canContinue)
        assertTrue(state.deniedRequired.isEmpty())
        assertEquals(setOf(Permission.Contacts), state.deniedOptional)
        assertEquals(setOf(Permission.Contacts), state.settingsRequired)
    }

    private class RecordingPromptState : PermissionPromptState {
        override val pendingPrompt: PermissionPrompt? = null
        var confirmed: Boolean = false
        var dismissed: Boolean = false
        var openedSettings: Boolean = false

        override fun confirmPrompt() {
            confirmed = true
        }

        override fun dismissPrompt() {
            dismissed = true
        }

        override fun openSettings(permission: Permission): Boolean {
            openedSettings = true
            return true
        }
    }
}
