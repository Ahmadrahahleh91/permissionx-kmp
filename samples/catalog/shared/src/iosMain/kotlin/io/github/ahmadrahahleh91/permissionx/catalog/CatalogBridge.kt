package io.github.ahmadrahahleh91.permissionx.catalog
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
public fun createPermissionXCatalogViewController(): UIViewController = ComposeUIViewController { PermissionXCatalogApp() }
