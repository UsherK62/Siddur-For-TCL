# Changelog

## 0.2.7

Fixes from the 0.2.6 phone test:
- Hebrew UI: the middle key says אישור, the Settings section names are Hebrew only, the Home date shows the Hebrew day name without 12/13, and the left key says תפריט.
- While the Home menu, reader menu or Sections list is open, the left key is blank instead of showing a stale Menu.
- The About title is "PureFlip Siddur" in English, and About has its own short help.
- Yahrzeit Add: Ben / bas shows בן until chosen, Relation shows "Not set".
- Hallel is not in the Sections list on days it isn't said. The "Not said today" note is on the same line as its heading, so it no longer sits over the next heading. Left and Right skip nested sections that start at the same place.
- Section names show the proper ״ and ׳ instead of ASCII quotes (display only; the text files are unchanged).
- Tehillim is spelled תהלים, and Bookmarks are סימנים in Hebrew.
- Today's Tehillim shows the day of the month with its month (for example ג׳ טבת).
- Page Down / Page Up page through a tefillah. Help says that Left and Right jump between sections. "After-brachos" is now "Brachos achronos". Shema al Hamitah is the same size as the other Brachos rows. The Home menu and reader menu say Back instead of Cancel.
- Hebrew Help texts say אישור instead of OK. The Sections list says Back instead of Cancel.
- After a jump to a section, the heading sits at the top of the screen, without a sliver of the paragraph before it.

## 0.2.6

What's new:
- Reminder notifications redone. Own siddur icon in the app's green, a clear title (Krias Shema, Mincha, Sefiras HaOmer, Kiddush Levana, Yahrzeit tonight / today) and the zman in the text (for example "Shkiah at 4:29 PM", "Tonight's count: 10"). English UI is English only, Hebrew UI is Hebrew only.
- A tap opens the right place: the tefillah, Sefiras HaOmer, Kiddush Levana, or that yahrzeit's own page. Back walks out through the app.
- Separate notification channels (Krias Shema, Mincha, Sefiras HaOmer, Kiddush Levana, Yahrzeit). One notification per reminder, replaced rather than stacked. Old ones go away by themselves when the zman has passed.
- Snooze 10 min on the reminders where it still helps.
- Turning a reminder on late still fires it when it still matters (tonight's Omer, Levana, a Shema or Mincha inside the lead time, a yahrzeit evening or day).
- Reminders replan after reboot, app update, time or time zone change, and after changing city, place, nusach or language. Deleting a yahrzeit cancels its reminders.
- Settings: the Home cards list now says Back instead of Cancel (its switches save at once). Read-only help pop-ups and the Light/Dark colors step also say Back.

## 0.2.5

What's new:
- Help on the left soft key where that key is free, or as a Menu item when Menu is already in use. Home Menu > Help opens a full Help page. Short notes stay in English in the English UI, and heimish in the Hebrew UI.
- Settings: chevrons on rows that open a submenu, Light/Dark color swatches, and titled color lists. A thin line sits under titled pop-up headings.
- Scroll cues on long lists sit on a reserved band, so the arrow is never on top of the text.
- The resume pop-up is now titled "Continue?" / "להמשיך?", shows the section you stopped in, and puts Help on the left soft key.
- Reminder time-picker headings use regular English casing (for example "Before sof zman Krias Shema").

## 0.2.4

What's new:
- Lists now fill down to the soft-key bar, with no empty strip. A last row may peek under the bar.
- The "Press again to exit" hint floats over the list and no longer shrinks it.
- Settings and pop-up pickers no longer show a sliver of the next card when scrolling.

## 0.2.3

What's new:
- Fixed: after you scrolled the home list (and other lists of the same kind), a growing blank area hid the cards at the bottom.
- Remember my place: if you leave a tefillah in the middle, the app can ask whether to continue where you were or start from the top (same tefillah, same day, within 30 minutes, and not yet the next zman).
- Optional zman reminders for Krias Shema, Mincha, Sefiras HaOmer, and Kiddush Levana, each with its own switch (off by default) and a time you choose. They still fire after a reboot.
- Auto-scroll in a tefillah, from the menu. OK pauses or resumes, 4 and 6 change the speed, and Up or Down stops it.
- Yahrzeits by Hebrew date, with name, father's name, relation, beis olam, notes, and whether you say Kaddish. Reminders the evening before and in the morning, each of which you can turn off. The list and notifications use the "X ben Y" form when a father's name is set.

## 0.2.2

What's new:
- Nusach Ari weekday tefillos (Siddur Chabad, Hebrew Wikisource).
- A Shema al Hamitah card, and the night Now card opens it when it is time.
- You can choose which home cards to show and the order they appear.
- City search, and Use my location (optional) to snap to the nearest city.
- Hide the small print, if you want the instructions tucked away.
- Three tefillah fonts: Frank Ruhl Libre, Vilna Sofer, and David Libre.
- A Sefiras HaOmer card, including Nusach Ari, with only today's count open.
- A Kiddush Levana card for Ashkenaz, Sefard, and Edot HaMizrach, at any hour on a day in the monthly window.
- Hallel in Shacharis for Ashkenaz, Sefard, and Edot HaMizrach, with whole and half as each siddur has it.
- Long names that do not fit now scroll even when the row is not focused, including in the contents list and the split layout.
- Press Back again to leave the app.
- Home lists put the English name on the left and the Hebrew on the right. The Now card shows the Hebrew on top.

Not in this build:
- Nusach Ari does not yet have Kiddush Levana or Hallel (those pages in Siddur Torah Ohr 1940 on Wikisource are not finished).


## 0.2.1

What's new:
- Pressing the same key again closes a pop-up. OK on the choice that is already picked just closes it.
- Text that is too long for its line now scrolls so you can read all of it, for example on the Now card.
- Themes are now in two groups, Light and Dark, with clearer names: White, Cream, Green, Sky blue, Purple, Peach, Black, Dark green, Black and gold, Brown.
- Fixed: in the Theme list, the dot for the chosen theme looked faded.

## 0.2.0

What's new:
- A new Settings screen, with rounded cards and pop-ups.
- Ten color themes. Your old theme carries over.
- A new app icon.
- Clearer fonts in Settings (Inter and Heebo).
- Holding Up or Down in a tefillah now scrolls smoothly, with no jumping.
- Settings and long lists, like the city list, open and scroll faster.
- Tefillos open faster.
- All pop-ups now look and work the same way. The right soft key reads Cancel while one is open.
- The menu languages are now English and Hebrew. If you used Yiddish, the app switches to Hebrew.
- Fixed: pressing OK twice quickly in a menu could do the same thing twice (for example, add the same bookmark twice).
- Fixed: a few rare crashes.

## 0.1.0

- First release.
