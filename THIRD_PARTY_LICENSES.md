# Third-party licenses

This project includes or depends on the works below. The app's own code is GPL-2.0-only (GNU General Public License, version 2 only) with an exception for Apache-2.0 libraries; see `LICENSE`.

License compatibility with GPL-2.0-only:

- **KosherJava Zmanim (LGPL 2.1):** compatible. The library is used unmodified as a normal dependency, which LGPL 2.1 allows in a work under any license. Section 3 of LGPL 2.1 also allows its code to be used under GPL version 2. Full text: `licenses/LGPL-2.1-KosherJava.txt`.
- **desugar_jdk_libs (GPL 2.0 with the Classpath Exception):** a build-time Android library that backports `java.time` to old Android versions. It is linked into the APK under the Classpath Exception.
- **Fonts (SIL OFL 1.1):** Frank Ruhl Libre, David Libre, IBM Plex Sans Hebrew, Inter and Heebo are bundled as separate font files in `app/src/main/assets/fonts/` and stay under the OFL. Inter and Heebo are subsets; under the OFL, a subset is a Modified Version and keeps the same license.
- **Vilna Sofer (GPL-2.0 with the font exception):** bundled as a font file in the same folder. The app is already GPL-2.0, so including the TTF is allowed. License text: `licenses/GPL-2.0-VilnaSofer.txt`.
- **Texts:** data, not code, kept under their own terms with credit (below).

## KosherJava Zmanim 3.0.0 (GNU Lesser General Public License 2.1)

Zmanim and Jewish calendar calculations use the Gradle / Maven dependency `com.kosherjava:zmanim:3.0.0`. The library is not copied into this tree. Source and license: [KosherJava/zmanim](https://github.com/KosherJava/zmanim). License text: `licenses/LGPL-2.1-KosherJava.txt`.

## Fonts (SIL Open Font License 1.1)

| Font | Copyright | License file |
|---|---|---|
| Frank Ruhl Libre | Copyright 2015 The Frank Ruhl Libre Project Authors | `licenses/OFL-FrankRuhlLibre.txt` |
| IBM Plex Sans Hebrew | Copyright © 2017 IBM Corp. with Reserved Font Name "Plex" | `licenses/OFL-IBMPlexSansHebrew.txt` |
| Inter (subset) | Copyright The Inter Project Authors | `licenses/OFL-Inter.txt` (also in the APK) |
| Heebo (subset) | Copyright The Heebo Project Authors | `licenses/OFL-Heebo.txt` (also in the APK) |
| David Libre | Copyright 2016 The David Libre Project Authors (https://github.com/meirsadan/david-libre), with reserved font name "Hadash", "Gentium" and 'SIL' | `licenses/OFL-DavidLibre.txt` |

## Vilna Sofer (GNU GPL 2.0 with the font exception)

Vilna Sofer Regular and Bold from [soferbooks/sofer-fonts](https://github.com/soferbooks/sofer-fonts) (`fonts/VilnaSofer.ttf`, `fonts/VilnaSofer-Bold.ttf`). Credit: Vilna Sofer (soferbooks/sofer-fonts; letters from Culmus Drugulin CLM, nikud from Frank Sofer / Taamey D / Taamey Frank CLM). License text, including the font exception: `licenses/GPL-2.0-VilnaSofer.txt`.


## Texts

- Ashkenaz and Sefard weekday tefillos and Birkas Hamazon: The Metsudah Siddur, 1981 (Avrohom Davis), via Sefaria, [CC BY](https://creativecommons.org/licenses/by/3.0/). The text is converted to this app's own format and section layout.
- Ashkenaz brachos: Daat Siddur Ashkenaz (daat.ac.il), public domain.
- Sefard brachos: Torat Emet 357, public domain.
- Edot HaMizrach: Siddur Edot HaMizrach, Shaliehsaboo Edition, [CC0](https://creativecommons.org/publicdomain/zero/1.0/).
- Tehillim: Tanach with Nikkud (tanach.us), public domain.
- Nusach Ari weekday text from Siddur Chabad, Hebrew Wikisource via Sefaria, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).


The About screen in the app lists these credits too.

- Ashkenaz Hallel (Shacharis): Psalms 113–118 and the closing bracha from The Metsudah Siddur, 1981, via Sefaria, [CC BY](https://creativecommons.org/licenses/by/3.0/). The opening bracha is from Daat Siddur Ashkenaz, Public Domain (http://www.daat.ac.il/daat/sidurim/tohen3.htm), because Sefaria's Metsudah node for that bracha is the Daat text.
- Sefard Hallel (Shacharis): Torat Emet 357, Public Domain. Sefaria's Siddur Sefard, Rosh Chodesh, Hallel has no Metsudah version.
- Sefard Kiddush Levana (end of Maariv): Torat Emet 357, Public Domain, via Sefaria (`Siddur Sefard, Kiddush Levanah`, https://www.sefaria.org/Siddur_Sefard,_Kiddush_Levanah). The rest of Sefard Maariv stays Metsudah.
- Nusach Ari Sefiras HaOmer (end of Maariv): Siddur Torah Ohr, Schulzinger Bros. 1940, pages 373-375, transcribed on Hebrew Wikisource, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Landing page: https://he.wikisource.org/wiki/%D7%A2%D7%9E%D7%95%D7%93:Siddur_Torah_Ohr_(Schulzinger_Bros._1940).pdf/373 . The 1940 scan is Public Domain in the United States (published 1931-1963, copyright not renewed; Wikimedia Commons File:Siddur Torah Ohr (Schulzinger Bros. 1940).pdf, Internet Archive Public Domain Mark 1.0). Ari Kiddush Levana and Ari Hallel from this printing were not bundled: Torah Ohr page 187 is empty (185-186 are only a partial Levana), and the Hallel pages (around 247-258) are empty or unfinished.
- Edot HaMizrach Hallel and Birkat HaLevana: Siddur Edot HaMizrach, Shaliehsaboo Edition, [CC0](https://creativecommons.org/publicdomain/zero/1.0/).
