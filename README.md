# Sprout

A gamified daily journal and habit tracker. Ticking quests grows a plant pet, earns XP and coins, and unlocks badges. It also has a daily quote and fun fact, a mini challenge, a wins wall and a reward shop.

The app reminds you at **9:00 am** (plan your quests), **2:00 pm** (midday check) and **10:00 pm** (journal time).

## Get the APK

1. Push this folder to a GitHub repo, on the `main` branch.
2. GitHub Actions builds it in about 5 minutes (see the **Actions** tab).
3. On your phone, open the repo's **Releases**, then **Sprout (latest build)**, and tap `Sprout.apk`.
4. Allow "Install unknown apps" for your browser when Android asks, then install it.
5. Open Sprout and tap **Allow** when it asks to send notifications.

Each push to `main` builds a new APK. Install it over the old one and your data stays.

## Change things

- The whole app is `www/index.html`.
- To change reminder times, edit `setupNotifs()` in `www/index.html` (`hour` and `minute`).
- Data stays on the phone, in the app's local storage.

## Build locally (optional)

Requires Node 20, JDK 17 and the Android SDK.

```
npm ci
npx cap sync android
cd android && ./gradlew assembleDebug
```
