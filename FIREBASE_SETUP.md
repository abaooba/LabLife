# Firebase Google Sign-In — Setup

LabLife gates the app behind "Sign in with Google", backed by Firebase
Authentication. There is no Firebase desktop SDK, so LabLife uses the standard
**OAuth 2.0 loopback flow with PKCE** to get a Google ID token, then exchanges
it with the Firebase Auth REST API (`accounts:signInWithIdp`).

You need three values. None of them are committed to git — they live in
`~/.lablife/firebase.properties` on each machine.

## 1. Create the Firebase project

1. Go to <https://console.firebase.google.com> → **Add project**.
2. Name it (e.g. `lablife`). Analytics is optional.
3. In the project, **Build → Authentication → Get started**.
4. **Sign-in method** tab → enable **Google** → set a support email → Save.

## 2. Get the Firebase Web API key

- **Project settings (gear icon) → General → Web API Key**.
- This is `firebase.apiKey`.

## 3. Create a Google OAuth "Desktop app" client

A Firebase project is also a Google Cloud project, so:

1. Go to <https://console.cloud.google.com> and pick the **same project**.
2. **APIs & Services → OAuth consent screen**: configure it (External is fine
   for testing; add yourself as a Test user while it's unpublished).
3. **APIs & Services → Credentials → Create credentials → OAuth client ID**.
4. Application type: **Desktop app**. Create.
5. Copy the **Client ID** → `google.clientId` and **Client secret**
   → `google.clientSecret`.

> Desktop OAuth clients use a loopback redirect (`http://127.0.0.1:<port>`),
> which LabLife registers automatically at runtime — no redirect URI to
> configure in the console.

## 4. Drop in the config

Create `~/.lablife/firebase.properties`:

```properties
firebase.apiKey=AIza...realkey...
google.clientId=1234567890-abcdef.apps.googleusercontent.com
google.clientSecret=GOCSPX-...realsecret...
```

(Bundled `src/main/resources/firebase.properties` stays as placeholders and is
only the fallback. Keeping real values in `~/.lablife/` keeps them out of git.)

## 5. Run

`mvn -o javafx:run` → the login screen appears → **Sign in with Google** opens
your browser → after consent the app continues to the dashboard. The session
is cached at `~/.lablife/session.json`, so subsequent launches skip the login
screen until you sign out.
