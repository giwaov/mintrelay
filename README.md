# MintRelay

**“Which SKR did you mean?”** Two screenshots can show the same ticker. One changed character in the middle of a mint can point somewhere else.

MintRelay turns a Solana mint and its market snapshot into a wallet-signed card. Send it through Android's share sheet or let someone scan it face to face. Recipients can check the signature offline, compare the entire address against the one in their chat, and see how price and pool reserves have moved since the card was signed.

**[Download MintRelay.apk](https://github.com/giwaov/mintrelay/releases/download/v1.0.0-preview.2/MintRelay.apk)** · [Release notes and checksum](https://github.com/giwaov/mintrelay/releases/tag/v1.0.0-preview.2) · [Market service](https://mintrelay-giwaov.onrender.com/health)

Android 8 or later · 15 MB · Debug preview for isolated testing. The local Gradle build, five protocol tests, four proxy tests and APK v2 signature verification passed. **[Wallet test passed on Android 15](https://github.com/giwaov/mintrelay/actions/runs/49290745082)**. The emulator installed the published APK, connected to Solana Mobile’s Fake Wallet, signed an SKR card and displayed the verified signature. Changing character 16 produced a mismatch. Physical camera and Seeker hardware testing remain open.

**Getting started** · Download the APK from the release above on a test device. Check the SHA-256 against the release notes. For message signing, use Solana Mobile's [Fake Wallet test APK](https://github.com/solana-mobile/mobile-wallet-adapter/releases/download/v2.2.1/fakewallet-v1-debug.apk) on an isolated emulator or a test device with no real wallets. Use no real credentials or funds.

## On Android

<img src="docs/01-home.png" width="24%" alt="Choose a Solana mint"> <img src="docs/02-market.png" width="24%" alt="Review the SKR market quote"> <img src="docs/04-mismatch.png" width="24%" alt="Find the change at character 16"> <img src="docs/03-proof.png" width="24%" alt="Verify the Fake Wallet signature">

These four screens are from the published Preview 2 APK running on an Android 15 emulator with Solana Mobile’s Fake Wallet. The comparison deliberately changes character 16. The QR code on the last screen carries the original signed mint. [Reproduce the checks](docs/testing.md).

## Scan a signed example

Open MintRelay on Android and scan this QR from another screen. On one device, copy [the card text](docs/example.txt) and paste it into MintRelay. Look for **Signature verified**. Change the last digit of the pool reserve from 9 to 8 and paste it again. The app should reject the edit.

<img src="docs/scan.png" width="280" alt="Signed Seeker token example for MintRelay">

This is a receiver test fixture signed with a disposable Ed25519 key in Node. It uses a dated SKR snapshot from [CoinGecko’s GeckoTerminal](https://www.geckoterminal.com/solana/tokens/SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3). No wallet approval is involved in the fixture. A successful check confirms message integrity. It cannot tell you whether to trust the sender.

## Try the one-character test

1. Open **Seeker · SKR**. Read the full mainnet mint and the quote timestamp. The green seal is a visual cue derived from the address. Always compare the full address.
2. Tap **Compare addresses** → **Try a one-letter change**. This deliberately changes one character in the middle. The highlighted comparison is local. No transaction is created.
3. Go back and tap **Connect wallet**. Authorize an isolated test wallet. Tap **Sign mint card** and inspect the plaintext before approving the message.
4. Share the card with another Android phone. The other person can scan the QR inside MintRelay or send the text to MintRelay via Android Share. Confirm the sender's public key independently, then pin it for future cards.
5. Edit the mint or price in the signed text and try importing it again. The altered card is rejected. Compare an intact card against the address received in chat.

## How CoinGecko API is used

The price and pool depth travel with the signed mint. When the recipient opens a card, MintRelay compares an updated quote with the figures the sender signed. A previously shared price is never a promise of execution.

- Android requests only `GET /v1/{base58Mint}` from the [Node service](proxy.mjs). The server validates the 32-byte address and uses the exact case-sensitive key in CoinGecko's `/simple/token_price/solana` response. It also queries GeckoTerminal's `/networks/solana/tokens/{mint}` for the matching DEX symbol, total pool reserves, 24h DEX volume and fallback DEX price. A final CoinGecko contract lookup checks the exact Solana platform address.
- The server coalesces simultaneous lookups, caches for one minute, caps upstream requests and uses a fixed list of upstream hosts. It accepts no wallet address field, signature or card. The mint and standard HTTP metadata are visible to the proxy.
- The app can display saved quotes during Render cold starts or upstream throttling. The three starter snapshots were captured on 14 Dec 2026. Saved data is explicitly labeled. Quote times are provider timestamps for CoinGecko or proxy retrieval times for GeckoTerminal. A dash indicates unavailable or sub-dollar totals. Zero is the missing-reserve marker on the wire.
- [Data provided by CoinGecko](https://www.coingecko.com/) and [GeckoTerminal](https://www.geckoterminal.com/). A wallet signature authenticates the signed values as the sender's claim. CoinGecko does not sign these cards.

## How Solana Mobile is used

New project started 14 Dec 2026. Scaffolded via `npx solana-mobile@latest create mintrelay --template kotlin-compose-minimal --skip-git --skip-install --skip-init --pm npm` with a locally cached official template archive. Native Kotlin + Jetpack Compose. The template's Seeker Connect client uses MWA for wallet authorization, message signing and disconnect. Devnet wallet session, mainnet token data, no transaction or funds needed. Tested protocol uses Ed25519 over the exact UTF-8 body in [Relay.kt](app/src/main/java/com/giwaov/mintrelay/Relay.kt). Line endings normalize to LF. QR codes and share text carry the same payload.

**Trust boundary.** A valid card can be replayed. A signer can lie about a quote or timestamp. Anyone can sign a card for any token. The signature establishes control of the signing key, never token ownership, real-world identity or safety. The pinned sender is local to this install. The built-in SKR mint is a reference, not evidence of device ownership. No Seed Vault or hardware attestation claim.

## Build from source

Use JDK 21 and Android SDK 37 with build tools 37.0.0. Set ANDROID_HOME to the SDK folder. Open this repository in Android Studio or run the following from the repository root.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Windows uses `gradlew.bat`. For testing use an isolated emulator and the official [Fake Wallet v2.2.1](https://github.com/solana-mobile/mobile-wallet-adapter/releases/tag/v2.2.1). Never import a real recovery phrase. The proxy serves the certificate fingerprint for Preview 2. Your own builds use a different certificate, so a wallet may warn that the app identity is unverified.

## Proxy setup

Node 22 or later. Run `npm test` then `npm start`. No npm dependencies. [Environment example](.env.example). Public APIs work without a key subject to upstream limits. If using a CoinGecko Demo key, set COINGECKO_DEMO_KEY only on the server. To self-host, update the HTTPS base URL in Market.kt and the dApp identity in MainViewModel.kt. Never put an API key in Android resources.

## Reproducing the checks

[Android CI](.github/workflows/android.yml) builds a debug APK, runs the unit tests, installs a checksum-pinned Fake Wallet on a disposable Android 35 emulator, drives the message flow, and checks for the signature and mismatch screens. For the published preview, CI checks the release SHA-256 and runs that exact download. If the Android sources or Gradle inputs change, CI builds a new test APK and runs the Android unit tests first. The three-day artifact includes screenshots and an encrypted test recording. To capture a recording in a fork, replace recording.pub with your own RSA-3072 public key. Keep its private key off GitHub. This is a developer preview, not a production store release.
