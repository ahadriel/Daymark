# EONIS voice expense entry

The Expenses screen includes a tap-to-dictate flow powered by the device's installed Android speech-recognition app.

## Example phrases

- "500 rupees fuel"
- "120 toll"
- "80 parking"
- "250 food"

EONIS extracts a numeric amount and maps common words to Fuel, Toll, Parking, or Food. Unmatched phrases are filed as Other.

## Review before saving

Speech recognition never writes an expense automatically. EONIS shows the amount, category, and interpreted title in a confirmation dialog. The user must tap **Save expense**; **Try again** discards the draft.

The speech recognizer is launched only after the user taps the microphone button. EONIS does not keep a background microphone listener or store the recognized transcript separately.

## Scope and safety

This first implementation is in the phone app. Use it while parked; do not operate the phone while driving. Android Auto remains a separate, category-limited POI experience. The car-library microphone API can capture audio, but it does not itself provide speech-to-text; an appropriate speech-processing implementation and policy review are required before adding expense commands to the car screen.

Voice fuel entries record the spend amount in the expense ledger. They do not replace the detailed fuel-stop form (odometer and litres), which is needed for mileage calculations.
