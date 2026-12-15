import io.github.ahmadrahahleh91.permissionx.*
import io.github.ahmadrahahleh91.permissionx.testing.*
fun main() {
    val fake = FakePermissionState()
    fake.set(Permission.Camera, PermissionStatus.Granted)
    fake.set(Permission.Notifications, PermissionStatus.Denied(PermissionAction.OpenSettings))
    check(fake.result(setOf(Permission.Camera), setOf(Permission.Notifications)).canContinue)
    check(!fake.result(setOf(Permission.Notifications)).canContinue)
    fake.set(Permission.VisualMedia(), PermissionStatus.Limited(LimitedPermission.SelectedVisualMedia))
    check(!fake.result(setOf(Permission.VisualMedia())).canContinue)
    check(PermissionStatus.NotRequired.isSatisfied)
    check(!PermissionStatus.Unavailable(UnavailableReason.UnsupportedPermission).isSatisfied)
    val history = InMemoryPermissionRequestHistory()
    history.markRequested(Permission.Camera)
    check(history.hasRequested(Permission.Camera) && !history.hasRequested(Permission.Microphone))
    check(Permission.Location(LocationPrecision.Precise).id != Permission.Location(LocationPrecision.Approximate).id)
    println("PASS: 7 independent core assertions")
}
