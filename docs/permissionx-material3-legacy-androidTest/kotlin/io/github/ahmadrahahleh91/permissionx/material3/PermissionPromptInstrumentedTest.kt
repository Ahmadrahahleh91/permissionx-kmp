package io.github.ahmadrahahleh91.permissionx.material3

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt as PromptModel
import io.github.ahmadrahahleh91.permissionx.compose.PermissionPromptState
import org.junit.Rule
import org.junit.Test

class PermissionPromptInstrumentedTest {
    @get:Rule public val composeRule = createComposeRule()

    @Test
    fun rationaleStateRendersApplicationCopyAndBothChoices() {
        val state = FakePromptState(PromptModel.Rationale(listOf(Permission.Camera)))
        composeRule.setContent {
            PermissionPrompt(
                state = state,
                rationaleTitle = "Camera access",
                rationaleDescription = "Scan a barcode after you choose Continue.",
            )
        }

        composeRule.onNodeWithText("Camera access").assertIsDisplayed()
        composeRule.onNodeWithText("Scan a barcode after you choose Continue.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertIsDisplayed()
        composeRule.onNodeWithText("Not now").assertIsDisplayed()
    }

    private class FakePromptState(override val pendingPrompt: PromptModel?) :
        PermissionPromptState {
        override fun confirmPrompt() = Unit

        override fun dismissPrompt() = Unit

        override fun openSettings(permission: Permission): Boolean = false
    }
}
