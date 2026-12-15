@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
package io.github.ahmadrahahleh91.permissionx.compose

import androidx.compose.runtime.*
import io.github.ahmadrahahleh91.permissionx.*
import io.github.ahmadrahahleh91.permissionx.ios.IosPermissionPlatform
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationDidBecomeActiveNotification

/** One main-thread coordinator on iOS. Native requests are serialized, never batched. */
@Stable
public actual class PermissionManager private constructor(
    private val platform: IosPermissionPlatform?,
    private val previewStatuses: Map<PermissionId, PermissionStatus> = emptyMap(),
    private val rationalePermissions: Set<PermissionId> = emptySet(),
) : PermissionPromptState {
    private val statuses = mutableStateMapOf<PermissionId, PermissionStatus>()
    private val observed = mutableMapOf<PermissionId, Permission>()
    private val results = mutableStateMapOf<String, PermissionsResult>()
    private val queue = ArrayDeque<Request>()
    private var active: Request? = null
    private var waiting = false
    private var settingsPermission: Permission? = null
    private var shownPrompt by mutableStateOf<PermissionPrompt?>(null)
    private var promptOwner by mutableStateOf<String?>(null)
    private var observer: Any? = null
    private var attachments = 0
    private data class Request(val owner: String, val required: Set<Permission>, val optional: Set<Permission>, val explain: Boolean, val callback: (PermissionsResult) -> Unit) {
        val callbacks = mutableListOf(callback)
        val remaining = (required + optional).distinctBy { it.id }.toMutableList()
    }
    actual override val pendingPrompt: PermissionPrompt? get() = shownPrompt
    private fun check(permission: Permission): PermissionStatus = platform?.check(permission) ?: previewStatuses[permission.id] ?: PermissionStatus.Denied(if (permission.id in rationalePermissions) PermissionAction.ShowRationale else PermissionAction.Request)
    public actual fun status(permission: Permission): PermissionStatus = statuses[permission.id] ?: check(permission)
    public actual fun refresh(permission: Permission): PermissionStatus {
        observed[permission.id] = permission
        statuses[permission.id] = check(permission)
        platform?.refresh(permission) { statuses[permission.id] = it }
        return status(permission)
    }
    public actual fun request(required: Set<Permission>, optional: Set<Permission>, onResult: (PermissionsResult) -> Unit) = request("direct", required, optional, false, onResult)
    public actual fun request(required: Set<Permission>, optional: Set<Permission>, showRationaleBeforeRequest: Boolean, onResult: (PermissionsResult) -> Unit) = request("direct", required, optional, showRationaleBeforeRequest, onResult)
    internal actual fun request(ownerKey: String, required: Set<Permission>, optional: Set<Permission>, showRationaleBeforeRequest: Boolean, onResult: (PermissionsResult) -> Unit) {
        require((required + optional).isNotEmpty())
        require(required.map { it.id }.intersect(optional.map { it.id }.toSet()).isEmpty())
        val duplicate = active?.takeIf { it.owner == ownerKey && it.required == required && it.optional == optional && it.explain == showRationaleBeforeRequest }
            ?: queue.firstOrNull { it.owner == ownerKey && it.required == required && it.optional == optional && it.explain == showRationaleBeforeRequest }
        if (duplicate != null) { duplicate.callbacks.add(onResult); return }
        results.remove(ownerKey)
        queue.addLast(Request(ownerKey, required, optional, showRationaleBeforeRequest, onResult))
        next()
    }
    private fun next() {
        if (active == null) active = queue.removeFirstOrNull()
        val request = active ?: return
        if (waiting || shownPrompt != null || settingsPermission != null) return
        val permission = request.remaining.firstOrNull() ?: run { finish(true); return }
        waiting = true
        observe(permission) { status ->
            waiting = false
            if (active !== request) return@observe
            val action = when (status) { is PermissionStatus.Denied -> status.nextAction; is PermissionStatus.Limited -> status.nextAction; else -> PermissionAction.None }
            when {
                action == PermissionAction.OpenSettings -> show(PermissionPrompt.SettingsRequired(listOf(permission)))
                action == PermissionAction.ShowRationale -> show(PermissionPrompt.Rationale(listOf(permission)))
                action == PermissionAction.Request && request.explain -> show(PermissionPrompt.RationaleBeforeRequest(listOf(permission)))
                action == PermissionAction.Request -> launch(permission)
                else -> advance(permission)
            }
        }
    }
    private fun observe(permission: Permission, callback: (PermissionStatus) -> Unit) {
        observed[permission.id] = permission
        val update: (PermissionStatus) -> Unit = { statuses[permission.id] = it; callback(it) }
        if (platform != null) platform.refresh(permission, update) else update(check(permission))
    }
    private fun show(prompt: PermissionPrompt) { promptOwner = active?.owner; shownPrompt = prompt }
    private fun clear() { shownPrompt = null; promptOwner = null }
    private fun launch(permission: Permission) {
        waiting = true
        val request = active
        val callback: (PermissionStatus) -> Unit = {
            statuses[permission.id] = it
            waiting = false
            if (active === request) advance(permission)
        }
        if (platform != null) platform.request(permission, callback) else callback(check(permission))
    }
    private fun advance(permission: Permission) { active?.remaining?.removeAll { it.id == permission.id }; next() }
    private fun finish(completed: Boolean) {
        val request = active ?: return
        clear(); active = null; waiting = false; settingsPermission = null
        val result = PermissionsResult((request.required + request.optional).distinctBy { it.id }.map { PermissionResult(it, status(it)) }, request.required.map { it.id }.toSet(), completed)
        results[request.owner] = result
        try { request.callbacks.forEach { it(result) } } finally { next() }
    }
    actual override fun confirmPrompt() { promptOwner?.let { confirmPrompt(it) } }
    internal actual fun confirmPrompt(ownerKey: String) {
        val prompt = prompt(ownerKey) ?: return
        val permission = prompt.permissions.firstOrNull() ?: return
        if (prompt is PermissionPrompt.SettingsRequired) openSettings(ownerKey, permission) else { clear(); launch(permission) }
    }
    actual override fun dismissPrompt() { promptOwner?.let { dismissPrompt(it) } }
    internal actual fun dismissPrompt(ownerKey: String) { if (promptOwner == ownerKey) finish(false) }
    actual override fun openSettings(permission: Permission): Boolean = openSettings(active?.owner ?: "direct", permission)
    internal actual fun openSettings(ownerKey: String, permission: Permission): Boolean {
        if (active?.owner != ownerKey || active?.remaining?.none { it.id == permission.id } != false) return false
        clear(); settingsPermission = permission
        val opened = platform?.openSettings {
            if (settingsPermission == permission) {
                settingsPermission = null
                statuses[permission.id] = PermissionStatus.Unavailable(UnavailableReason.NoResolvableSettingsActivity)
                advance(permission)
            }
        } ?: false
        if (!opened) { settingsPermission = null; statuses[permission.id] = PermissionStatus.Unavailable(UnavailableReason.NoResolvableSettingsActivity); advance(permission) }
        return opened
    }
    internal actual fun prompt(ownerKey: String): PermissionPrompt? = shownPrompt.takeIf { promptOwner == ownerKey }
    internal actual fun result(ownerKey: String): PermissionsResult? = results[ownerKey]
    internal fun attach() {
        attachments++
        if (observer == null) observer = NSNotificationCenter.defaultCenter.addObserverForName(UIApplicationDidBecomeActiveNotification, null, NSOperationQueue.mainQueue) { _ ->
            observed.values.toList().forEach { refresh(it) }
            settingsPermission?.let { permission -> settingsPermission = null; waiting = true; observe(permission) { waiting = false; advance(permission) } }
        }
    }
    internal fun detach() {
        attachments--
        if (attachments == 0 && active == null) { observer?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }; observer = null }
    }
    public actual companion object {
        public actual fun preview(statuses: Map<PermissionId, PermissionStatus>, rationalePermissions: Set<PermissionId>): PermissionManager = PermissionManager(null, statuses, rationalePermissions)
        internal fun native(): PermissionManager = PermissionManager(IosPermissionPlatform())
    }
}
private val sharedIosManager by lazy { PermissionManager.native() }
@Composable
public actual fun rememberPermissionManager(): PermissionManager {
    val manager = sharedIosManager
    DisposableEffect(manager) { manager.attach(); onDispose { manager.detach() } }
    return manager
}
