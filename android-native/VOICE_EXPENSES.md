# EONIS voice expense entry

EONIS supports voice expense entry in the native Android app using the device's installed speech-recognition activity.

## Using voice entry

- Open EONIS and choose **Expenses**, then tap **Speak an expense**.
- Example phrases: "500 rupees for food", "120 toll", "80 parking", or "250 rupees fuel".
- EONIS extracts the amount and maps common phrases to Food, Toll, Parking, Fuel, or Other.
- Check the interpreted amount and category in the confirmation dialog. Tap **Save expense** to write it to the local expense ledger, or **Try again** to discard it.

## Android Auto behavior

The phone app observes AndroidX `CarConnection`. When Android Auto projection is active, opening EONIS on the phone automatically launches the speech-recognition activity. Google Maps remains the app shown on the car display; EONIS does not attempt to replace Maps or draw an unsupported floating panel.

This is an app-launch convenience, not a background hotword listener. EONIS does not continuously listen for "Hey Google" or keep the microphone active. Google Assistant may be able to open the installed EONIS app by name, but reliable in-app Assistant App Actions (for example, a custom "add expense" command handled directly by Assistant) require separate App Actions integration and distribution eligibility. Sideloaded APK installation does not guarantee those App Actions.

## Privacy and safety

Speech recognition starts only after EONIS is opened while Android Auto projection is active, or after the user taps the microphone button. The recognized phrase is parsed in memory and is not stored as a separate transcript. No expense is saved until the user confirms it.

Do not handle the phone while a vehicle is moving. Use the feature only when safely stopped or as a passenger where permitted.

Voice fuel entries record spend in the expense ledger. They do not replace the detailed fuel-stop form (odometer and litres) required for mileage calculations.
