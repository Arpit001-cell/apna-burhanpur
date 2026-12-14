# Apna Burhanpur — Twilio Verify OTP setup

The login flow now sends and checks OTPs through **Twilio Verify v2**. Existing user records, CLIENT/OWNER/ADMIN role checks, MySQL persistence and JWT creation remain in `AuthService`.

## 1. Create a Verify Service

1. Sign in to the Twilio Console.
2. Open **Identity → Verify → Services**.
3. Create a Verify Service (friendly name: `Apna Burhanpur OTP`).
4. Copy the Service SID. It starts with `VA` and is 34 characters long.
5. If the Console asks you to upgrade before creating a service, the account must be upgraded first. Do not try to use a Messaging phone number as the Verify Service SID.

Twilio Verify manages the OTP code and delivery; a purchased Twilio phone number is not required for Verify.

## 2. Configure environment variables

Set these environment variables on the machine that runs Spring Boot. Do not paste credentials into Java files, `application.properties`, Git, screenshots, or chat.

- `TWILIO_ACCOUNT_SID` — Account SID from Twilio Console (`AC...`)
- `TWILIO_AUTH_TOKEN` — Auth Token from Twilio Console
- `TWILIO_VERIFY_SERVICE_SID` — Verify Service SID (`VA...`)
- `DB_USERNAME` — MySQL username (defaults to `root`)
- `DB_PASSWORD` — MySQL password
- `JWT_SECRET` — a random secret of at least 32 characters

Example for Windows Command Prompt (replace values locally; do not commit this file):

```bat
set TWILIO_ACCOUNT_SID=ACxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
set TWILIO_AUTH_TOKEN=your_auth_token
set TWILIO_VERIFY_SERVICE_SID=VAxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
set DB_USERNAME=root
set DB_PASSWORD=your_mysql_password
set JWT_SECRET=replace_with_a_long_random_secret_value_32_chars_minimum
```

These `set` commands apply only to that Command Prompt session. Start STS from that same session if you want STS to inherit them, or add the variables in **Run Configurations → Environment** for the Spring Boot application.

## 3. Run in Spring Tool Suite (STS)

1. Extract the ZIP.
2. In STS choose **File → Import → Maven → Existing Maven Projects**.
3. Select the extracted `apna-burhanpur` folder and import `pom.xml`.
4. Make sure MySQL is running and the `apnaburhanpur` database exists.
5. Set the environment variables above in the Spring Boot Run Configuration.
6. Run `Application.java` as **Spring Boot App**.
7. Open the website and choose Customer or Owner login.
8. Enter a 10-digit Indian mobile number, request OTP, and enter the SMS code.

## 4. API flow

- `POST /api/auth/check-login` — validates the selected portal before sending an SMS.
- `POST /api/auth/send-otp` — starts a Twilio Verify SMS verification.
- `POST /api/auth/verify-otp` — checks the code with Twilio; only an `approved` result proceeds to the existing login/auto-registration and JWT flow.
- `GET /api/auth/config` — returns `mode: twilio` so the browser uses the backend Twilio flow instead of Firebase.

Request examples:

```json
{"mobile":"9876543210","role":"CLIENT"}
```

```json
{"mobile":"9876543210","otp":"123456","role":"CLIENT","name":"Test User"}
```

Use a real code delivered by Twilio; the example code above is only a shape example.

## 5. Trial and production notes

- A Twilio Trial account requires destination numbers to be verified in Twilio before sending verification messages to them. The Console may also require an account upgrade before it lets you create/manage a Verify Service.
- Real SMS delivery cannot be confirmed until valid Twilio credentials and a Verify Service SID are configured and the account's trial/country restrictions are satisfied.
- The application applies a 30-second resend cooldown per phone number in the running application instance. Use a shared distributed rate limiter for multi-instance production deployments.
- Keep Twilio credentials server-side only. Never return them from `/api/auth/config`.

## 6. Credential hygiene

The uploaded archive contained a database password and application configuration values. The updated source uses environment variables and the distributed ZIP excludes `.git` history and compiled `target` files. Rotate any database password or JWT signing secret that was previously exposed, and use new values locally.
