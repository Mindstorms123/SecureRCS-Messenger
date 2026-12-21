# SecureRCS Messenger

An Android messenger I'm building in Kotlin with Jetpack Compose.
Today it works as an **SMS client**. The long-term goal is a privacy-first messenger with end-to-end encryption and RCS support.

> **Status: work in progress.** I use it on my own phone for SMS. Everything beyond SMS is experimental or still planned.

## What works today

- **Receive SMS** – incoming messages appear in the app and trigger a notification.
- **Send SMS** – long messages are split automatically.
- **Send MMS** – attach a photo from the camera or the gallery.
- **Conversations** – chat list, chat view, mark all as read, delete a chat.
- **Contacts** – contacts from the phone with search; call a contact from the app.

## Experimental

- **Matrix, Discord and Slack** – settings screens and API clients exist, but they are not tested end to end yet.
- **Credentials** – access tokens for these services are stored encrypted on the device (`EncryptedSharedPreferences`, AES-256).

## Not there yet

- End-to-end encryption for messages
- RCS
- Working as the phone's default SMS app – the app runs alongside the system SMS app and keeps its own copy of the messages
- Encrypted storage for the SMS themselves (they are kept in the app's private storage)

## Build and run

Requirements: Android Studio, a phone with Android 7.0 (API 24) or newer and a SIM card.

1. Open the project in Android Studio.
2. Run the `app` configuration on your phone.
3. Allow the SMS, contacts and notification permissions when the app asks.

## About `messenger.py`

The repository started as a small Python demo of the idea: warn the user about the privacy risks of each network before sending, and keep everything local. The Android app grew out of it; the demo is kept for reference.
