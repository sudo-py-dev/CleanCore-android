# CleanCore for Android: plan

One sentence: it finds everything on a phone that can go, and frees that space without a reset and without losing a file somebody needs.
**Must work perfectly:** one scan that finds more kinds of junk than other cleaners, and never deletes the wrong file.
**Will not do:** speed up memory, stop apps, show ads, delete anything by itself, send any file or file name away, tick a guess of the AI.

## One use, from start to end

You open CleanCore and see your storage as a planet cut open, and "17 GB free". You press **Find junk**. The rocks in its orbit turn orange while junk is found. The result says "14.2 GB to free": as rocks in space, one for each type: videos, photos, junk, apps. The bigger the rock, the more space. You press **Videos**: the rock breaks into its files, sorted by the reason why they could go. You tick two and press **Move 2.3 GB to bin**, and the rock comes back smaller. Junk is ticked already, so you press **Clean 5.2 GB**. The rocks burn up, the orbit is clear, and it says how much is free now and how much more comes when the bin is emptied.

## What it finds

| Group | What | Ticked? | Then |
|---|---|---|---|
| App cache | Apps with more than 20 MB of cache | Yes | Gone at once |
| Temp files | Temp files, logs, crash reports, broken downloads, thumbnail caches, leftovers of Windows and Mac, empty folders and files | Yes | Gone at once |
| Old installers | APKs that are installed already in the same or a newer version | Yes | Bin |
| Old installers | APKs of apps that are not installed, or that do not open | No | Bin |
| Old and big | Large files, old downloads, folders unchanged for long, chat media and old chat backups, unpacked ZIPs, trash of other apps | No | Bin |
| Photos, found by AI | Memes, ads, greetings, old screenshots, blurry, similar photos, old papers | No | Bin |
| Same file twice | Every byte is the same. One always stays | No | Bin |
| Videos to make smaller | A button on each video. The saving is an estimate | No | The original goes to the bin |
| Unused apps | Not opened for months. Remove, or archive and keep the data (Android 15 and newer, if the store of that app allows it) | No | Android asks |
| Left by removed apps | Folders of apps that are not installed | No | Bin |

## The types

Every find has one type, which the person sees, and one reason, which sorts it inside the type.

| Type | What is in it |
|---|---|
| Videos, photos, audio, documents | Files with these endings, whichever rule found them |
| Apps | Installers, and what removed apps left |
| Junk | All temp files. Gone at once |
| App cache | Apps with a big cache. Gone at once, by the button in Android's settings |
| Unused apps | Apps not opened for as long as "old" is in Settings. Android asks for each one |
| Other files | ZIPs, old folders, backups, and what has no known ending |

## When this happens, the app does that

| When | Then | Test |
|---|---|---|
| The same photo is in the gallery and in WhatsApp | The gallery copy stays, the WhatsApp copy is suggested. It says that the chat does not open it any more | the gallery copy stays |
| All copies of a file are ticked | Not possible: the last one cannot be ticked | one copy always stays |
| You touch the phone, or a call comes, while cache is cleared | It stops at once. What is cleared stays cleared, and the rest stays ticked | a touch stops the cache |
| You remove CleanCore | The bin stays as a folder in the storage. Nothing is lost, the space stays used. Installed again, it finds the bin | the bin is found again |
| A file changed after the scan | It is skipped, and the result says so | a changed file is not deleted |
| You press **Stop** in the scan | What is found so far is shown | a stopped scan shows its finds |
| You press **Stop** while cleaning | What is done stays done, the rest stays ticked | a stop keeps the rest ticked |
| All files of a type go | The result is back without that rock, and Undo is there | a type that is empty closes |
| One file cannot be deleted | The others go on. It says which, and why, and that file leaves the list | what cannot go leaves the list and its ticks |
| Android does not let a chat file move to the bin | It is copied there, the copy is looked at, and only then the first one goes | a chat video goes to the bin and comes back when Android refuses a new name |
| A file in the bin goes back, and its place is taken | It gets a new name beside it. Nothing is written over | restore writes over nothing |
| Files are in the bin | It says "3 GB more on 6 January", with **Empty now** | the bin says when space comes |
| The bin is emptied by hand | It asks first, and says that it cannot be undone | emptying asks first |
| A folder has a `.nomedia` file or is empty but belongs to an installed app | It is left alone | folders of installed apps stay |
| A photo is only a guess of the AI | It is listed, and never ticked | photos of the AI come later, are not ticked, and stay out of folders that were left out |
| The AI finds more while photos are open | Its circle appears, and the open photos stay where they are | when the AI finds more the open photos stay |
| Chosen photos are under another circle | That circle shows a check and how many | a circle says how many are chosen in it |
| The AI is done, has no old photos, or breaks | One line says which, on the result and at the end of a cleaning | without the AI the rest is still there |
| You remove an app or a file somewhere else | It leaves the list when you come back | what somebody else removed leaves the list and its tick |
| The phone refuses to remove an app | Android asks once more, as its settings do. Still there: it says so | when Android refuses, it asks once more as the settings do |
| Several photos of one moment look alike | The sharpest stays, the others are suggested | of nearly equal photos the sharpest stays |
| It is not sure whose folder it is | Listed as "not sure", never ticked | an unknown folder is never ticked |
| No access to all files | One button that opens the right switch. Unused apps still works | no access explains itself |
| Accessibility is off, or blocked by Advanced Protection | All else works. The cache says why, and offers Shizuku or opens the biggest apps for you to clear by hand | without accessibility the rest works |
| Android blocks Accessibility for apps from outside a store | The steps for "Allow restricted settings" are shown | restricted settings are explained |
| Settings of this phone brand look different | It presses nothing it does not know, and says which apps are left | an unknown page is not pressed |
| Shizuku is not there, or stops | The hidden folders are left out, and it says so | no Shizuku is no error |
| A video is made smaller | It is checked before the original goes to the bin. Bad, or not at least 20% smaller: the original stays | a bad video keeps the original |
| Too little space to make a video smaller | It says how much is needed, before it starts | space is checked first |
| You leave the app or lock the phone while it scans | It goes on. A note shows how far it is, with Stop. At the end one note says how much could go, and a press opens the app. Without the right to send notes the scan goes on too | the end is told once, right when it comes |
| The weekly scan finds something | One note with the size. It deletes nothing | the weekly scan deletes nothing |
| New junk rules come from GitHub | They can only suggest. They can never tick, and never touch protected folders | new rules cannot tick |
| No internet | Everything works with the rules inside the app | offline finds the same |
| CleanCore crashes | A calm screen with the report: Open again, Copy, Report on GitHub | the report has no file names |

**Never offered, by any rule:** the newest chat backup, camera photos as "temp", files changed today, keys and password databases, folders of installed apps except their cache, and CleanCore's own bin.

## Screens

| Screen | What is on it | Main button |
|---|---|---|
| Storage | The planet, free space, what each color is. The bin is a button above the main one, so it is always in sight | Find junk |
| Scan | The orange rocks, how much, what it looks at now | Stop |
| Result | The total, and a rock for each type. An orange ring is the part that Clean takes | Clean 5.2 GB |
| One type | Its files by reason, each reason with its size, one line and Select all. Photos and videos as pictures, with one circle for each reason above them and only the open one below, the rest as a list. Preview | Move 2.3 GB to bin |
| Unused apps | One of the types: last opened, size, archive or remove | Delete 2.1 GB |
| Bin | Choose files, then Restore and Delete side by side | Restore |
| Settings and About | Access, cache limit, ages, folders to leave alone, weekly scan, rules, look, language, updates, privacy | none |

## What is saved

| Thing | What it holds | Until when | Leaves the phone? |
|---|---|---|---|
| Bin | Moved files and where they were | 7 days | No |
| Memory of the scan | Names, sizes, fingerprints and what the AI said | The app is removed | No, and never in a backup |
| Folders to leave alone, settings | What you chose | The app is removed | Only in Android's own backup |
| Rules | Newer ones from GitHub. A new model comes with an update of the app | The next ones | It asks GitHub, and sends nothing about you |

## Look

From: look D1, "Planet", chosen by the user from nine drawings (`docs/design/planet.png`). Refused: tiles, a bin, a shelf (not creative enough), and anything that looks like a game for kids.
Style: serious and calm, like a picture from a space telescope. Real light, thin lines, one orange. No cartoon outlines, no faces, no toys.
Its own thing: **the planet with its core.** It fills half of the first screen. It is cut open, and each layer is a part of the storage in its true size: system is the core, then apps, photos and videos, other files. Tap a layer: it lights up, and the others step back. The rocks in orbit are junk: grey before the scan, orange when found. Clean: they burn up like shooting stars, and the orbit is clear. Drag: the planet turns a little.
On the result: **rocks,** chosen by the user from three films (refused: moons on a curve, layers of the planet). The area of a rock is its size. A pressed one breaks, the others fly away, and its files spring out of it. Chosen files fly into the button. Back: the rock returns in its new size and the total counts down. With big text they are rows, and with motion turned off nothing flies.
Rocks: videos `#F0803F`, photos `#D9A441`, audio `#8F83B5`, documents `#6E9DB5`, apps `#C0594B`, junk `#8796A5`, other files `#7F9A72`, app cache `#5CA39B`, unused apps `#B57F9E`. The same in light and dark.
Learned from: Flighty (the one key fact in front, https://developer.apple.com/news/?id=970ncww4), Copilot Money (numbers with shape and color, https://blakecrosley.com/guides/design/copilot-money), and Files by Google (size, look, delete, and never a false big number, https://chromeunboxed.com/files-by-google-clean-purge-android).
Icon: the planet with its core, a ring and one orange piece of junk (`docs/design/icon.svg`). In small sizes the ring is thicker.
Letters: Heebo, for English and Hebrew. Digits of one width.

| Color | Light | Dark |
|---|---|---|
| Background | `#EEF1F4` | `#080D13` |
| Card | `#FFFFFF` | `#121A23` |
| Text | `#10171F` | `#EAEFF4` |
| Second text | `#56626F` | `#94A2B1` |
| Main, text on it | `#B5410C`, `#FFFFFF` | `#FF9259`, `#2D1000` |
| Junk | `#D9541A` | `#FF9259` |
| Lines | `#DDE3E9` | `#24303C` |
| System, apps, photos, other | `#FF9A52`, `#DB5F2C`, `#9C3F28`, `#5E3431` | `#FFA562`, `#E0622D`, `#9A3D26`, `#6B3D3D` |
| Planet, light to dark | `#8FA5B5`, `#4F6778`, `#22323F` | `#8198AA`, `#3C5364`, `#0F1A23` |

## Setup

Privacy: Balanced. Finished: Strict. How much: Normal. Look and motion: Special. I decide alone: Normal. Price: free.

## Decided

- Name CleanCore. GitHub only. Public, MIT. English and Hebrew
- Updates inside the app. Shizuku as an extra, never needed
- The update is a small card (look C), Settings and About as drawn
- Temp junk is gone at once, a person's own files wait 7 days
- AI learns old papers first
- What was found is sorted by type and then by reason, after the first test app

## Decided for you

- Id `com.cleancore.app`. Repository `CleanCore-android`, because `CleanCore` is the PC app
- Android 11 and newer: older ones give access to files in another way, which would double the most dangerous code
- The junk model, bin and copy search start from WAKit. No code or lists from SD Maid, because its GPL license would then count for CleanCore too
- Old papers: a small model looks at the photo. It does not read the words: that needs a big library for each language, and the photo alone was good enough when it was measured
- **Ways looked at:** a general language model on the phone (big download, slow, invents reasons); only fixed rules (misses photos); **fixed rules for files and a small model for pictures (chosen)**

## Known limits

- Android tells the size of apps only with usage access. Without it, apps and system are one layer
- The result of a scan is gone when Android closes the app. The next scan is quick, because it remembers what it read
- Some phones, such as Xiaomi, may still stop a scan in the background to save battery
- Without Shizuku, Android 13 and newer hide `Android/data` and `Android/obb` of other apps
- Android does not say when a file was last opened. "Old" is when it was last changed
- Clearing cache presses buttons in Android's settings, which differ by brand. Each brand must be tried on a real phone
- When two apps in a row did not let their cache go, CleanCore does not open the others. It says which are left
- A smaller video has no HDR and no more than Full HD. Where it was filmed may be lost
- The AI for papers finds about half of the receipts. More would mean more mistakes
- The AI guesses, and will be wrong sometimes. In WAKit about 1 of 100 ordinary photos was listed by mistake
- The bin is a normal folder: other apps with access to all files can see it

## Versions

| Version | What | Done when |
|---|---|---|
| 0.0.1 | The planet, the scan for temp files, installers, copies, leftovers, old and big, and the bin | It cleans a real phone, and nothing needed is gone |
| 0.0.2 | App cache through Accessibility, and Shizuku | It works on the user's phone |
| 0.0.3 | Photos found by AI, and similar photos | Mistakes are measured |
| 0.0.4 | Unused apps, smaller videos, weekly scan | Each works on the phone |
| 0.0.5 | Old papers, new rules from GitHub, updates in the app | Mistakes are measured |
| 0.0.6 | Repairs after the test on a phone | Each works on the phone |
| 0.0.7 | Circles above photos and videos | Each works on the phone |
| 0.1.0 | For everybody | All checks pass |
| 0.1.1 | The photo list does not end the app any more. The scan goes on in the background, with a note. Progress moves smoothly | It ends while another app is open |
