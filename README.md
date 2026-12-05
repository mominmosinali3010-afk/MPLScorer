# MPL Scorer (Momin Premier League – Winter 2026)

Kotlin + Jetpack Compose + Firebase (Auth phone OTP, Firestore)

## Setup
1. Android Studio ma `MPLScorer` folder open karo (JDK 17).
2. Firebase console ma project banavo -> Android app add karo, package: `com.mpl.scorer`.
3. SHA-1 / SHA-256 add karo (Android Studio -> Gradle -> app -> Tasks -> android -> signingReport).
4. `google-services.json` download karine `app/` folder ma muko.
5. Authentication -> Sign-in method -> **Phone** enable karo (testing mate Test phone numbers add kari shako).
6. Firestore Database banavo, Rules tab ma `firestore.rules` ni file paste karo -> Publish.
7. Pehla admin add karo: Firestore -> Start collection `admins` -> Document ID = `+91XXXXXXXXXX` (tamaro number), koi pan ek field (jem ke name).
8. Run.

## Flow
- App khule to **Viewer panel**: Live / Upcoming / Completed matches, live scorecard, points table (login nathi joitu).
- Upar **Admin** button -> OTP login -> number `admins` ma hoy to **Admin panel**.
- Admin: Teams banavo -> Players mobile number thi add -> New match -> Start -> Score.

## Notes
- Scoring balls batch write thi thay che, internet slow hoy to pan scorer phone par turant update dekhay, net aave tyare sync.
- Undo: runs/wickets/overs reverse thay, pan striker/non-striker/bowler nam "Set players" thi pachhu fix karvu pade.
- 10 wickets fixed che (match result ma wickets ni gananti).
