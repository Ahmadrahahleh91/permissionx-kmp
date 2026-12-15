package io.github.ahmadrahahleh91.permissionx

/**
 * Minimal, application-owned request-attempt storage.
 *
 * A history entry records only that the library started a system request. It does not infer a
 * permanent Android denial, store grant state, or contain presentation/UI data.
 */
public interface PermissionRequestHistory {
    /** Whether a request attempt was previously recorded for [permission]. */
    public fun hasRequested(permission: Permission): Boolean

    /** Records that a system permission request was started for [permission]. */
    public fun markRequested(permission: Permission)
}

/** In-memory request history useful for tests and non-persistent hosts. */
public class InMemoryPermissionRequestHistory : PermissionRequestHistory {
    private val requestedIds: MutableSet<PermissionId> = mutableSetOf()

    override fun hasRequested(permission: Permission): Boolean = permission.id in requestedIds

    override fun markRequested(permission: Permission) {
        requestedIds += permission.id
    }
}
