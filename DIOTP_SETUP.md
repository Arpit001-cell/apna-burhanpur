# DiOTP OTP integration

The backend now uses DiOTP for SMS OTP send and verification.

## Render environment

In the `apna-burhanpur` web service, add this environment variable:

- Key: `DIOTP_API_KEY`
- Value: the API key copied from DiOTP Console

Do not put the key in JavaScript, HTML, GitHub source, or `application.properties` as a literal.

## Application configuration

`src/main/resources/application.properties` reads the key from the environment:

`diotp.api-key=${DIOTP_API_KEY:}`

## OTP flow

1. `POST /api/auth/send-otp` returns `{ "message": "...", "requestId": "..." }`.
2. The browser keeps `requestId` for the current OTP flow.
3. `POST /api/auth/verify-otp` sends `mobile`, `otp`, `role`, optional `name`, and `requestId`.
4. The backend verifies the request with DiOTP. Only a successful verification creates the app JWT.

## Test mode

New DiOTP accounts in Test mode can send OTP only to the phone number verified on the DiOTP account. Test with that exact number first. Real SMS to other users requires the account to be enabled for live sending and sufficient balance/plan.

## Deploy

Commit and push the updated project to the GitHub branch connected to Render, or upload this project to your repository. Wait for Render to show `Deploy succeeded`, then test the login flow using the DiOTP account's verified phone number.

The Maven wrapper may need internet access to download Maven/dependencies on first build.
