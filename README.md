# Kaftan v3.0 🎮

## Sida loo geliyo (mar keliya: u diyaari update-ka toos ah)

### A. Ka dhig repository-ga PUBLIC (u baahan update-ka toos ah)
GitHub -> repository **KAFTAN** -> **Settings** -> hoos u dhaadho **Danger Zone** -> **Change visibility** -> **Public**.
(Code-ka ayaa dadka arki karaan. `google-services.json` iyo furaha saxeexa waa qarsoodi, GitHub Secrets ayay ku jiraan.)

### B. Ku dar furaha saxeexa (Secret)
1. Fur faylka `kaftan-key-secret.txt` (taleefankaaga), dooro oo koobi **dhammaan** qoraalka.
2. GitHub -> **Settings -> Secrets and variables -> Actions -> New repository secret**
3. Magac: `KEYSTORE_BASE64`  |  Qiime: ku dheji qoraalka  ->  **Add secret**.
4. Faylkan **keydi** (ha lumin). Haddii uu lumo, update-yadu ma rakibmi doonaan kii hore.

### C. Geli code-ka
Codespace -> Explorer -> **⋯ -> Upload...** -> `kaftan-v3.0.zip`, kadibna Terminal:

```
unzip -o kaftan-v3.0.zip && rm kaftan-v3.0.zip
git add -A
git commit -m "Kaftan v3.0"
git push origin main
```

### C2. Firestore rules (v2.6: username-yada; v3.0: isbeddel ma jiro)
Firebase Console -> Firestore Database -> **Rules** -> ku dheji dhammaan `firestore.rules` -> **Publish**.
Haddii tan la sameyn waayo, username-ka lama abuuri karo.

### D. Rakib
Actions ayaa dhisaya. Marka uu cagaar noqdo, APK-ga ka soo dejiso **Releases** (bogga repository-ga, dhinaca midig) -> `Kaftan.apk`.
**Mar keliya**: uninstall garee game-kii hore (furaha saxeexa ayaa isbeddelay), kadibna rakib kan cusub.
Tan ka dib update kasta wuxuu ku rakibmayaa kii hore adigoon uninstall-garayn.

### E. Tijaabi update-ka toos ah
Actions -> **Build APK** -> **Run workflow**. Marka uu dhammaado, fur game-ka (Lobby): daaqadda update ayaa soo baxaysa.

## Update kasta (aniga ayaa sameynaya)
Waxaan bedelaa `release-notes.txt` (SO: iyo EN: sadar). Actions wuxuu abuurayaa Release cusub, game-kuna wuu ogaanayaa.

## Android
minSdk 23 (Android 6) ilaa kuwa cusub; ABI: arm64-v8a, armeabi-v7a, x86, x86_64.
