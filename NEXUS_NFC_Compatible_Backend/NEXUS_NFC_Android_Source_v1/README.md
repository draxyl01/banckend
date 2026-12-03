# NEXUS NFC Android source project

This is an Android Studio project, not an already-built APK.

## Build an APK
1. Install Android Studio on a computer.
2. Extract this ZIP.
3. In Android Studio choose **Open** and select the extracted `NEXUS_NFC_Android_Source_v1` folder.
4. Wait for Gradle sync. If prompted, install Android SDK Platform 35.
5. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
6. Install the generated debug APK on your Android phone.

## Configure
1. In Render, open the `banckend` service's Environment page.
2. Copy the value of `PHONE_TOKEN` privately. Do not post it, screenshot it, or add it to GitHub.
3. Open NEXUS NFC on the phone. Backend URL is prefilled as `https://banckend-bs7t.onrender.com`.
4. Paste the token in the app, turn NFC on, and press START NFC TEST.
5. Test with a blank/test NFC tag only. The dashboard should show `CARD_DETECTED`.

The backend must have the same `PHONE_TOKEN` value. The app sends only an allow-listed event label. It deliberately does not inspect the NFC Tag object or send tag IDs, NDEF records, bank-card contents, account data, PINs or CVVs.

A detected NFC tag is not bank-card validation or payment approval. Reader mode works while the app is in the foreground; if you leave and return, press START NFC TEST again.
