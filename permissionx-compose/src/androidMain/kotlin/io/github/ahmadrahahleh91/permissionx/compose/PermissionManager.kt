package io.github.ahmadrahahleh91.permissionx.compose

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.MainThread
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import io.github.ahmadrahahleh91.permissionx.Permission
import io.github.ahmadrahahleh91.permissionx.PermissionAction
import io.github.ahmadrahahleh91.permissionx.PermissionId
import io.github.ahmadrahahleh91.permissionx.PermissionPrompt
import io.github.ahmadrahahleh91.permissionx.PermissionResult
import io.github.ahmadrahahleh91.permissionx.PermissionStatus
import io.github.ahmadrahahleh91.permissionx.PermissionsResult
import io.github.ahmadrahahleh91.permissionx.UnavailableReason
import io.github.ahmadrahahleh91.permissionx.android.AndroidPermissionResolution
import io.github.ahmadrahahleh91.permissionx.isSatisfied
import java.util.UUID

/**
 * Activity-retained coordinator for permission checks, staged requests, prompts, and Settings round
 * trips. Public operations must be called on the main thread.
 */
@MainThread
@Stable
public actual class PermissionManager
internal constructor(
    private var platform: PermissionPlatform,
    private val registryKey: String = "permissionx:${UUID.randomUUID()}",
    restoredState: PermissionManagerSnapshot? = null,
    private val saveState: ((PermissionManagerSnapshot?) -> Unit)? = null,
) : PermissionPromptState {
    private val statuses = mutableStateMapOf<PermissionId, PermissionStatus>()
    private val observed = mutableMapOf<PermissionId, Permission>()
    private val completedResults = mutableStateMapOf<String, PermissionsResult>()
    private val pending = ArrayDeque<PendingRequest>()
    private var active: PendingRequest? = null
    private var activeRuntimeBatch: List<Permission> = emptyList()
    private var awaitingSettings: Permission? = null
    private var promptOwner: String? = null
    private val promptState = mutableStateOf<PermissionPrompt?>(null)
    private val attachments = linkedSetOf<Any>()
    private var primaryAttachment: Any? = null
    private var registry: ActivityResultRegistry? = null
    private var launcher: ActivityResultLauncher<Array<String>>? = null
    private var testLauncher: ((Array<String>) -> Unit)? = null

    init {
        restore(restoredState)
    }

    actual override val pendingPrompt: PermissionPrompt?
        get() = promptState.value

    public actual fun status(permission: Permission): PermissionStatus =
        statuses[permission.id] ?: platform.check(permission)

    public actual fun refresh(permission: Permission): PermissionStatus =
        platform.check(permission).also {
            observed[permission.id] = permission
            statuses[permission.id] = it
        }

    /** Queues a request made directly through this manager. */
    public actual fun request(
        required: Set<Permission>,
        optional: Set<Permission>,
        onResult: (PermissionsResult) -> Unit,
    ) {
        request(DIRECT_OWNER, required, optional, onResult = onResult)
    }

    /**
     * Queues a request with optional education before each runtime batch, including the first ask.
     * Render [pendingPrompt] and call [confirmPrompt] to proceed or [dismissPrompt] to cancel.
     * Already satisfied permissions are skipped and Settings recovery keeps its own prompt.
     */
    public actual fun request(
        required: Set<Permission>,
        optional: Set<Permission>,
        showRationaleBeforeRequest: Boolean,
        onResult: (PermissionsResult) -> Unit,
    ) {
        request(DIRECT_OWNER, required, optional, showRationaleBeforeRequest, onResult)
    }

    internal actual fun request(
        ownerKey: String,
        required: Set<Permission>,
        optional: Set<Permission>,
        showRationaleBeforeRequest: Boolean,
        onResult: (PermissionsResult) -> Unit,
    ) {
        require(required.isNotEmpty() || optional.isNotEmpty()) {
            "At least one permission must be requested."
        }
        require(
            required.map(Permission::id).intersect(optional.map(Permission::id).toSet()).isEmpty()
        ) {
            "A permission cannot be both required and optional."
        }

        completedResults.remove(ownerKey)
        val effective = expandLocationPrerequisites(required + optional)
        val existing =
            active?.takeIf {
                it.sameRequest(ownerKey, required, optional, showRationaleBeforeRequest)
            }
                ?: pending.firstOrNull {
                    it.sameRequest(ownerKey, required, optional, showRationaleBeforeRequest)
                }
        if (existing != null) {
            existing.callbacks += onResult
            return
        }

        pending +=
            PendingRequest(
                ownerKey = ownerKey,
                required = required,
                optional = optional,
                showRationaleBeforeRequest = showRationaleBeforeRequest,
                remaining = effective.toMutableList(),
                callbacks = mutableListOf(onResult),
            )
        persist()
        advanceQueue()
    }

    actual override fun confirmPrompt() {
        promptOwner?.let(::confirmPrompt)
    }

    internal actual fun confirmPrompt(ownerKey: String) {
        if (promptOwner != ownerKey) return
        when (val prompt = promptState.value) {
            is PermissionPrompt.RationaleBeforeRequest,
            is PermissionPrompt.Rationale -> {
                clearPrompt()
                launchRuntime(prompt.permissions)
            }
            is PermissionPrompt.SettingsRequired -> {
                prompt.permissions.firstOrNull()?.let { openSettings(ownerKey, it) }
            }
            null -> Unit
        }
    }

    actual override fun dismissPrompt() {
        promptOwner?.let(::dismissPrompt)
    }

    internal actual fun dismissPrompt(ownerKey: String) {
        if (promptOwner != ownerKey) return
        clearPrompt()
        completeActive(completed = false)
    }

    actual override fun openSettings(permission: Permission): Boolean =
        active?.ownerKey?.let { openSettings(it, permission) } ?: false

    internal actual fun openSettings(ownerKey: String, permission: Permission): Boolean {
        val current = active ?: return false
        if (current.ownerKey != ownerKey || current.remaining.none { it.id == permission.id }) {
            return false
        }
        clearPrompt()
        val opened = platform.openSettings(permission)
        if (opened) {
            awaitingSettings = permission
            persist()
        } else {
            statuses[permission.id] =
                PermissionStatus.Unavailable(UnavailableReason.NoResolvableSettingsActivity)
            current.remaining.removeAll { it.id == permission.id }
            persist()
            continueActive()
        }
        return opened
    }

    internal actual fun prompt(ownerKey: String): PermissionPrompt? =
        promptState.value.takeIf { promptOwner == ownerKey }

    internal actual fun result(ownerKey: String): PermissionsResult? = completedResults[ownerKey]

    internal fun updatePlatform(platform: PermissionPlatform) {
        this.platform = platform
    }

    internal fun attach(token: Any, newRegistry: ActivityResultRegistry) {
        attachments += token
        primaryAttachment = token
        if (registry !== newRegistry) {
            launcher?.unregister()
            registry = newRegistry
            launcher =
                newRegistry.register(
                    registryKey,
                    ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    onRuntimeResult()
                }
        }
        resumeQueueIfReady()
    }

    internal fun detach(token: Any, detachedRegistry: ActivityResultRegistry) {
        attachments -= token
        if (primaryAttachment == token) primaryAttachment = attachments.lastOrNull()
        if (attachments.isEmpty() && registry === detachedRegistry && active == null) {
            launcher?.unregister()
            launcher = null
            registry = null
        }
    }

    internal fun onResume(token: Any) {
        if (primaryAttachment == token) onResume()
    }

    internal fun onResume() {
        observed.values.toList().forEach(::refresh)
        val settingsPermission = awaitingSettings ?: return
        awaitingSettings = null
        active?.remaining?.removeAll { it.id == settingsPermission.id }
        refresh(settingsPermission)
        persist()
        continueActive()
    }

    internal fun bindRuntimeLauncher(testLauncher: (Array<String>) -> Unit) {
        this.testLauncher = testLauncher
        resumeQueueIfReady()
    }

    internal fun onRuntimeResult() {
        val current = active ?: return
        activeRuntimeBatch.forEach { permission ->
            refresh(permission)
            current.remaining.removeAll { it.id == permission.id }
        }
        activeRuntimeBatch = emptyList()
        persist()
        continueActive()
    }

    internal fun close() {
        launcher?.unregister()
        launcher = null
        registry = null
        attachments.clear()
    }

    private fun advanceQueue() {
        if (active != null) return
        active = pending.removeFirstOrNull() ?: return
        persist()
        continueActive()
    }

    private fun resumeQueueIfReady() {
        if (active == null) {
            advanceQueue()
            return
        }
        if (activeRuntimeBatch.isEmpty() && awaitingSettings == null && promptState.value == null) {
            continueActive()
        }
    }

    private fun continueActive() {
        val current = active ?: return
        if (
            awaitingSettings != null || activeRuntimeBatch.isNotEmpty() || promptState.value != null
        ) {
            return
        }

        current.remaining.toList().forEach { permission ->
            val status = refresh(permission)
            if (
                status.isSatisfied ||
                    status is PermissionStatus.Misconfigured ||
                    status is PermissionStatus.Unavailable
            ) {
                current.remaining.removeAll { it.id == permission.id }
            }
        }
        blockUnsatisfiedDependentPermissions(current)

        if (current.remaining.isEmpty()) {
            completeActive()
            return
        }

        val currentStage = current.remaining.minOf(::stage)
        val stagePermissions = current.remaining.filter { stage(it) == currentStage }
        val runtime = stagePermissions.filter {
            platform.resolution(it) is AndroidPermissionResolution.Runtime
        }
        val requestable = runtime.filter { permission ->
            when (val status = statuses[permission.id]) {
                is PermissionStatus.Denied -> status.nextAction == PermissionAction.Request
                is PermissionStatus.Limited -> status.nextAction == PermissionAction.Request
                else -> false
            }
        }
        val rationale = runtime.filter { permission ->
            when (val status = statuses[permission.id]) {
                is PermissionStatus.Denied -> status.nextAction == PermissionAction.ShowRationale
                is PermissionStatus.Limited -> status.nextAction == PermissionAction.ShowRationale
                else -> false
            }
        }
        if (current.showRationaleBeforeRequest && requestable.isNotEmpty()) {
            val explained = runtime.filter { it in requestable || it in rationale }
            showPrompt(current.ownerKey, PermissionPrompt.RationaleBeforeRequest(explained))
            return
        }
        if (requestable.isNotEmpty()) {
            launchRuntime(requestable)
            return
        }

        if (rationale.isNotEmpty()) {
            showPrompt(current.ownerKey, PermissionPrompt.Rationale(rationale))
            return
        }

        val settings = stagePermissions.filter { permission ->
            platform.resolution(permission) is AndroidPermissionResolution.Special ||
                when (val status = statuses[permission.id]) {
                    is PermissionStatus.Denied -> status.nextAction == PermissionAction.OpenSettings
                    is PermissionStatus.Limited ->
                        status.nextAction == PermissionAction.OpenSettings
                    else -> false
                }
        }
        if (settings.isNotEmpty()) {
            showPrompt(current.ownerKey, PermissionPrompt.SettingsRequired(settings))
            return
        }

        stagePermissions.forEach { permission ->
            current.remaining.removeAll { it.id == permission.id }
        }
        persist()
        continueActive()
    }

    private fun launchRuntime(permissions: List<Permission>) {
        val current = active ?: return
        val issues = permissions.associateWith(platform::manifestIssues)
        val valid = permissions.filter { issues.getValue(it).isEmpty() }
        permissions
            .filterNot { it in valid }
            .forEach { permission ->
                statuses[permission.id] =
                    PermissionStatus.Misconfigured(issues.getValue(permission).first())
                current.remaining.removeAll { it.id == permission.id }
            }
        if (valid.isEmpty()) {
            persist()
            continueActive()
            return
        }

        val rawPermissions = valid.flatMap(platform::runtimePermissions).distinct().toTypedArray()
        val launch =
            launcher?.let { activityLauncher ->
                { names: Array<String> -> activityLauncher.launch(names) }
            } ?: testLauncher
        if (launch == null || rawPermissions.isEmpty()) {
            valid.forEach { permission ->
                statuses[permission.id] =
                    PermissionStatus.Unavailable(UnavailableReason.MissingRequestHost)
                current.remaining.removeAll { it.id == permission.id }
            }
            persist()
            continueActive()
            return
        }
        valid.forEach(platform::markRequestStarted)
        activeRuntimeBatch = valid
        persist()
        launch(rawPermissions)
    }

    private fun blockUnsatisfiedDependentPermissions(request: PendingRequest) {
        request.remaining
            .filterIsInstance<Permission.Location>()
            .filter(Permission.Location::background)
            .toList()
            .forEach { background ->
                val foreground = background.copy(background = false)
                if (request.remaining.any { it.id == foreground.id }) return@forEach
                if (statuses[foreground.id]?.isSatisfied != true) {
                    request.blockedBy[background.id] = foreground
                    request.remaining.removeAll { it.id == background.id }
                }
            }
        persist()
    }

    private fun completeActive(completed: Boolean = true) {
        val finished = active ?: return
        active = null
        clearPrompt(persistAfter = false)
        activeRuntimeBatch = emptyList()
        awaitingSettings = null
        val requested = (finished.required + finished.optional).distinctBy(Permission::id)
        val result =
            PermissionsResult(
                items =
                    requested.map { permission ->
                        PermissionResult(
                            permission = permission,
                            status = refresh(permission),
                            blockedBy = finished.blockedBy[permission.id],
                        )
                    },
                required = finished.required.mapTo(mutableSetOf(), Permission::id),
                completed = completed,
            )
        completedResults[finished.ownerKey] = result
        persist()
        finished.callbacks.toList().forEach { it(result) }
        advanceQueue()
    }

    private fun showPrompt(ownerKey: String, prompt: PermissionPrompt) {
        promptOwner = ownerKey
        promptState.value = prompt
        persist()
    }

    private fun clearPrompt(persistAfter: Boolean = true) {
        promptOwner = null
        promptState.value = null
        if (persistAfter) persist()
    }

    private fun expandLocationPrerequisites(permissions: Set<Permission>): List<Permission> =
        buildList {
            permissions.forEach { permission ->
                if (permission is Permission.Location && permission.background) {
                    add(permission.copy(background = false))
                }
                add(permission)
            }
        }
        .distinctBy(Permission::id)

    private fun stage(permission: Permission): Int =
        if (permission is Permission.Location && permission.background) 1 else 0

    private fun persist() {
        val sink = saveState ?: return
        if (active == null && pending.isEmpty()) {
            sink(null)
            return
        }
        sink(snapshot())
    }

    private fun snapshot(): PermissionManagerSnapshot {
        val prompt = promptState.value
        return PermissionManagerSnapshot(
            active = active?.toSnapshot(),
            pending = pending.map { it.toSnapshot() },
            runtimeBatch = activeRuntimeBatch.map(::encodePermission),
            awaitingSettings = awaitingSettings?.let(::encodePermission),
            promptOwner = promptOwner,
            promptKind =
                when (prompt) {
                    is PermissionPrompt.RationaleBeforeRequest -> RATIONALE_BEFORE_REQUEST
                    is PermissionPrompt.Rationale -> RATIONALE
                    is PermissionPrompt.SettingsRequired -> SETTINGS
                    null -> null
                },
            promptPermissions = prompt?.permissions.orEmpty().map(::encodePermission),
        )
    }

    private fun restore(state: PermissionManagerSnapshot?) {
        state ?: return
        active = state.active?.toPendingRequest()
        state.pending.mapNotNull { it.toPendingRequest() }.forEach(pending::addLast)
        activeRuntimeBatch = state.runtimeBatch.mapNotNull(::decodePermission)
        awaitingSettings = state.awaitingSettings?.let(::decodePermission)
        promptOwner = state.promptOwner
        val promptPermissions = state.promptPermissions.mapNotNull(::decodePermission)
        promptState.value =
            when (state.promptKind) {
                RATIONALE_BEFORE_REQUEST ->
                    PermissionPrompt.RationaleBeforeRequest(promptPermissions)
                RATIONALE -> PermissionPrompt.Rationale(promptPermissions)
                SETTINGS -> PermissionPrompt.SettingsRequired(promptPermissions)
                else -> null
            }
    }

    private fun PendingRequest.toSnapshot(): PermissionRequestSnapshot =
        PermissionRequestSnapshot(
            ownerKey = ownerKey,
            required = required.map(::encodePermission),
            optional = optional.map(::encodePermission),
            showRationaleBeforeRequest = showRationaleBeforeRequest,
            remaining = remaining.map(::encodePermission),
            blockedIds = blockedBy.keys.map(PermissionId::value),
            blockedPermissions = blockedBy.values.map(::encodePermission),
        )

    private fun PermissionRequestSnapshot.toPendingRequest(): PendingRequest? {
        if (ownerKey.isBlank()) return null
        return PendingRequest(
            ownerKey = ownerKey,
            required = required.mapNotNull(::decodePermission).toSet(),
            optional = optional.mapNotNull(::decodePermission).toSet(),
            showRationaleBeforeRequest = showRationaleBeforeRequest,
            remaining = remaining.mapNotNull(::decodePermission).toMutableList(),
            callbacks = mutableListOf(),
            blockedBy =
                blockedIds
                    .zip(blockedPermissions)
                    .mapNotNull { (blockedId, encodedPermission) ->
                        decodePermission(encodedPermission)?.let {
                            PermissionId(blockedId) to it
                        }
                    }
                    .toMap()
                    .toMutableMap(),
        )
    }

    private class PendingRequest(
        val ownerKey: String,
        val required: Set<Permission>,
        val optional: Set<Permission>,
        val showRationaleBeforeRequest: Boolean,
        val remaining: MutableList<Permission>,
        val callbacks: MutableList<(PermissionsResult) -> Unit>,
        val blockedBy: MutableMap<PermissionId, Permission> = mutableMapOf(),
    ) {
        fun sameRequest(
            ownerKey: String,
            required: Set<Permission>,
            optional: Set<Permission>,
            showRationaleBeforeRequest: Boolean,
        ): Boolean =
            this.ownerKey == ownerKey &&
                this.showRationaleBeforeRequest == showRationaleBeforeRequest &&
                this.required.map(Permission::id).toSet() == required.map(Permission::id).toSet() &&
                this.optional.map(Permission::id).toSet() == optional.map(Permission::id).toSet()
    }

    public actual companion object {
        public actual fun preview(
            statuses: Map<PermissionId, PermissionStatus>,
            rationalePermissions: Set<PermissionId>,
        ): PermissionManager =
            PermissionManager(PreviewPermissionPlatform(statuses, rationalePermissions))

        private const val DIRECT_OWNER: String = "permission-manager"
        private const val RATIONALE_BEFORE_REQUEST: String = "rationale-before-request"
        private const val RATIONALE: String = "rationale"
        private const val SETTINGS: String = "settings"
    }
}
