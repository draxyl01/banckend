# NEXUS NFC — compatible backend

This backend matches the Netlify dashboard contract:
- Dashboard polls `GET /api/status` and receives `{ "event": "...", "at": 123 }`.
- Android phone posts `POST /api/event` with `{ "event": "CARD_DETECTED" }`.
- The phone request must include `Authorization: Bearer <PHONE_TOKEN>`.

## Privacy design
The server accepts only these fixed event labels:
`PHONE_CONNECTED`, `PHONE_DISCONNECTED`, `NFC_READY`, `NFC_DISABLED`, `CARD_DETECTED`.

It deliberately ignores all other JSON fields and never needs a tag UID, NDEF record, card number, account data, PIN, CVV, or other card contents. Do not add such data.

## Deploy to Render using GitHub
1. Extract this ZIP.
2. Create a **private** GitHub repository named `nexus-nfc-backend`.
3. Upload the files in this folder to the repository root (not an extra nested folder).
4. In Render, choose **New + → Web Service**, connect that repository.
5. Runtime: Node. Build command: `npm install`. Start command: `npm start`.
6. Add environment variables:
   - `PHONE_TOKEN`: create a long random secret (keep it private).
   - `NETLIFY_ORIGIN`: `https://YOUR-NETLIFY-SITE.netlify.app` (no trailing slash).
7. Deploy. Your backend URL should look like `https://YOUR-SERVICE.onrender.com`.
8. In the Netlify dashboard, paste that backend URL into its backend URL field and save/connect if the dashboard provides that control.

## Test
Open `https://YOUR-SERVICE.onrender.com/` and expect:
`{"service":"NEXUS NFC status relay","ok":true}`

Then open:
`https://YOUR-SERVICE.onrender.com/api/status`
and expect a JSON status object.

## Android integration contract
When Android NFC reader mode detects a tag, send only:
`POST https://YOUR-SERVICE.onrender.com/api/event`
Header:
`Authorization: Bearer YOUR_PHONE_TOKEN`
`Content-Type: application/json`
Body:
`{"event":"CARD_DETECTED"}`

For app lifecycle status, use one of the other allow-listed event labels. Never serialize or transmit the Android `Tag` object or its ID/technology/data. The existing Android project must be updated to use this HTTPS endpoint and token; this ZIP is the backend, not an Android APK.
