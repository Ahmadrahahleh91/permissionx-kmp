package io.github.ahmadrahahleh91.permissionx

/** The next truthful user action available for a denied permission. */
public enum class PermissionAction {
    Request,
    ShowRationale,
    OpenSettings,
    None,
}

/** A fresh observation of a permission's current platform state. */
public sealed interface PermissionStatus {
    public data object Granted : PermissionStatus

    public data object NotRequired : PermissionStatus

    public data class Denied(public val nextAction: PermissionAction = PermissionAction.Request) :
        PermissionStatus

    public data class Limited(
        public val detail: LimitedPermission,
        public val nextAction: PermissionAction = PermissionAction.Request,
    ) : PermissionStatus

    public data class Unavailable(public val reason: UnavailableReason) : PermissionStatus

    public data class Misconfigured(public val issue: ConfigurationIssue) : PermissionStatus
}

/** True when no further permission action is needed for the requested feature. */
public val PermissionStatus.isSatisfied: Boolean
    get() = this === PermissionStatus.Granted || this === PermissionStatus.NotRequired

public sealed interface LimitedPermission {
    public data object SelectedVisualMedia : LimitedPermission

    public data object ApproximateLocation : LimitedPermission

    public data class PlatformDefined(public val detail: String) : LimitedPermission
}

public enum class UnavailableReason {
    UnsupportedSdk,
    UnsupportedTargetSdk,
    MissingSystemService,
    UserDisabled,
    PolicyRestricted,
    NoResolvableSettingsActivity,
    MissingRequestHost,
    UnsupportedPermission,
}

public sealed interface ConfigurationIssue {
    public data class MissingManifestPermission(public val permission: String) : ConfigurationIssue

    public data class MissingAnyManifestPermission(public val permissions: List<String>) :
        ConfigurationIssue

    public data class IncompatibleManifestDeclaration(public val permission: String) :
        ConfigurationIssue

    public data class MissingPrerequisite(public val detail: String) : ConfigurationIssue
}
