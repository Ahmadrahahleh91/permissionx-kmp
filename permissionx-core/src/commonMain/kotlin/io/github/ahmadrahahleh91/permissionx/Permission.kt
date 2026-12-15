package io.github.ahmadrahahleh91.permissionx

import kotlin.jvm.JvmInline

/** Stable identity used for request history, results, and test fakes. */
@JvmInline public value class PermissionId(public val value: String)

/**
 * A semantic permission requested by an application feature.
 *
 * Callers name the capability they need. Android-version and target-SDK mapping remains inside the
 * Android implementation.
 */
public sealed interface Permission {
    public val id: PermissionId

    public data object Camera : Permission {
        override val id: PermissionId = PermissionId("camera")
    }

    public data object Microphone : Permission {
        override val id: PermissionId = PermissionId("microphone")
    }

    public data object Notifications : Permission {
        override val id: PermissionId = PermissionId("notifications")
    }

    /** Foreground or background location at the precision required by the feature. */
    public data class Location(
        public val precision: LocationPrecision,
        public val background: Boolean = false,
    ) : Permission {
        override val id: PermissionId =
            PermissionId(
                "location:${precision.name.lowercase()}:${if (background) "background" else "foreground"}"
            )
    }

    public data class VisualMedia(
        public val images: Boolean = true,
        public val videos: Boolean = false,
    ) : Permission {
        init {
            require(images || videos) { "VisualMedia must request images, videos, or both." }
        }

        override val id: PermissionId = PermissionId("visual-media:$images:$videos")
    }

    public data object AudioMedia : Permission {
        override val id: PermissionId = PermissionId("audio-media")
    }

    public data object Contacts : Permission {
        override val id: PermissionId = PermissionId("contacts:read")
    }

    public data object WriteContacts : Permission {
        override val id: PermissionId = PermissionId("contacts:write")
    }

    public data object Calendar : Permission {
        override val id: PermissionId = PermissionId("calendar")
    }

    public data object ActivityRecognition : Permission {
        override val id: PermissionId = PermissionId("activity-recognition")
    }

    /** Bluetooth permissions are named by the operation the feature performs. */
    public sealed interface Bluetooth : Permission {
        public data object Scan : Bluetooth {
            override val id: PermissionId = PermissionId("bluetooth:scan")
        }

        public data object Connect : Bluetooth {
            override val id: PermissionId = PermissionId("bluetooth:connect")
        }

        public data object Advertise : Bluetooth {
            override val id: PermissionId = PermissionId("bluetooth:advertise")
        }
    }

    public data object NearbyWifi : Permission {
        override val id: PermissionId = PermissionId("nearby-wifi")
    }

    public data object LocalNetwork : Permission {
        override val id: PermissionId = PermissionId("local-network")
    }

    public data object ReadPhoneState : Permission {
        override val id: PermissionId = PermissionId("phone:read-state")
    }

    public data object ReadPhoneNumbers : Permission {
        override val id: PermissionId = PermissionId("phone:read-numbers")
    }

    public data object CallPhone : Permission {
        override val id: PermissionId = PermissionId("phone:call")
    }

    public data object AnswerPhoneCalls : Permission {
        override val id: PermissionId = PermissionId("phone:answer")
    }

    public data object ReadCallLog : Permission {
        override val id: PermissionId = PermissionId("call-log:read")
    }

    public data object WriteCallLog : Permission {
        override val id: PermissionId = PermissionId("call-log:write")
    }

    public data object ReadSms : Permission {
        override val id: PermissionId = PermissionId("sms:read")
    }

    public data object ReceiveSms : Permission {
        override val id: PermissionId = PermissionId("sms:receive")
    }

    public data object SendSms : Permission {
        override val id: PermissionId = PermissionId("sms:send")
    }

    public data object BodySensors : Permission {
        override val id: PermissionId = PermissionId("body-sensors")
    }

    /** Settings-gated permissions. They are never presented as runtime-dialog permissions. */
    public sealed interface Special : Permission {
        public data object DrawOverOtherApps : Special {
            override val id: PermissionId = PermissionId("special:overlay")
        }

        public data object ModifySystemSettings : Special {
            override val id: PermissionId = PermissionId("special:write-settings")
        }

        public data object ExactAlarms : Special {
            override val id: PermissionId = PermissionId("special:exact-alarm")
        }

        public data object ManageAllFiles : Special {
            override val id: PermissionId = PermissionId("special:manage-all-files")
        }

        public data object InstallUnknownApps : Special {
            override val id: PermissionId = PermissionId("special:install-unknown-apps")
        }

        public data object NotificationPolicy : Special {
            override val id: PermissionId = PermissionId("special:notification-policy")
        }

        public data object UsageAccess : Special {
            override val id: PermissionId = PermissionId("special:usage-access")
        }

        public data object NotificationListener : Special {
            override val id: PermissionId = PermissionId("special:notification-listener")
        }

        public data object FullScreenIntent : Special {
            override val id: PermissionId = PermissionId("special:full-screen-intent")
        }

        public data object IgnoreBatteryOptimizations : Special {
            override val id: PermissionId = PermissionId("special:ignore-battery-optimizations")
        }
    }

    /** Forward-compatible dangerous runtime permission. */
    public data class Runtime(
        override val id: PermissionId,
        public val manifestPermission: String = id.value,
    ) : Permission

    /** Normal/install-time manifest declaration that has no runtime dialog. */
    public data class ManifestOnly(
        override val id: PermissionId,
        public val manifestPermission: String = id.value,
    ) : Permission

    /** Signature, privileged, OEM, or installer-only permission. */
    public data class Privileged(override val id: PermissionId) : Permission
}

public enum class LocationPrecision {
    Approximate,
    Precise,
}
