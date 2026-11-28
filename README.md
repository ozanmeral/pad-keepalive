# Pad Keep-Alive

A small Android / Android TV app that stops cheap Bluetooth game controllers from **disconnecting after a minute or two of inactivity**.

It was made for a Linyuvo KS54 on a Xiaomi Mi Box (Android 14), but it should help any controller with the same problem. A typical symptom is a controller that stays connected fine on an iPhone or PC and keeps dropping on an Android TV box.

## The problem

When a Bluetooth controller has sent nothing for a while (about 40 s on the Mi Box), Android switches the connection to **sniff mode**, a Bluetooth low-power state. Many cheap controller chips can't stay connected in sniff mode. They stop responding, and the box ends the connection with a supervision timeout.

It looks like this in `adb shell dumpsys bluetooth_manager`:

```
ACL  Power mode change : xx:xx:xx:xx:xx:xx immediate:active[0x00] ==> immediate:sniff[0x02]
ACL  Disconnected      : xx:xx:xx:xx:xx:xx classic reason:CONNECTION_TIMEOUT
```

Turning sniff mode off requires root, so on a locked TV box you normally can't fix it.

## How the app fixes it

Android only switches a connection to sniff mode when it has been idle. Pad Keep-Alive sends each connected gamepad a **20 ms rumble at the lowest strength Android allows** every 10 seconds. That traffic keeps the connection out of sniff mode. On most controllers you can't feel the pulse.

- Runs as a background (foreground) service and starts automatically when the device boots.
- Only affects devices Android reports as a gamepad or joystick that supports rumble.
- Uses no network access and no special permissions beyond vibration.

## Requirements

- Android 12 (API 31) or newer. Tested on Android 14 (Xiaomi Mi Box, model MiTV-AFMU0).
- **The controller must support rumble on Android, in the mode you pair it in.** This matters most:
  - Many multi-mode controllers expose rumble in one mode only. On the KS54, **Xbox mode** works and Switch Pro mode doesn't.
  - Open the app with the controller connected. It lists each gamepad as `[rumble OK]` or `[NO rumble]`. If you see `[NO rumble]`, re-pair the controller in another mode.

## Install

No prebuilt APK is published. You build it yourself, which takes about a minute (see [Building from source](#building-from-source)).

1. Clone this repo and run `./build.sh`. This produces `PadKeepAlive.apk`.
2. Install it on the TV box using one of these:
   - **Using ADB.** Turn on developer options and wireless or USB debugging on the box, then run:
     ```bash
     adb connect <box-ip>:<port>
     adb install PadKeepAlive.apk
     ```
   - **Without ADB.** Copy the APK to a USB stick or use an app like "Send Files to TV", then open it with a file manager on the box. You will need to allow installing from unknown sources.
3. Pair your controller (in a mode that supports rumble), then open **Pad Keep-Alive** from the app list.
4. Check that your controller shows `[rumble OK]`, and press **Test rumble**. The controller should vibrate.

That's it. You can leave the app; it keeps running in the background.

## Verifying it works

Leave the controller untouched for 5 minutes or more. It should stay connected. With ADB:

```bash
adb logcat -s PadKeepAlive          # one line every 10 s, with "pulsed=1"
adb shell dumpsys bluetooth_manager | grep -iE "Power mode|Disconnected"
```

If the fix is working, the controller's link does not switch to `sniff` and there are no new `CONNECTION_TIMEOUT` entries.

## Troubleshooting

| Symptom | What to try |
|---|---|
| Controller shows `[NO rumble]` | Re-pair it in another mode (Xbox / Android / D-input). Without rumble the app can't help. |
| It still disconnects within seconds, before any idle time | That's a different problem. In some modes the box doesn't fully set up the controller; try another mode. |
| The app stops after a while | Some vendor builds kill background apps aggressively. Exclude Pad Keep-Alive from any "cleaner" or battery-optimisation app. |
| The rumble is noticeable | Edit `PULSE_MS` / `INTERVAL_MS` in `KeepAliveService.java` and rebuild. |
| `adb connect` says "No route to host", but ping works | Restart the ADB server with `adb kill-server`, then connect again. |

If none of this helps, a USB Bluetooth controller adapter (such as an 8BitDo or Mayflash) or a USB cable avoids the box's Bluetooth stack entirely.

## Building from source

You need a JDK and the Android SDK (build-tools 36.1.0 and platform android-34). Gradle is not needed.

```bash
./build.sh            # outputs PadKeepAlive.apk, signed with your local debug key
```

`build.sh` runs `aapt2`, `javac`, `d8`, `zipalign` and `apksigner` directly. Set `ANDROID_HOME` if your SDK is not at `~/Library/Android/sdk`.

## Reporting results

If it works (or doesn't) with your controller and box, please open an issue with the controller model, the mode it was paired in, and the device and Android version. That helps others with the same hardware.

## License

[MIT](LICENSE)
