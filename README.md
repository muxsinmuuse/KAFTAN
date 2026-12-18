# Kaftan v2.0 🎮

Ciyaar game ah: intro animation, lobby leh 4 card, ciyaar offline, liis hormuud, online duel, codad iyo animation.
Tignoolajiyada: Kotlin (Jetpack Compose) + Java + Firebase + GitHub Actions.

## Sida loo cusboonaysiiyo (v1 -> v2)

1. Soo dejiso `kaftan-v2.zip`.
2. Codespace-kaaga ku fur: Explorer -> **⋯ -> Upload...** -> dooro `kaftan-v2.zip`.
3. Terminal:

```
unzip -o kaftan-v2.zip && rm kaftan-v2.zip
git add -A
git commit -m "Kaftan v2"
git push origin main
```

4. **Actions** ayaa dhisaya APK-ga cusub. Soo dejiso, ku rakib (wuxuu bedelayaa kii hore).

## Firebase: waa in la cusboonaysiiyo (online duel-ka u baahan)

1. Firebase Console -> **Firestore Database -> Rules**.
2. Ka fur `firestore.rules` (Codespace), koobi dhammaan nuxurkiisa, ku dheji, riix **Publish**.
   (Waxaa lagu daray: calan (`flag`) iyo qaybta `rooms` ee online duel-ka.)
3. (Ikhtiyaari, laakiin la rabo) Qolalka duel-ka hore ayaa is-tirtiri kara:
   Firestore -> tab-ka **TTL** -> **Create policy** -> Collection group: `rooms`, Timestamp field: `expireAt`.

`google-services.json` GitHub Secret-ka hore ayaa ku filan, waxba ha bedelin.

## Sida loo tijaabiyo online duel

Waxaad u baahan tahay **laba telefoon** (ama saaxiib) oo labadaba app-ka haysta.
Labadaba: Settings (⚙️) -> magac geli -> Lobby -> **Online**. Qofka koowaad wuu sugayaa, kan labaadna wuu helayaa.

## Qaabka ciyaarta online

- 10 su'aalood, lambarro 1-10 (sida Ludo). Qofka dhinaciisa ah wuu tuuraa ama doortaa lambar.
- Su'aasha labadooduba way arkaan; 15 ilbiriqsi. Hadduu khaldo, ka-dheelaha ayaa jawaabaya.
- Dhibcaha lama tusayo inta ciyaarta socoto. Dhamaadka: **You won / You lose**, kadibna daaqad dhibco leh.
- Internet go'aa: "Internet-ka hubi..." + badhan **Forfeit**.

## Ammaan

- Qofkasta wuxuu qori karaa dukumiintigiisa keliya; hal ciyaar ugu badnaan 150 dhibcood.
- Hubinta dhibcaha ee server-ka (Cloud Functions, u baahan Blaze plan) waa v3.

## Haddii dhismuhu fashilmo

Actions -> run-ka cas -> raadi "e:" log-ka ku dhex -> sawir u soo dir.
