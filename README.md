<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="128" alt="Ezhuthola icon" />
</p>

<h1 align="center">Ezhuthola — Malayalam Keyboard</h1>

<p align="center">
  <b>Type Malayalam the way you text: in Manglish.</b><br/>
  Type <code>ente keralam</code> and get <b>എന്റെ കേരളം</b>.<br/>
  No ads. No tracking. No internet. Just a keyboard.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green" alt="Platform: Android" />
  <img src="https://img.shields.io/badge/License-GPL--3.0-blue" alt="License: GPL-3.0" />
  <img src="https://img.shields.io/badge/Kotlin-100%25-purple" alt="Kotlin 100%" />
  <img src="https://img.shields.io/badge/Min%20SDK-26-orange" alt="Min SDK 26" />
  <img src="https://img.shields.io/badge/Permissions-none-brightgreen" alt="Permissions: none" />
  <img src="https://img.shields.io/badge/Ads-none-brightgreen" alt="Ads: none" />
  <a href="https://f-droid.org/packages/com.rr.numio.ezhuthola/"><img src="https://img.shields.io/f-droid/v/com.rr.numio.ezhuthola" alt="F-Droid version" /></a>
</p>

Ezhuthola (എഴുത്തോല, the palm-leaf manuscript) is a free, open-source Malayalam keyboard for Android.
Part of [Numio](https://getnumio.org) — small, honest apps made by a Keralite.

---

## 🌴 Why Ezhuthola

Most Manglish keyboards are closed source, and many show ads or ask for internet access.
Ezhuthola is different:

- ✅ **No permissions at all.** Not even internet. Nothing you type ever leaves your phone.
- ✅ **No ads, no accounts, no tracking.** Ever.
- ✅ **Free and open source** (GPL-3.0). Anyone can read the code.

## ✨ Features

### മ Malayalam (Manglish)
- ✅ Type in English letters and get Malayalam: `njan` → ഞാൻ, `adipoli` → അടിപൊളി
- ✅ Its own transliteration engine, written from scratch in Kotlin
- ✅ Word suggestions ranked by how often Malayalam words are actually used
- ✅ Word forms with endings: `keralathil` → കേരളത്തിൽ, built from a real base word + ending
- ✅ Learns your words: the suggestions you pick come first next time
- ✅ Only real words in the strip: no made-up spellings once a real word is found
- ✅ English words are written the Malayali way: `four` → ഫോർ, `station` → സ്റ്റേഷൻ, `media` → മീഡിയ

### 🔤 English
- ✅ Word suggestions and completion
- ✅ Autocorrect (`setteng` → setting) — press backspace to undo it
- ✅ Knows chat words like bro, tbh, ngl, rizz and delulu
- ✅ A big spelling list for the words chats miss: `backsp` → backspace, `screensh` → screenshot
- ✅ Fixes the sure ones on space: `i` → I, `im` → I'm, `dont` → don't
- ✅ Leaves your Manglish alone (poda, adipoli…)
- ✅ Learns as you type: a new word typed 3 times is learned by itself; a **Missing words** list in settings shows the rest

### 🧰 Everything else
- ✅ **Next word**: after a space, the words you usually type next (`I` → want, don't, think). Learned from your own typing, on your phone, in English and Malayalam
- ✅ One tap to switch: the yellow **ola** key changes between Malayalam and English
- ✅ Emoji panel (hold the comma key) with **emoji search in English, Manglish and Malayalam** — try `love`, `chiri` or `ചിരി`
- ✅ 🎤 Voice typing key: hands over to the voice typing app you already have (Ezhuthola itself never uses the microphone)
- ✅ Clipboard history: tap to paste, hold to pin or delete. Passwords and OTPs are never saved
- ✅ **Clean copied links**: tracking like `?si=`, `utm_source` and `fbclid` is taken out of links you paste with Ezhuthola, using the ClearURLs rules
- ✅ **Stickers**: make your own from a photo (trace, magic wand, eraser, shapes) or Malayalam text, add your own pictures or `.wastickers` packs, and send them as real WhatsApp stickers. All offline
- ✅ Two symbol pages, with ₹ on both
- ✅ Number hints on the top row
- ✅ Themes: Numio, Black & White, Light, Blue Night, or **your own photo** (with a dim slider)
- ✅ Vibration and key sound settings
- ✅ Hold the space bar to switch keyboards

## 📸 Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="180" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="180" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="180" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpg" width="180" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.jpg" width="180" />
</p>

## 📲 Install

<a href="https://f-droid.org/packages/com.rr.numio.ezhuthola/"><img src="https://f-droid.org/badge/get-it-on.png" alt="Get it on F-Droid" height="80" /></a>

- **F-Droid (recommended, updates automatically):** [f-droid.org/packages/com.rr.numio.ezhuthola](https://f-droid.org/packages/com.rr.numio.ezhuthola/)
- **GitHub:** download the APK from [Releases](https://github.com/rag-creation/ezhuthola/releases)

Then:

1. Open **Ezhuthola** and follow the setup steps
2. Turn on Ezhuthola in **Settings → Keyboard list**
3. Choose Ezhuthola as your keyboard

Requires Android 8.0 (Oreo) or newer.

## 🔒 Privacy

Ezhuthola asks for **no Android permissions**. It cannot reach the internet, so it cannot send anything anywhere.
Learned words, next-word pairs, clipboard clips (pinned ones, and the last 20 copied) and settings are stored only on your phone, inside the app, and are left out of cloud backup.
Uninstalling Ezhuthola removes all of it.

## 🛠️ Built with

- [Kotlin](https://kotlinlang.org) and [Jetpack Compose](https://developer.android.com/jetpack/compose)
- Android's InputMethodService
- Ezhuthola's own transliteration rules and engine (no external transliteration library)

## 🙏 Credits and licences

Ezhuthola stands on the work of these people and projects. Thank you.
Full details are in [CREDITS.md](CREDITS.md); full licence texts are in the [licenses](licenses/) folder.

| What | By | Licence | Used for |
|---|---|---|---|
| [FrequencyWords](https://github.com/hermitdave/FrequencyWords) (from [OpenSubtitles](https://www.opensubtitles.org/), 2018) | Hermit Dave | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Malayalam and English word frequencies: `ml_words.tsv`, `en_words.tsv` (adapted, so also CC BY-SA 4.0) |
| [US Census 1990 names](https://github.com/en-wl/wordlist/tree/v1/other), [Moby names](https://github.com/en-wl/wordlist/tree/v1/other) | US Census Bureau, Grady Ward | Public domain | Used by `tools/make_en_names.py` to spot people's names in the subtitle list, so they are never suggested: `en_names.txt` |
| [CMU Pronouncing Dictionary](https://github.com/cmusphinx/cmudict) | Carnegie Mellon University | [BSD 2-clause](licenses/CMUdict-BSD.txt) | How English words sound, so English typed in Malayalam mode is spelled the Malayali way (four → ഫോർ): `en_ml_words.tsv` |
| [ClearURLs Rules](https://github.com/ClearURLs/Rules) | Kevin Roebert and the ClearURLs contributors | [LGPL-3.0](licenses/ClearURLs-Rules-LGPL-3.0.txt) | Clean copied links: which parts of a link are tracking (`?si=`, `utm_`, `fbclid`…): `clearurls_rules.txt`, converted by `tools/make_clearurls.py` (referral-marketing rules left out, as in ClearURLs' defaults) |
| [Tatoeba](https://tatoeba.org) English sentences | Tatoeba contributors | [CC BY 2.0 FR](licenses/Tatoeba-CC-BY-2.0-FR.txt) | Next-word suggestions on day one: only the counts of which word follows which, no sentences: `en_pairs.tsv`, made by `tools/make_en_pairs.py` |
| [ESDB / SCOWL](https://github.com/en-wl/wordlist) (size 60, American and British) | Kevin Atkinson | [ESDB licence](licenses/ESDB-SCOWL.txt) (MIT-like) | Spelling list: real English words the subtitles miss (backspace, screenshot) are left alone, not "corrected", and offered after the main list: `en_known_words.txt` |
| [Unicode CLDR](https://github.com/unicode-org/cldr-json) annotations (CLDR 48, English and Malayalam) | Unicode, Inc. | [Unicode License v3](licenses/Unicode-License-v3.txt) | Emoji names and search keywords |
| [Unicode Emoji](https://github.com/unicode-org/unicodetools) `emoji-test.txt` (Emoji 17.0) | Unicode, Inc. | [Unicode License v3](licenses/Unicode-License-v3.txt) | Emoji list and order: `emoji_keywords.tsv` |
| Malayalam fonts: [Baloo Chettan 2](https://github.com/EkType/Baloo2), [Manjari](https://github.com/smc/manjari), [Gayathri](https://gitlab.com/smc/fonts/gayathri), [Chilanka](https://gitlab.com/smc/fonts/chilanka) | Ek Type; Swathanthra Malayalam Computing | [SIL OFL 1.1](licenses/) | Sticker captions; Manjari Bold is also the lettering on the logo |
| [AndroidX](https://developer.android.com/jetpack/androidx) (Jetpack Compose, Material 3, Core, Lifecycle, Activity, Emoji2 Emoji Picker) | Google / The Android Open Source Project | [Apache 2.0](licenses/Apache-2.0.txt) | App and keyboard UI |

Ezhuthola's own work, under **GPL-3.0**:

- `ezhuthola_rules.json` — the Manglish → Malayalam transliteration rules
- `ml_extra_words.tsv` — common words the subtitle list misses, like place names (കേരളം, തൃശ്ശൂർ, ദുബായ്) and festivals
- `en_extra_words.tsv` — English chat words (bro, tbh, ngl…), app and phone words, and Kerala and UAE places
- `emoji_manglish.tsv` — Manglish emoji search words (pwoli, umma…)
- The sticker maker: trace, magic wand, eraser, shapes and cut-out border are written from scratch in Kotlin, with no outside library or model
- `ml_test_cases.tsv` — Manglish → Malayalam test cases from real-world typing

Emoji images are drawn by your phone's own emoji font; none are bundled in the app.

Unicode and the Unicode Logo are registered trademarks of Unicode, Inc. in the United States and other countries.

## 📄 Licence

Ezhuthola is free software: you can redistribute it and/or modify it under the terms of the
[GNU General Public License v3.0](LICENSE).

The word-frequency lists adapted from FrequencyWords are shared under **CC BY-SA 4.0**, and the
emoji data under the **Unicode License v3**, as their licences require.

## 🤝 Contributing

Found a word that comes out wrong, or a word Ezhuthola doesn't know?
[Open an issue](https://github.com/rag-creation/ezhuthola/issues) — Manglish spellings are very welcome.

---

Built by RR with help from Claude · [Numio](https://getnumio.org) · Made by a Keralite 💛
