# Google Play Store listing - All DevTool 6.12.01

Assets and answers for the Play Console, package `com.landenlabs.all_devtool`.

## Files

| Play Console field | File | Spec |
|---|---|---|
| App icon | `graphics/icon-512.png` | 512 x 512 PNG, 32-bit |
| Feature graphic | `graphics/feature-graphic-1024x500.png` | 1024 x 500, no alpha |
| Phone screenshots | `screenshots/phone/*.png` | 1080 x 2160 (2:1), Pixel 11, Android 17 |
| 7" and 10" tablet screenshots | `screenshots/tablet/*.png` | 2560 x 1600, Pixel Tablet emulator, Android 15 |
| App name (30 max) | `listing/en-US/title.txt` | |
| Short description (80 max) | `listing/en-US/short_description.txt` | |
| Full description (4000 max) | `listing/en-US/full_description.txt` | |
| Release notes (500 max) | `listing/en-US/release_notes.txt` | |
| Privacy policy URL | https://landenlabs.github.io/all_DevTool/privacy_policy.html | `docs/privacy_policy.html` |

Phone screenshots were taken with the status bar in SystemUI demo mode (fixed 10:00 clock, full battery)
and cropped to 2:1 (Play rejects screenshots where the long side is more than twice the short side).
The IP address (Console) and Android ID (System) are blurred.

Screenshots are taken from a debug build with the adb test harness (`TestHarness.java`), for example:

```
adb shell am start -n com.landenlabs.all_devtool/.DevToolActivity --es StartupFrag Screen
adb shell am broadcast -a com.landenlabs.all_devtool.TEST -p com.landenlabs.all_devtool --es page Packages --es click pkgLoadBtn
adb shell am broadcast -a com.landenlabs.all_devtool.TEST -p com.landenlabs.all_devtool --ez dismiss true
adb exec-out screencap -p > shot.png
```

## Before publishing

1. Enable GitHub Pages: repo Settings > Pages > Deploy from branch `main`, folder `/docs`.
   Check that the privacy policy URL loads.
2. Category: Tools. Contact email: landenlabs@gmail.com. Website: https://landenlabs.com/

## App content declarations

### Sensitive permissions

**QUERY_ALL_PACKAGES** - needs the *Permissions declaration form*.
Core purpose: "Device and app inventory / developer tool". Text:

> All DevTool is a developer utility. Its Packages page lists every installed app with its version, target SDK,
> size, requested permissions, activities, services and providers, so developers can inspect their device and
> apps. The list is shown only on the device and is not collected or transmitted.

**REQUEST_DELETE_PACKAGES** - opens the system uninstall screen for apps the user picks. No declaration form.

No declaration form needed (normal runtime permissions, data shown on device only):
`BLUETOOTH_CONNECT` (Android 12+, Network page Bluetooth section),
`READ/WRITE_EXTERNAL_STORAGE` limited by `maxSdkVersion="29"` (Disk page, Android 10 and older),
location, phone state, accounts, microphone, camera.

Not declared (removed or commented out): `ACCESS_BACKGROUND_LOCATION`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`,
`MANAGE_EXTERNAL_STORAGE`, `INSTALL_PACKAGES`, `AD_ID`. Check the release APK with
`aapt2 dump permissions <apk>` before uploading.

### Advertising ID

Does the app use an advertising ID? **No.** (`AD_ID` and the ad services permissions are removed in the manifest,
and Firebase Analytics ad ID collection is disabled.)

### Ads

Contains ads: **No.**

### Data safety

Data is encrypted in transit: **Yes**. Users can request deletion: **Yes** (by email, see privacy policy).

| Data type | Collected | Shared | Purpose | Optional |
|---|---|---|---|---|
| App activity - App interactions (pages viewed) | Yes | No | Analytics | No |
| App info and performance - Crash logs | Yes | No | App functionality (crash reporting) | No |
| App info and performance - Diagnostics | Yes | No | Analytics, App functionality | No |
| Device or other IDs (Firebase installation ID) | Yes | No | Analytics | No |

Not collected: location, personal info, financial info, messages, photos and videos, audio, files, contacts,
calendar, web browsing. Location, phone state, accounts, microphone and camera are used **only on the device** to
display information. Data that is processed only on the device is not "collected" in Play's definition.

Note: the GPS page sends coordinates to the Android Geocoder (Google) to show a street address, and on Android 9 and
older the Netstat page sends remote IP addresses to ipapi.co. Both are user-initiated displays and are described in the
privacy policy. If Play review asks, declare *Approximate location* as "Shared - App functionality, processed
ephemerally".

### Target audience and content

- Target age: 18 and over (developer tool, not designed for children).
- Content rating questionnaire: Utility / Tools, no violence, no user-generated content, no user interaction.
- News app: No. Government app: No. Financial features: None. Health: None.
