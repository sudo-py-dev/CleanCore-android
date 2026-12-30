# CleanCore for Android: plan

One sentence: it finds everything on a phone that can go, and frees that space without a reset and without losing a file somebody needs.
**Must work perfectly:** one scan that finds more kinds of junk than other cleaners, and never deletes the wrong file.
**Will not do:** speed up memory, stop apps, show ads, delete anything by itself, send any file or file name away, tick a guess of the AI.

## One use, from start to end

You open CleanCore and see your storage as tiles, and "17 GB free". You press **Find junk**. Junk comes loose from its tile while it is found. The result says "14.2 GB to free": 5.2 GB is safe and ticked, 9.0 GB is for you to check. You open **Photos, found by AI**, tick three and press **Move 3 to bin**. You go back and press **Clean 5.2 GB**. The loose tiles fall away, the free tile grows, and it says how much is free now and how much more comes when the bin is emptied.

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
| Videos to make smaller | Big videos. The saving is an estimate | No | The original goes to the bin |
| Unused apps | Not opened for months. Remove, or archive and keep the data (Android 15 and newer, if the store of that app allows it) | No | Android asks |
| Left by removed apps | Folders of apps that are not installed | No | Bin |

## When this happens, the app does that

| When | Then | Test |
|---|---|---|
| The same photo is in the gallery and in WhatsApp | The gallery copy stays, the WhatsApp copy is suggested. It says that the chat does not open it any more | the gallery copy stays |
| All copies of a file are ticked | Not possible: the last one cannot be ticked | one copy always stays |
| You touch the phone, or a call comes, while cache is cleared | It stops at once. What is cleared stays cleared, and **Continue** goes on | a touch stops the cache |
| You remove CleanCore | The bin stays as a folder in the storage. Nothing is lost, the space stays used. Installed again, it finds the bin | the bin is found again |
| A file changed after the scan | It is skipped, and the result says so | a changed file is not deleted |
| You press **Stop** in the scan | What is found so far is shown | a stopped scan shows its finds |
| You press **Stop** while cleaning | What is done stays done, the rest stays ticked | a stop keeps the rest ticked |
| One file cannot be deleted | The others go on. At the end it says which, and why | one failure does not stop the rest |
| A file in the bin goes back, and its place is taken | It gets a new name beside it. Nothing is written over | restore writes over nothing |
| Files are in the bin | It says "3 GB more on 6 January", with **Empty now** | the bin says when space comes |
| The bin is emptied by hand | It asks first, and says that it cannot be undone | emptying asks first |
| A folder has a `.nomedia` file or is empty but belongs to an installed app | It is left alone | folders of installed apps stay |
| It is not sure whose folder it is | Listed as "not sure", never ticked | an unknown folder is never ticked |
| No access to all files | One button that opens the right switch. Unused apps still works | no access explains itself |
| Accessibility is off, or blocked by Advanced Protection | All else works. The cache says why, and offers Shizuku or opens the biggest apps for you to clear by hand | without accessibility the rest works |
| Android blocks Accessibility for apps from outside a store | The steps for "Allow restricted settings" are shown | restricted settings are explained |
| Settings of this phone brand look different | It presses nothing it does not know, and says which apps are left | an unknown page is not pressed |
| Shizuku is not there, or stops | The hidden folders are left out, and it says so | no Shizuku is no error |
| A video is made smaller | It is checked before the original goes to the bin. Bad, or not at least 20% smaller: the original stays | a bad video keeps the original |
| Too little space to make a video smaller | It says how much is needed, before it starts | space is checked first |
| The weekly scan finds something | One note with the size. It deletes nothing | the weekly scan deletes nothing |
| New junk rules come from GitHub | They can only suggest. They can never tick, and never touch protected folders | new rules cannot tick |
| No internet | Everything works with the rules inside the app | offline finds the same |
| CleanCore crashes | A calm screen with the report: Open again, Copy, Report on GitHub | the report has no file names |

**Never offered, by any rule:** the newest chat backup, camera photos as "temp", files changed today, keys and password databases, folders of installed apps except their cache, and CleanCore's own bin.

## Screens

| Screen | What is on it | Main button |
|---|---|---|
| Storage | The tiles, free space, bin, weekly scan | Find junk |
| Scan | Loose tiles, how much, what it looks at now | Stop |
| Result | Safe, and You check | Clean 5.2 GB |
| One group | Files or photos with size, age and why. Preview | Move to bin |
| Unused apps | Last opened, size, archive or remove | Remove |
| Bin | Choose files, then Restore and Delete side by side | Restore |
| Settings and About | Access, cache limit, ages, folders to leave alone, weekly scan, rules, look, language, updates, privacy | none |

## What is saved

| Thing | What it holds | Until when | Leaves the phone? |
|---|---|---|---|
| Bin | Moved files and where they were | 7 days | No |
| Memory of the scan | Names, sizes, fingerprints and what the AI said | The app is removed | No, and never in a backup |
| Folders to leave alone, settings | What you chose | The app is removed | Only in Android's own backup |
| Rules and models | Newer ones from GitHub | The next ones | It asks GitHub, and sends nothing about you |

## Look

From: the logo of CleanCore for the PC, and the user's usual style (cobalt blue, light background, white rounded cards). Chosen from pictures in the next step.
Its own thing: **the loose tiles.** The storage fills half of the screen, each tile as big as its part. Junk comes loose while it is found. Tap a tile: its files. Clean: the loose ones fall away, and the free tile grows.

## Setup

Privacy: Balanced. Finished: Strict. How much: Normal. Look and motion: Special. I decide alone: Normal. Price: free.

## Decided

- Name CleanCore. GitHub only. Public, MIT. English and Hebrew
- Updates inside the app. Shizuku as an extra, never needed
- Temp junk is gone at once, a person's own files wait 7 days
- AI learns old papers first

## Decided for you

- Id `com.cleancore.app`. Repository `CleanCore-android`, because `CleanCore` is the PC app
- Android 11 and newer: older ones give access to files in another way, which would double the most dangerous code
- The junk model, bin and copy search start from WAKit. No code or lists from SD Maid, because its GPL license would then count for CleanCore too
- Old papers: read the words on the phone, and a small model decides. Which one is measured before it goes in
- **Ways looked at:** a general language model on the phone (big download, slow, invents reasons); only fixed rules (misses photos); **fixed rules for files and a small model for pictures (chosen)**

## Known limits

- Without Shizuku, Android 13 and newer hide `Android/data` and `Android/obb` of other apps
- Android does not say when a file was last opened. "Old" is when it was last changed
- Clearing cache presses buttons in Android's settings, which differ by brand. Each brand must be tried on a real phone
- The AI guesses, and will be wrong sometimes. In WAKit about 1 of 100 ordinary photos was listed by mistake
- The bin is a normal folder: other apps with access to all files can see it

## Versions

| Version | What | Done when |
|---|---|---|
| 0.0.1 | Tiles, the scan for temp files, installers, copies, leftovers, old and big, and the bin | It cleans a real phone, and nothing needed is gone |
| 0.0.2 | App cache through Accessibility, and Shizuku | It works on the user's phone |
| 0.0.3 | Photos found by AI, and similar photos | Mistakes are measured |
| 0.0.4 | Unused apps, smaller videos, weekly scan | Each works on the phone |
| 0.0.5 | Old papers, new rules from GitHub, updates in the app | Mistakes are measured |
| 0.1.0 | For everybody | All checks pass |
