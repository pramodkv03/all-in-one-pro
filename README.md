# All-in-One Pro — PRO v1.1.0 (Free Android Edition)

Video wale **All-in-One Pro PRO v1.1.0** tool jaisa Android app — Kotlin + Jetpack Compose, 100% free, no license key, no paid server.
Sab kuch phone par hi save hota hai (SharedPreferences, app-private storage).

**Download APK (GitHub Releases):**
👉 https://github.com/pramodkv03/all-in-one-pro/releases/latest

Direct APK: https://github.com/pramodkv03/all-in-one-pro/releases/download/v1.1.0/AllInOnePro-v1.1.0-free.apk

- Package: `com.allinonepro.app`
- Version: `1.1.0` (versionCode 2)
- Min Android: 8.0 (API 26), Target: Android 14/15
- Size: ~5.8 MB
- Signed: V3 signed (build ke waqt key `~/.allinonepro/` me generate hoti hai; repo me include nahi hai)

> Local build se APK `build/allinonepro-debug.apk` par banta hai; wahi file release me `AllInOnePro-v1.1.0-free.apk` naam se attach ki gayi hai.

---

## Kya-kya bana hai (video ke hisaab se)

### Sidebar (dark navy, video jaisa)
- Brand: blue play logo + **All-in-One Pro / PRO**
- **Dashboard**
- **ACCOUNTS**: Google Flow, Muse, ChatGPT, Gemini, Meta AI, Facebook & Insta, AI33 Pro voice, ElevenLabs, Flow Music, Hark (har item par account count badge)
- **CONNECT**: Cloud connector
- **SYSTEM**: Settings, Activity
- Pinned footer: **Help & support** (WhatsApp) + **Connector status** (offline / configured)

### Dashboard
- Time-based greeting + "Google Flow credits across all your accounts"
- Info banner (accounts phone par save hote hain)
- Stat cards: **Credits left** (`across N checked accounts`) + **Used this cycle**
- **Credits by account** list, empty state "No credit data yet", **Refresh credits** button
- Google Flow accounts add/edit karne ka link
- Credits auto-refresh (Settings me chosen schedule, default har 6 ghante, app khula ho tab)

### Har service page (video wala common template)
1. Header: icon + `<Service> accounts` + description
2. Stat cards: **Accounts** + **Signed in (n / total)**
3. **Browsers** card:
   - "At once" chips — video wale options per service (3 5 6 10 20 50 / 3 4 5 10 20 50 / etc.)
   - **▶ Run** aur **In background** buttons (account check chalata hai, last checked time + run count update karta hai)
   - Max windows helper line ("At most N Chrome windows stay open…")
   - Website URL field + "Open this page" + "Use default page"
   - Last run time
4. **Plan card** — `<Plan> plan · N of 999 accounts in this section` + progress bar
5. **Warning/notice box** (orange) — OpenAI ToS, Meta policy, cost warnings, etc.
6. **VPN / proxy card** (Muse + Hark) — **Use a proxy** field, **Get a free USA VPN** (guide + VPN settings kholta hai), **I have a VPN file** (file picker, naam save hota hai)
7. **Setup steps** (Facebook & Insta ke 2 steps)
8. **Accounts list**:
   - Search box (3+ accounts par)
   - Har account card: label, email, "Signs in with …", plan tag, **Signed in / Not signed in** tag, notes, added/checked time
   - Google Flow me credits number bhi dikhta hai
   - Quick actions: Open sign-in ↗, Mark as signed in / undo, Set/Edit credits (Flow), Edit, Delete, ⋮ menu
   - Limit 999 accounts per section (full hone par add block)
   - **＋ Add account** (primary) + ElevenLabs me **＋ Add many at once**
9. **Gemini** — Google Flow ke accounts share karta hai; account add karne par Google Flow page par le jata hai
10. **Facebook & Insta** — top actions: Open sign-in, ✓ Check all, ＋ Add browser
11. **ElevenLabs** — top actions: Open sign-in, ✓ Check all, ＋ Add many

### Add / Edit Account (kaam karta hai, restart par bhi rehta hai)
- Fields: **Account name*** (required), email/username, **Plan** dropdown, **Signs in with** (Meta AI / FB&Insta), Notes
- Toggles: **Already signed in?** aur **Open sign-in page after saving**
- Save karte hi account phone par save + activity log; sign-in page browser me khul jata hai (agar toggle on hai)
- Sign-in ke baad wapas aake **Mark as signed in** dabao — app sirf yes/no note rakhta hai
- **Add many** (ElevenLabs): ek line par ek account/email paste karo → sab accounts ek saath add
- **Set credits** (Google Flow): credits left + used this cycle type karo → Dashboard total update

### Settings (video jaisa)
- **License**: Active, Pro — "999 accounts in each section", free edition (no key needed), Check now
- **Updates**: version 1.1.0, Check for updates
- **Cloud connector**: summary (token masked / domain / password Set-Not set / auto-start), Open cloud connector, ngrok dashboard link
- **Credits**: Refresh credits automatically toggle + every 1 / 3 / 6 / 12 / 24 hours + Refresh now
- **Help & support**: optional WhatsApp support number (Help card se `wa.me` khulta hai)
- **Data & privacy**: storage info + **Reset app data** (confirm ke saath)

### Cloud connector page
- Status card: Offline / Ready to pair, ngrok address + Copy, **Test tunnel** (real HTTPS request karta hai), Open address
- **ngrok authtoken**: token ya poora `ngrok config add-authtoken ...` line paste karo — token nikal kar save hota hai
- **ngrok domain**: `something.ngrok-free.dev` validate karke save
- **Connector password**: min 8 chars, confirm match, Set/Change/Remove; "Not set" red / "Set" green
- Toggle: **Start the connector when the app opens**
- Test tunnel: domain reachable hai ya nahi, HTTP code ke saath batata hai

### Activity
- Har action ka log (account add/remove/sign-in, runs, credits, settings saves, connector changes), time ke saath; Clear activity

---

## Kya Android par real hai vs kya PC par chahiye (honest note)

| Cheez | Is APK me |
|---|---|
| Accounts add/edit/delete, plans, notes, signed-in checklist, credits | ✅ Phone par real, persist hota hai |
| Per-service browsers options (At once, Run, URL, limits, warnings, VPN/proxy fields, steps) | ✅ Real UI + local run/check |
| Add many, search, credits entry, Dashboard totals, activity log | ✅ Real |
| Settings (license, updates, credits schedule, support number, reset) | ✅ Real |
| Cloud connector settings (ngrok token/domain parse, password, auto-start) + tunnel reachability test | ✅ Real (settings phone par save; test actual network call karta hai) |
| Chrome profiles me real login / multi-account browser automation / Claude MCP bridge / ngrok tunnel chalana | ❌ PC wala kaam hai — phone APK ke andar Chrome desktop profiles aur Claude MCP server nahi chalta |

Matlab: account management + har service ke options + settings phone par poore kaam karte hain. Sign-in hamesha service ke official page par browser me hota hai (app aapka password/cookie kabhi nahi maangta). Cloud connector ki settings save hoti hain aur tunnel test hota hai; actual tunnel + Claude bridge PC par `ngrok` + desktop connector se hi chalega (jaise video me tha).

---

## Kaise use karein

1. APK install karo (`AllInOnePro-v1.1.0-free.apk`).
2. Sidebar me koi service kholo → **＋ Add account** → naam/email/plan bharo → **Add account**. Sign-in page khulega; wahan apne account se login karo.
3. Wapas app me aakar account card par **Mark as signed in** dabao.
4. Google Flow accounts ke liye **Set credits** se credits daalo → Dashboard par total dikhega.
5. **Settings → Cloud connector** me ngrok token, domain aur password bharo → **Test tunnel** se check karo.

---

## Build

### Option A — bina Gradle/Android Studio (is repo me use hua)
```bash
export PATH="$PREFIX/bin:$PATH"
export ALLINONE_TOOLCHAIN="$HOME/android-toolchain"   # android.jar, compose compiler, kotlinc
bash tools/build.sh debug
# -> build/allinonepro-debug.apk (signed)
```
`tools/resolve.py` Maven deps download karke `build/libs/deps-merged.jar` banata hai; `build.sh` aapt2 → kotlinc → d8 → zipalign → apksigner chalata hai. Signing key `~/.allinonepro/` me generate hoti hai.

### Option B — Android Studio / Gradle
Root me `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `app/build.gradle.kts` hain (AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, minSdk 26, targetSdk 35, versionName 1.1.0).
```bash
gradle :app:assembleDebug
```
Manifest me `package` attribute jaan-boojh kar nahi hai (AGP namespace use karta hai); on-device `build.sh` aapt2 ke liye copy me package inject karta hai.

---

## Project structure
```
allinonepro/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/ (strings, themes, vector launcher icon)
│       └── java/com/allinonepro/app/
│           ├── MainActivity.kt      (shell, sidebar, top bar, help dialog, auto-refresh)
│           ├── Model.kt             (constants + 10 ServiceDefs + data classes)
│           ├── Store.kt             (persistence + accounts/services/settings/logs)
│           ├── Theme.kt, Ui.kt, Util.kt
│           ├── DashboardScreen.kt
│           ├── ServiceScreen.kt     (per-service template + dialogs)
│           ├── ConnectorScreen.kt
│           ├── SettingsScreen.kt
│           └── ActivityScreen.kt
├── tools/ (build.sh, resolve.py, deps.txt)
├── build.gradle.kts, settings.gradle.kts, gradle.properties
├── README.md
└── build/allinonepro-debug.apk
```
