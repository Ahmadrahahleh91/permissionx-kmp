@file:JvmName("RememberPermissionStateKt")
@file:JvmMultifileClass

package io.github.ahmadrahahleh91.permissionx.compose

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.android.AndroidPermissionChecker
import io.github.ahmadrahahleh91.permissionx.android.PermissionSettingsNavigator
import java.util.UUID

/** Returns the one request manager retained for the current Activity. */
@Composable
public actual fun rememberPermissionManager(): PermissionManager {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val activity = remember(context) { context.findActivity() }
    val checker = remember(appContext) { AndroidPermissionChecker(appContext) }
    val navigator = remember(appContext) { PermissionSettingsNavigator(appContext) }
    val platform =
        remember(checker, navigator, activity) {
            AndroidPermissionPlatform(checker, navigator, activity)
        }
    val holder =
        viewModel<PermissionManagerHolder> {
            PermissionManagerHolder(createSavedStateHandle())
        }
    val manager = holder.manager(platform)
    val registry = requireNotNull(LocalActivityResultRegistryOwner.current).activityResultRegistry
    val lifecycleOwner = LocalLifecycleOwner.current
    val attachment = remember(manager, registry, lifecycleOwner) { Any() }

    DisposableEffect(manager, registry, lifecycleOwner) {
        manager.attach(attachment, registry)
        val observer =
            object : DefaultLifecycleObserver {
                override fun onResume(owner: LifecycleOwner) {
                    manager.onResume(attachment)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            manager.detach(attachment, registry)
        }
    }
    return manager
}

internal class PermissionManagerHolder(private val savedStateHandle: SavedStateHandle) :
    ViewModel() {
    private var retainedManager: PermissionManager? = null

    fun manager(platform: PermissionPlatform): PermissionManager {
        retainedManager?.let {
            it.updatePlatform(platform)
            return it
        }
        return PermissionManager(
                platform = platform,
                registryKey =
                    savedStateHandle.get<String>(REGISTRY_KEY)
                        ?: "permissionx:${UUID.randomUUID()}"
                            .also {
                                savedStateHandle[REGISTRY_KEY] = it
                            },
                restoredState = savedStateHandle[MANAGER_STATE],
                saveState = { state -> savedStateHandle[MANAGER_STATE] = state },
            )
            .also { retainedManager = it }
    }

    override fun onCleared() {
        retainedManager?.close()
    }

    private companion object {
        const val REGISTRY_KEY: String = "permissionx.registry-key"
        const val MANAGER_STATE: String = "permissionx.manager-state"
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
