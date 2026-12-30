# CleanCore for Android

A cleaner that finds what can go, and keeps what is needed. What it does, and what comes in which version, is in `PLAN.md`. Change the plan first, then the code.

## Commands

```bash
./gradlew ktlintFormat                                   # style
./gradlew testDebugUnitTest --tests '*ScannerTest*'
./gradlew testDebugUnitTest --tests '*PicturesTest*' -Plooks=LIGHT,SMALL_BIG_TEXT   # pictures in build/pictures
./gradlew ktlintCheck testDebugUnitTest lintRelease assembleRelease assemblePreview
```

`assemblePreview` makes the test app: the small code of the release, its own id, and the public key `test.p12`. Never sign a release with that key.

## Tree

```
app/src/main/kotlin/
  CleanCoreApp              what lives as long as the app
  AppRoot, Connected        connects the screens with the app and Android. Screens: which one is on top
  scan/                     Walk reads the storage once, then each Finder takes what it knows. Guard has the last word.
                            Group is who found it, Kind the type that a person sees, Why the reason
  clean/                    Cleaner deletes or moves, Cleanup is the state from scan to end
  bin/                      Bin is the folder, BinKeeper its state, BinJob the daily look
  result/                   the result, and one type with its files. Flight is how files come and go
  rocks/                    Packing (where each rock is), RockPicture (its stone), Rocks, RockMemory (between two screens)
  cache/                    Steps finds the way to "Clear cache" and presses only words it knows. CacheService does it, Veil is its cover
  apps/                     size, cache and last use of apps, and Remover, which lets Android ask
  photos/                   PhotoLook goes through the photos after the scan. Eye asks the models, Similar finds one moment
  shrink/                   Shrinker makes a video smaller: read, make, check, then change places. Media3Maker does the work
  update/                   Updates asks GitHub, UpdateInstaller gives the file to Android, UpdateCard shows it. RuleBook brings new rules
  weekly/                   the look once a week, and its note
  shizuku/                  Helper runs in a process that Shizuku starts. Everything works without it
  storage/                  the first screen (Used: the parts of the storage)
  planet/                   Shape (where things are), Surface (the ground), Drawing, Planet
  access/  settings/        what the person allowed, and what they chose
  crash/                    the screen after a crash, in a process of its own
  ui/                       parts used by two screens or more, and theme/
```

`training/papers` is how the model for old papers was taught and measured.

## Rules

- Finders only read. Only `Cleaner` and `Bin` change files.
- A new rule for junk gets two tests in `ScannerTest` or `CopiesTest`: what it finds, and what looks like it and stays.
- Only temp files go without the bin. A rule there must be sure that no person made the file.
- Every finding goes through `Guard`. What it protects is never offered, whoever found it.
- In Android's settings press only what `Words` names, and never "Clear all data". A new brand gets a test in `StepsTest`.
- `app/src/main/assets/rules.json` is in the app, and every app reads it from `main` once a week: what is pushed there counts at once. `Rules` leaves out a rule that names a folder of every phone. `RuleBookTest` has to pass first.
- What the AI says is never ticked. A new model gets a new `KEY` in `PhotoLook`, its measured mistakes in the README, and its SHA-256 in `NOTICE.md`.
- `Cleaner` looks at each file again right before it goes.
- No code or lists from SD Maid: its license is GPL, and ours is MIT.
- Sizes, colors and times are in `ui/theme`. Texts are in `strings.xml`, in English and Hebrew, in the same commit.
- `val`, not `var`. No `!!`. An exception has a `// why:` note.
- Files under 200 lines. No duplicate and no dead code.
- As few permissions as possible. Each one has its reason in the README.
- Never write the name of a file into a log or a crash report.
- To add a language: one word in `languages` in `app/build.gradle.kts`, then translate `values/strings.xml`.
