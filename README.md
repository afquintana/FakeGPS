# FakeGPS

FakeGPS is an Android app for choosing a mock device location from a map or by entering coordinates manually.

## Stack

- Kotlin
- Jetpack Compose
- Clean Architecture + MVVM
- StateFlow and coroutines
- Hilt
- Firebase Analytics and Crashlytics dependencies

Firebase is activated by adding a real `app/google-services.json`. The Gradle plugins for Google Services and Crashlytics are applied only when that file exists, so local debug builds stay buildable without private Firebase credentials.

## Privacy and Play Store notes

- The app does not request or declare the Advertising ID permission.
- The manifest explicitly removes `com.google.android.gms.permission.AD_ID` from merged dependencies.
- The manifest also removes Android AdServices ad ID and attribution permissions from merged dependencies.
- Gradle excludes `play-services-ads-identifier`.
- No ad SDK is included yet.
- Mock location requires selecting FakeGPS as the mock location app in Android Developer options.

## Supported screens

The manifest avoids required GPS, network-location, and touchscreen hardware so Google Play can offer the app on phones, 7-inch and 10-inch tablets, Chromebooks, and compatible Android XR devices.
