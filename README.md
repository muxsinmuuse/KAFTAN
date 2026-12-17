# Kaftan v1 🎮

Ciyaar su'aalo iyo jawaabo ah (Soomaali + English), dhibco, animation iyo leaderboard online.
Tignoolajiyada: Kotlin (Jetpack Compose) + Java + Firebase + GitHub Actions.

## Talaabo 1: Geli code-ka GitHub (telefoonka)

1. Ka samee akoon iyo repository cusub oo magaciisu yahay `kaftan` (github.com).
2. Repository-ga gudihiisa: **Code → Codespaces → Create codespace on main**.
3. Codespace-ka (VS Code ee browser-ka): Explorer-ka ku riix **⋯ → Upload...** oo dooro `kaftan-v1.zip`.
4. Terminal-ka (Menu → Terminal → New Terminal) ku qor:

```
unzip -o kaftan-v1.zip && rm kaftan-v1.zip
git add -A
git commit -m "Kaftan v1"
git push origin main
```

## Talaabo 2: Dhis APK-ga

1. Repository-ga → tab-ka **Actions** → **Build APK** → sug ilaa uu cagaar noqdo (3-6 daqiiqo).
2. Gudaha run-ka hoose ka hel **Artifacts → Kaftan-debug-apk** oo soo dejiso (browser-ka ku dhig "Desktop site" haddii loo baahdo).
3. Unzip garee, `app-debug.apk` fur, oo ogolow "Install unknown apps".

Nuqulkan hore wuxuu shaqeynayaa **offline** (Firebase la'aan). Talaabo 3 ayaa online-ka furaysa.

## Talaabo 3: Firebase (online leaderboard)

1. console.firebase.google.com → **Add project** → magac: Kaftan.
2. **Add app → Android**: package name = `com.kaftan.game` → soo dejiso `google-services.json`.
3. **Build → Authentication → Sign-in method → Anonymous → Enable**.
4. **Build → Firestore Database → Create database** (production mode, region kuu dhow).
5. Firestore → tab-ka **Rules** → ku koobi waxa ku jira `firestore.rules` → **Publish**.
6. GitHub repository → **Settings → Secrets and variables → Actions → New repository secret**:
   magac `GOOGLE_SERVICES_JSON`, qiimaha = dhammaan nuxurka `google-services.json`.
7. **Actions → Build APK → Run workflow**, kadibna APK-ga cusub ku rakib.

## Ammaan

- `google-services.json` lama keydiyo GitHub (waxaa ku jira `.gitignore`), waxaa laga qaadaa Secret-ka.
- Ciyaaryaha waa qarsoodi (Anonymous login); xeerarka Firestore waxay xaddidaan qoritaanka.
- v2: App Check, hubinta dhibcaha server-ka (Cloud Functions), C++ module yar.

## Haddii dhismuhu fashilmo

Actions → run-ka cas → riix talaabada cas → koobi khaladka (error) oo ii soo dir.
