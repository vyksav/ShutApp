# ShutApp release APK

This project is prepared to be shared as a signed APK outside the Play Store.

## 1. Create a release keystore

Use Android Studio:

1. Open `Build > Generate Signed Bundle / APK`
2. Choose `APK`
3. Create a new keystore
4. Save the `.jks` file in a safe place outside the repo if possible

Or use `keytool` if you prefer.

## 2. Configure local signing

Copy `keystore.properties.example` to `keystore.properties` in the project root and replace the values:

```properties
storeFile=C:\\path\\to\\your\\release-keystore.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

`keystore.properties` is ignored by git.

## 3. Build the release APK

From Android Studio:

1. Sync Gradle
2. Run `Build > Generate Signed Bundle / APK`
3. Choose the same keystore
4. Build the release APK

Or from terminal after `keystore.properties` is configured:

```powershell
.\gradlew.bat :app:assembleRelease
```

The APK will be generated in:

```text
app\build\outputs\apk\release\
```

## 4. Before sharing a new version

Update these values in `app/build.gradle.kts`:

- `versionCode`
- `versionName`

Keep the same:

- `applicationId = "app.shutapp"`
- release keystore

If you change either of those by mistake, users may not be able to install updates over the previous APK.

## 5. What users need on their device

Because this app uses a local VPN and app usage detection, Android will ask for:

- notification permission
- VPN permission
- usage access for partial disconnection

Users also need to allow installing apps from unknown sources in the browser or file manager they use to open the APK.

## 6. Distribution note

This setup is intended for direct APK distribution, not Play Store publication.
