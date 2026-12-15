@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package io.github.ahmadrahahleh91.permissionx.ios

import io.github.ahmadrahahleh91.permissionx.*
import platform.AVFoundation.*
import platform.Contacts.*
import platform.CoreLocation.*
import platform.Foundation.*
import platform.Photos.*
import platform.UIKit.*
import platform.UserNotifications.*
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** Native iOS adapter. All entry points and callbacks execute on the main thread. */
public class IosPermissionPlatform {
    private var notificationStatus: PermissionStatus =
        PermissionStatus.Unavailable(UnavailableReason.MissingSystemService)
    private val location = CLLocationManager()
    private val contacts = CNContactStore()
    private var locationCompletion: ((PermissionStatus) -> Unit)? = null
    private var requestedLocation: Permission.Location? = null
    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            val permission = requestedLocation ?: return
            val status = locationStatus(permission)
            if (status != PermissionStatus.Denied(PermissionAction.Request)) finishLocation(status)
        }
    }

    init {
        location.delegate = delegate
    }

    private fun main(block: () -> Unit) {
        dispatch_async(dispatch_get_main_queue()) { block() }
    }

    private fun configuration(permission: Permission): PermissionStatus? {
        val key = when (permission) {
            Permission.Camera -> "NSCameraUsageDescription"
            Permission.Microphone -> "NSMicrophoneUsageDescription"
            is Permission.VisualMedia -> "NSPhotoLibraryUsageDescription"
            Permission.Contacts, Permission.WriteContacts -> "NSContactsUsageDescription"
            is Permission.Location -> if (!permission.background) "NSLocationWhenInUseUsageDescription" else return null
            else -> return null
        }
        val description = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String
        return if (description.isNullOrBlank()) PermissionStatus.Misconfigured(
            ConfigurationIssue.MissingPrerequisite(
                "Missing Info.plist usage description: $key"
            )
        ) else null
    }

    private fun denied() = PermissionStatus.Denied(PermissionAction.OpenSettings)
    private fun restricted() = PermissionStatus.Unavailable(UnavailableReason.PolicyRestricted)
    private fun unsupported() =
        PermissionStatus.Unavailable(UnavailableReason.UnsupportedPermission)

    private fun avStatus(media: String?): PermissionStatus =
        when (AVCaptureDevice.authorizationStatusForMediaType(requireNotNull(media))) {
            AVAuthorizationStatusAuthorized -> PermissionStatus.Granted
            AVAuthorizationStatusNotDetermined -> PermissionStatus.Denied()
            AVAuthorizationStatusDenied -> denied()
            AVAuthorizationStatusRestricted -> restricted()
            else -> unsupported()
        }

    private fun photosStatus(status: PHAuthorizationStatus): PermissionStatus = when (status) {
        PHAuthorizationStatusAuthorized -> PermissionStatus.Granted
        PHAuthorizationStatusLimited -> PermissionStatus.Limited(
            LimitedPermission.SelectedVisualMedia, PermissionAction.OpenSettings
        )

        PHAuthorizationStatusNotDetermined -> PermissionStatus.Denied()
        PHAuthorizationStatusDenied -> denied()
        PHAuthorizationStatusRestricted -> restricted()
        else -> unsupported()
    }

    private fun contactsStatus(): PermissionStatus =
        when (CNContactStore.authorizationStatusForEntityType(CNEntityType.CNEntityTypeContacts)
            .toLong()) {
            0L -> PermissionStatus.Denied()
            1L -> restricted()
            2L -> denied()
            3L -> PermissionStatus.Granted
            4L -> PermissionStatus.Limited(
                LimitedPermission.PlatformDefined("selected contacts"),
                PermissionAction.OpenSettings
            )

            else -> unsupported()
        }

    private fun locationStatus(permission: Permission.Location): PermissionStatus {
        if (permission.background) return unsupported()
        if (!CLLocationManager.locationServicesEnabled()) return PermissionStatus.Unavailable(
            UnavailableReason.UserDisabled
        )
        return when (location.authorizationStatus) {
            kCLAuthorizationStatusNotDetermined -> PermissionStatus.Denied()
            kCLAuthorizationStatusRestricted -> restricted()
            kCLAuthorizationStatusDenied -> denied()
            kCLAuthorizationStatusAuthorizedAlways, kCLAuthorizationStatusAuthorizedWhenInUse -> if (permission.precision == LocationPrecision.Precise && location.accuracyAuthorization ==
                CLAccuracyAuthorization.CLAccuracyAuthorizationReducedAccuracy) PermissionStatus.Limited(
                LimitedPermission.ApproximateLocation, PermissionAction.OpenSettings
            )
            else PermissionStatus.Granted

            else -> unsupported()
        }
    }

    public fun check(permission: Permission): PermissionStatus {
        configuration(permission)?.let { return it }
        return when (permission) {
            Permission.Camera -> avStatus(AVMediaTypeVideo)
            Permission.Microphone -> avStatus(AVMediaTypeAudio)
            Permission.Notifications -> notificationStatus
            is Permission.VisualMedia -> photosStatus(
                PHPhotoLibrary.authorizationStatusForAccessLevel(
                    PHAccessLevelReadWrite
                )
            )

            Permission.Contacts, Permission.WriteContacts -> contactsStatus()
            is Permission.Location -> locationStatus(permission)
            else -> unsupported()
        }
    }

    /** Notifications have an asynchronous status API. Refresh never requests access. */
    public fun refresh(permission: Permission, callback: (PermissionStatus) -> Unit) {
        if (permission != Permission.Notifications) {
            callback(check(permission)); return
        }
        UNUserNotificationCenter.currentNotificationCenter()
            .getNotificationSettingsWithCompletionHandler { settings ->
                main {
                    notificationStatus = when (settings?.authorizationStatus) {
                        UNAuthorizationStatusNotDetermined -> PermissionStatus.Denied()
                        UNAuthorizationStatusDenied -> denied()
                        UNAuthorizationStatusAuthorized -> PermissionStatus.Granted
                        UNAuthorizationStatusProvisional, UNAuthorizationStatusEphemeral -> PermissionStatus.Limited(
                            LimitedPermission.PlatformDefined("quiet notification delivery"),
                            PermissionAction.OpenSettings
                        )

                        else -> PermissionStatus.Unavailable(UnavailableReason.MissingSystemService)
                    }
                    callback(notificationStatus)
                }
            }
    }

    public fun request(permission: Permission, callback: (PermissionStatus) -> Unit) {
        refresh(permission) { current ->
            if (current != PermissionStatus.Denied(PermissionAction.Request)) {
                callback(current); return@refresh
            }
            when (permission) {
                Permission.Camera, Permission.Microphone -> {
                    val media =
                        if (permission == Permission.Camera) AVMediaTypeVideo else AVMediaTypeAudio
                    AVCaptureDevice.requestAccessForMediaType(media!!) { _ ->
                        main {
                            callback(
                                check(
                                    permission
                                )
                            )
                        }
                    }
                }

                is Permission.VisualMedia -> PHPhotoLibrary.requestAuthorizationForAccessLevel(
                    PHAccessLevelReadWrite
                ) { status -> main { callback(photosStatus(status)) } }

                Permission.Contacts, Permission.WriteContacts -> contacts.requestAccessForEntityType(
                    CNEntityType.CNEntityTypeContacts
                ) { _, _ -> main { callback(check(permission)) } }

                Permission.Notifications -> UNUserNotificationCenter.currentNotificationCenter()
                    .requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge) { _, _ ->
                        main {
                            refresh(
                                permission, callback
                            )
                        }
                    }

                is Permission.Location -> {
                    if (locationCompletion != null) {
                        callback(current); return@refresh
                    }
                    requestedLocation = permission
                    locationCompletion = callback
                    location.requestWhenInUseAuthorization()
                }

                else -> callback(current)
            }
        }
    }

    private fun finishLocation(status: PermissionStatus) {
        val completion = locationCompletion
        locationCompletion = null
        requestedLocation = null
        completion?.invoke(status)
    }

    public fun openSettings(onFailure: () -> Unit = {}): Boolean {
        val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return false
        val app = UIApplication.sharedApplication
        if (!app.canOpenURL(url)) return false
        app.openURL(
            url,
            options = emptyMap<Any?, Any>(),
            completionHandler = { success -> if (!success) main(onFailure) })
        return true
    }
}
