# PureFlip Siddur

A siddur for keypad flip phones, made for the TCL Flip 2 running PureFlip. It works fully with the D-pad and does not need a touch screen. Hebrew dates, zmanim, and what is said on each day come from [KosherJava Zmanim](https://github.com/KosherJava/zmanim).

There are no ads, and the app does not use the internet. Coarse location is optional, only if you ask the app to snap to the nearest city; zmanim stay offline once a city is chosen.

This is version 0.2.3 (package `com.pureflip.siddur`). It runs on Android 5.0 and up, and it targets Android 11.

## Features

- **Tefillos:** Shacharis, Mincha, Maariv, Birkas Hamazon, brachos, Tehillim, and Shema al Hamitah.
- **Nusachos:** Ashkenaz, Sefard, Edot HaMizrach, and Nusach Ari.
- **Opens on the right tefillah:** the home screen shows the tefillah for the current time. At night, Now becomes Shema al Hamitah when it is time.
- **Home cards:** you can choose which cards to show and the order they appear. Seasonal cards for Sefiras HaOmer and Kiddush Levana appear when they are due.
- **Hallel** is included in Shacharis for Ashkenaz, Sefard, and Edot HaMizrach, with whole and half as each siddur has it.
- **Only what is said today:** inside a tefillah, parts that are not said today (for Rosh Chodesh, fast days, Chanukah, and so on) are folded up. Press OK to open them.
- **Insertions:** the top of the tefillah lists today's insertions.
- **Moving around a tefillah:**
  - A progress bar shows where you are, with a section count such as 3 / 9.
  - The menu jumps to any section.
- **Tehillim** by day of the month, day of the week, or by perek.
- **Bookmarks:** save your place from the menu and come back to it from the home screen.
- **Remember my place:** if you leave a tefillah in the middle, the app can offer to continue where you were.
- **Reminders:** optional reminders for Krias Shema, Mincha, Sefiras HaOmer, and Kiddush Levana, with a time you choose, plus yahrzeit reminders.
- **Auto-scroll** in the reader, from the menu, with a speed you can change.
- **Yahrzeits** by Hebrew date, with name, family details, and reminders the evening before and in the morning.
- **Zmanim** are figured for the city you pick. Turn on In Israel for the calendar used in Israel.
- **Display:**
  - Four home screen layouts: carousel, split, contents, and list.
  - Ten color themes in two groups (Light and Dark) and three text sizes.
  - Three tefillah fonts: Frank Ruhl Libre, Vilna Sofer, and David Libre.
  - Hide the small print, if you want the instructions tucked away.
  - Long names that do not fit scroll so you can read them.
- **Language:** the menus can be in English or Hebrew. In Hebrew the whole app reads right to left.

## Phones and screens

Screens stay in portrait and are laid out for a small keypad phone, about 240×320 dp (a TCL Flip 2). The app is pure Java with no native code, so it runs on armeabi-v7a phones.

The bottom bar shows the soft keys: the left soft key is the menu, the middle is OK, and the right soft key is Back. While a pop-up is open, the right soft key reads Cancel.

## Keys

On the home screen:

- The **D-pad** moves between tefillos.
- **OK** opens the selected tefillah.
- **1** to **7** open an item directly.

Inside a tefillah:

- **Up** and **Down** move one paragraph at a time. Hold the key to scroll smoothly.
- **Left** and **Right** jump to the next or previous section (the text runs right to left, so Left is forward).
- **8** and **2** move a page down or up.
- **OK** opens a folded part, or moves a page down.
- The **left soft key** opens the menu: Sections, Add bookmark, Text size, and Back to start.

In every list and pop-up, **Up** and **Down** move, **OK** picks, and **1** to **9** pick an item directly.

## Screenshots

See `screens/`.

## Building

You need JDK 17 and the Android SDK, with platform 34 and build-tools 34.0.0.

```sh
./gradlew :app:testReleaseUnitTest   # tests (JUnit and Robolectric)
./gradlew :app:assembleRelease       # unsigned APK in app/build/outputs/apk/release/
```

Sign the APK with your own key: run zipalign, then `apksigner sign`. No keys are kept in this repository.

## Credits

Texts:

- Ashkenaz and Sefard weekday tefillos and Birkas Hamazon: The Metsudah Siddur, 1981 (Avrohom Davis), via [Sefaria](https://www.sefaria.org) (CC BY).
- Ashkenaz brachos: Daat Siddur Ashkenaz ([daat.ac.il](https://www.daat.ac.il)) (public domain).
- Sefard brachos: Torat Emet 357 (public domain).
- Edot HaMizrach: Siddur Edot HaMizrach, Shaliehsaboo Edition (CC0).
- Tehillim: Tanach with Nikkud ([tanach.us](https://tanach.us)) (public domain).
- Nusach Ari weekday text: Siddur Chabad, Hebrew Wikisource via Sefaria (CC BY-SA 4.0).
- Nusach Ari Sefiras HaOmer: Siddur Torah Ohr, Schulzinger Bros. 1940, pages 373–375, transcribed on Hebrew Wikisource (CC BY-SA 4.0). The 1940 scan is public domain in the United States.
- Sefard Hallel and Sefard Kiddush Levana: Torat Emet 357 (public domain). The rest of Sefard Shacharis and Maariv stays Metsudah.
- Ashkenaz Hallel: psalms and the closing bracha from The Metsudah Siddur, 1981 (CC BY); the opening bracha from Daat Siddur Ashkenaz (public domain).
- Edot HaMizrach Hallel and Birkat HaLevana: Shaliehsaboo Edition (CC0).

Libraries:

- [KosherJava Zmanim](https://github.com/KosherJava/zmanim) 3.0.0 (LGPL 2.1).

Fonts, all under the SIL Open Font License 1.1:

- [Frank Ruhl Libre](https://github.com/fontef/frankruhllibre) (the default tefillah typeface).
- [David Libre](https://github.com/meirsadan/david-libre), SIL Open Font License 1.1.
- [Vilna Sofer](https://github.com/soferbooks/sofer-fonts) (Regular and Bold), GNU GPL 2.0 with the font exception.
- [IBM Plex Sans Hebrew](https://github.com/IBM/plex).
- [Inter](https://github.com/rsms/inter), included as a subset.
- [Heebo](https://github.com/OdedEzer/heebo), included as a subset.

## License

Copyright (C) 2026 Yidtech-101.

This app's own code is GPL-2.0-only with an exception for Apache-2.0 libraries. The full text and the exception are in `LICENSE`.

The bundled texts, fonts, and libraries keep their own licenses, as listed in `THIRD_PARTY_LICENSES.md` and `licenses/`.
