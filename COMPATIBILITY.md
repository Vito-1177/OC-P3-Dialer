# Compatibility and limitations

The tested development environment is an Ottocast P3 / PCS46 with Android 12, its original `com.ly.bt` phone app and `com.goodocom.bttek` Bluetooth service. The vehicle test was performed by the owner on a Peugeot 5008, model year 2022, with the larger display.

The public app declares API 29 minimum and target API 32. It requires manufacturer interfaces that ordinary Android phones do not provide. Other firmware, P3 variants and displays may behave differently.

## Manufacturer phone service

OC-P3 Dialer reads cached contacts/call history through the P3 content provider and uses the observed Goodocom binder protocol for phone state and explicit phone commands. It includes its own strict parcel reader and validates selected phone/call identity before actions. No manufacturer library or APK is bundled.

The original manufacturer phone app remains enabled. It participates in Bluetooth and vehicle integration. Removing or disabling it is not part of installation.

## Call screen and phone key

The call screen uses a user-enabled accessibility overlay. Its window remains attached across call-state updates; after a detected call end it waits briefly before closing. Multiple simultaneous manufacturer calls are shown with restricted controls and should be handled on the phone.

The observed P3 menu event uses `keycode=59`. A redirected launch returns to P3 Home on Back. The manufacturer's original activity can still be started underneath; OC-P3 Dialer does not modify or forcibly close it. Different vehicle/firmware input paths may not emit the same event.


## Automatic answering

The observed manufacturer setter accepts a boolean plus milliseconds and the service passes seconds to its underlying phone module. OC-P3 Dialer allows 3000 or 5000 ms, checks the enabled state afterwards and remembers its selected delay. The examined interface exposes an enabled-state getter, not a delay getter. Outside changes to the delay cannot be detected reliably. Automatic answering is global to the manufacturer phone service.

