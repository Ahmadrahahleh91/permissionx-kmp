# Nearby devices

Bluetooth scan, connect, and advertise use their dedicated runtime names from API 31. Scan falls
back to fine location on older releases; connect and advertise are not runtime requirements there.
Nearby Wi-Fi resolves from API 33. Permission grants do not claim Bluetooth, Wi-Fi, or a device
service is enabled.

Companion Device Manager and Android 17 device pickers may reduce the need for broad discovery.
They are documented choices and are not represented as permission-state values.
