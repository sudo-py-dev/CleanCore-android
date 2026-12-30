<p align="center"><img src="docs/icon.svg" width="88" alt="CleanCore icon"></p>

<h1 align="center">CleanCore for Android</h1>

<p align="center"><b>Finds what can go on your phone, and keeps what you need.</b></p>

<p align="center">Free, no ads, no account · Android 11 and newer · English and Hebrew</p>

<p align="center">
  <a href="https://github.com/sudo-py-dev/CleanCore-android/actions/workflows/ci.yml"><img src="https://github.com/sudo-py-dev/CleanCore-android/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT license"></a>
</p>

<p align="center">
  <img src="docs/screenshots/storage.png" width="240" alt="Your storage as a planet that is cut open">
  <img src="docs/screenshots/result.png" width="240" alt="What was found as rocks, one for each type">
  <img src="docs/screenshots/videos.png" width="240" alt="Videos in dark mode, sorted by reason">
</p>

<p align="center"><sub>The real screens with made-up files, drawn by a test and not on a phone.</sub></p>

<p align="center"><a href="https://github.com/sudo-py-dev/CleanCore-android/releases/latest/download/CleanCore.apk"><b>Download CleanCore.apk</b></a> · <a href="https://sudopydev.vercel.app/tool/cleancore">Website</a></p>

Open the file on your phone. Android asks once if your browser may install apps: allow it, and press Install. New versions come inside the app.

<details>
<summary>Check that the file is real</summary>

Run `apksigner verify --print-certs CleanCore.apk`. The SHA-256 of the certificate is always:

`4293a4b1cf791935d4bbf0c0aa535b3f9a3118707795d4c94d852b9e3af6cc47`

</details>

## What it finds

You see it sorted by type: videos, photos, audio, documents, apps, unused apps, app cache, junk and other files. Each type is a rock, and the bigger the rock, the more space you get. Inside, the files are sorted by the reason why they could go. Photos and videos have one circle for each reason, and what the AI found comes first.

| Reason | What | Ticked for you? | Then |
|---|---|---|---|
| Junk | Broken downloads, logs, crash reports, small preview pictures, leftovers of computers, empty folders | Yes | Gone at once |
| Installers of apps you have | In this version or a newer one | Yes | Bin |
| Other installers | Of apps that you do not have, or broken ones | No | Bin |
| Big or old | Big files, old downloads, old chat media and backups, unpacked ZIPs, the trash of other apps | No | Bin |
| Same file twice | Every byte is the same. One always stays | No | Bin |
| Known junk folders | Folders where phones and apps leave files that nobody opens | No | Bin |
| Left by removed apps | Folders of apps that are gone | No | Bin |
| Photos, found by the AI | Memes, ads and greetings, old screenshots, old papers such as receipts and notes, blurry photos, and nearly the same photo taken at one moment | No | Bin |
| App cache | Apps with more than 20 MB of it. Your data in the app stays | Yes, when the switch for it is on | Gone at once |
| Unused apps | Not opened for months. Android 15 and newer can also keep the data | No | Android asks |

## How it keeps your files safe

- **Your own files wait 7 days in the bin.** You can bring them back. Restoring never writes over another file.
- **Never offered:** keys and password files, the newest chat backup, and what was changed in the last day. Folders of installed apps are left alone, except for old chat media and copies, which you check yourself.
- **It looks again right before each file.** Was it changed since the scan? Then it stays.
- **A copy goes only while the other one is still there.**
- **Folders to leave alone:** choose them in Settings, and CleanCore never looks in them.

"Old" means not changed for 6 months. Android does not say when a file was last opened. In Settings you choose 3, 6, 12 or 24 months.

## Smaller videos

Open a big video and press **Make smaller**. It says first how much that would save. The new video is checked, and only when it is whole and at least 20% smaller does it take the place of the original, which waits in the bin for 7 days. Videos in 4K become Full HD, and HDR colors become ordinary ones.

## The AI

Two small models look at photos older than a month, on your phone and only there. They can be wrong, so they only suggest, and never tick anything. Each photo is looked at once. On photos that they were not taught with:

- **Memes and screenshots:** about 1 of 100 ordinary photos was called junk.
- **Old papers:** 1 of 3,600 ordinary photos was called a paper. It finds 42 of 54 documents, but only 16 of 32 receipts and tickets, because it speaks only when it is quite sure. 1 of 39 passports, identity cards and diplomas was called a paper too, so look before you choose. [How it was taught](training/papers).

## Privacy

Everything happens on your phone. No file, no photo and no name of a file leaves it. There are no ads and no tracking. CleanCore asks only GitHub, and only for two things: once a day if there is a new version, and once a week for new junk rules. It sends nothing about you, and in Settings you can turn it off. After a crash you see a report without names of files, and nothing is sent until you send it.

| Permission | Why |
|---|---|
| All files | To find junk anywhere, and to move it to the bin |
| List of apps | To know which folders belong to an app that is still here |
| Usage access, only when you turn it on | To show how big the apps and their caches are, and which you do not open |
| Accessibility, only when you turn it on | To press “Clear cache” in Android's settings. It sees only those pages, and works only while you clean |
| Notifications, only if you allow it | How far a scan is, and what it found. Once a week how much could go, only when you turn that on. It deletes nothing |
| Work in the background, and keep the phone awake | Only while a scan that you started runs, so it goes on when you leave the app |
| Internet | To ask GitHub for a new version and new junk rules, and to download an update |
| Install its own updates | Only when you press Update. Android asks you, and takes only a file with the same key |
| Ask to remove apps | For unused apps that you choose. Android asks you each time |
| [Shizuku](https://shizuku.rikka.app), an extra | Clears the cache without opening pages, and finds hidden folders of removed apps |
| Start with the phone | The bin lets files go after 7 days, and the weekly look goes on |

The bin is the folder `.CleanCore` in your storage. It stays when you remove the app, so nothing is lost. Other apps with access to all files can see it.

## For developers

Java 21 and the Android SDK. Run `scripts/init.sh`, then read [AGENTS.md](AGENTS.md).

## License

[MIT](LICENSE), and [what CleanCore is made with](NOTICE.md).
