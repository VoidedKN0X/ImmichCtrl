# ImmichCtrl

**Your Immich photo library and backup, in a native Android app.**

[![Latest release](https://img.shields.io/github/v/release/VoidedKN0X/ImmichCtrl?label=download)](https://github.com/VoidedKN0X/ImmichCtrl/releases/latest) ![Android 15+](https://img.shields.io/badge/Android-15%2B-3DDC84?logo=android&logoColor=white) [![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE) ![Telemetry-free](https://img.shields.io/badge/telemetry-none-brightgreen) [![Sponsor](https://img.shields.io/badge/sponsor-GitHub-ea4aaa?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/VoidedKN0X)

ImmichCtrl is an Android app for self-hosted [Immich](https://immich.app/) photo servers. Browse your timeline, back up your phone, edit and organise your photos, and keep albums for offline viewing. Works with Immich 2.x, 3.x and 4.x.

Part of the [Ctrl series](#the-ctrl-series) by VKNXWorks.

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/VoidedKN0X/ImmichCtrl"><img src=".github/assets/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a> <a href="https://voidedkn0x.github.io/CtrlF-Droid/"><img src=".github/assets/badge_ctrlf-droid.png" alt="Get it from our F-Droid repo" height="80"></a>

## Screenshots

<p>
<img src=".github/assets/screenshots/1-photos.png" width="200" alt="Photos">
<img src=".github/assets/screenshots/2-photo.png" width="200" alt="Photo">
<img src=".github/assets/screenshots/3-albums.png" width="200" alt="Albums">
<img src=".github/assets/screenshots/4-search.png" width="200" alt="Search">
</p>

## Features

**Photos**
- **Timeline** grouped by day or month that opens instantly even with huge libraries, with a fast-scroll month bubble and pinch for 2 to 7 photos per row
- **Photos on this phone** in the same timeline: ones not backed up yet show a cloud badge, and you can upload just the ones you pick
- **Memories** ("On this day") along the top, played full screen like stories
- **Slideshow** of any album, search or timeline, with timing, shuffle and loop options
- **Live updates**: new uploads, edits and deletions from other devices appear without refreshing
- **Timeline sync** with Immich's sync stream: the timeline is kept on the phone and only changes are downloaded, so it opens instantly; **Reset sync** in Settings starts it over (older servers and API-key sign-ins load month by month)

**Viewer**
- Zoom, videos, live photos, swipe down to close; the actions sit in a floating glass island
- **Editing**: crop, rotate and mirror, saved on the server and undoable
- **Trim videos**: cut out the piece you want without losing quality and save it as a new video in Immich or on the phone; the original stays as it is
- **Copy text from photos** (OCR) and see who's in a photo; tap a face to change who it is
- **Stacks**: browse, choose the cover photo, unstack
- **Change the date, time and location** of one photo or many
- Full details with the photo's owner and, when you switch it on, a mini map
- Share at full size or as a smaller file, share a link with an expiry date, password and download options

**Library**
- **Albums** with sort, search, list or grid view and pinned albums on top (Immich 4 or newer); shared albums with comments, likes and editors
- **Offline albums**: keep an album on the phone and view it without a connection. Each offline album's list (its name and which photos are in it) is encrypted on the phone; the offline photos and videos themselves are ordinary files in the app's private storage
- **Duplicate review**: see the copies Immich found side by side and choose which to keep
- **On this device**: your phone's albums, with what's backed up and what isn't
- Favourites, archive, trash, recently added (by upload date on Immich 3 and newer), videos, tags and folders
- **Locked folder** with PIN or fingerprint; moving a photo there also removes the copy on the phone
- **People** (including people shared with you): name, hide and merge them, one at a time or several at once; **places** and a **map** with date and favourite filters (maps follow your server's map setting, and you can turn them off)
- **Partner sharing**: people who share with you appear at the top of Library; tap one to see only their photos, kept separate from yours
- **Shared links** for albums or picked photos, with an expiry date (1 day to 1 year, or never), an optional password, and switches for downloads, uploads (albums) and photo details; copy, share, change or delete them later under Library > Shared links

**Search**
- **Smart search** ("dog on a beach") plus file name, description and text-in-photo search
- **Kept memories**, and an album on the map (Immich 3 or newer)
- **Similar photos** to the one you're looking at
- **Filters**: people, place, camera, lens, tags, stars, date range, photos or videos, favourites, archived and photos not in any album

**Backup**
- **Automatic backup** of the albums you choose, or everything on the phone, with Wi-Fi-only and charging-only options and no duplicate uploads
- **Backup rules**: 1 to 4 uploads at the same time, videos only on Wi-Fi, skip videos over a size you choose, and only back up what was taken since a date
- **Album sync**: phone albums become matching Immich albums
- **Free up space**: remove photos from the phone once they're safely on the server (they go to the phone's trash first). "Safely" is checked with the server right before anything is offered: only a file the server holds outside its trash, and that hasn't changed on the phone since, can be removed. A file the server refused, or has only in its trash, never counts as backed up
- Picks up where it left off after an interruption, and warns you if battery saving could stop it
- Share photos from any app to upload them, or open them with ImmichCtrl to view them

**Privacy and control**
- **App lock** with its own PIN and optional fingerprint unlock; your login stays encrypted while the app is locked (except the one automatic backup needs)
- **Read-only mode** for handing the phone to a child: just the timeline, nothing can be changed
- **Remove location when sharing**: takes the GPS position out of photos you send to other apps, also photos that are only on this phone. JPEG, PNG and WebP photos are cleaned as they are; HEIC and other photos that can't be edited are sent as a JPEG copy without it (from the server, Immich's preview; for photos only on the phone, a copy made on the phone). Videos keep theirs
- **Show maps** switch: turn off the Map screen and the mini map so no map tiles are loaded. The mini map in a photo's details has its own switch, **Map in photo details**, and is off until you turn it on, because it loads by itself
- **Home network address**: save your server's local address next to the public one and pick which one the app uses (**Use home address** / **Use public address**). It sticks to your choice and never switches by itself
- **Google-free and de-Googled:** no Google Play services, Firebase or other Google services, and the app never contacts Google. It works the same on de-Googled phones (GrapheneOS, CalyxOS, /e/OS, LineageOS without Google apps).
- **Custom headers** (Cloudflare Access, auth proxies) and **client certificates** (mutual TLS)

**Everything else**
- **Admin alerts** (admin accounts only): failed jobs, low disk space, new Immich releases
- Admins can see storage use, manage users and run jobs
- Several servers and accounts; change your profile picture and password
- **Signed-in devices**: see where your account is signed in and sign out one device or all the others
- **API keys**: make, rename and delete keys for other apps and scripts, and choose exactly what each may do
- **Notifications inbox**: your server's messages (failed backups, album invitations, notes from the admin), with mark as read and delete
- Sign in with email and password, a passkey (Immich 4 or newer), OAuth or an API key; tablet and foldable layout
- **Back up and restore settings** to a file you keep: preferences only, never sign-in details or the app lock, and a restore shows what it would change first
- A note when the server's Immich version is older or newer than ImmichCtrl has been tested with
- **Short vibrations** when you switch tabs, flip a switch or type your PIN; a firmer one when you hold a photo and after a wrong PIN. They are Android's own touch feedback, which has its setting in Android
- **English, Dutch, French and German**, following the phone's language (no language setting in the app; Android's own per-app language setting works)

## Requirements

- Android 15 or newer, on a 64-bit ARM phone (nearly every phone from the last several years)
- An Immich server, version 2.x, 3.x or 4.x, or none: **Use without a server** makes ImmichCtrl the gallery for the photos on the phone
- Access to your photos and videos, only if you back up or show this phone's photos in the timeline

## Install

1. Open the [Releases page](https://github.com/VoidedKN0X/ImmichCtrl/releases/latest) on your phone, scroll down to **Assets** and tap the file that ends in `.apk` (for example `ImmichCtrl-v0.6.3.apk`). The "Source code" zip and tar.gz files are not the app.
2. Open it on your phone. Android may ask you to allow installing apps from your browser or file manager.
3. Updates install over the old version. Your settings and login are kept.

**Automatic updates:** on your phone, tap one of the buttons below.

- **Obtainium:** install [Obtainium](https://github.com/ImranR98/Obtainium) first. The button adds ImmichCtrl and installs every new release for you.
- **F-Droid:** adds the [CtrlF-Droid repo](https://voidedkn0x.github.io/CtrlF-Droid/) to F-Droid, Droid-ify or Neo Store, with every Ctrl app and automatic updates.

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/VoidedKN0X/ImmichCtrl"><img src=".github/assets/badge_obtainium.png" alt="Get it on Obtainium" height="80"></a> <a href="https://voidedkn0x.github.io/CtrlF-Droid/"><img src=".github/assets/badge_ctrlf-droid.png" alt="Get it from our F-Droid repo" height="80"></a>

If the Obtainium button doesn't open the app, add `https://github.com/VoidedKN0X/ImmichCtrl` in Obtainium by hand.

## Is it safe to install?

- **Open source.** All of ImmichCtrl's code is in this repo, under the GPL-3.0 licence. Anyone can read it.
- **Built by GitHub, not on a personal computer.** Every release on the Releases page is built by GitHub Actions from the code in this repo, using [the build workflow](.github/workflows/build.yml). The signing key is kept away from the build: one job builds the APK without any secrets, and a separate job that runs no code from this repo signs it and checks the signature against the fingerprint below.
- **Always signed with the same key.** Android refuses to install an update signed with a different key, and the CtrlF-Droid repo only accepts APKs signed with this one. Advanced users can compare the SHA-256 certificate fingerprint with [AppVerifier](https://github.com/soupslurpr/AppVerifier):

  ```
  B0:14:DB:86:AC:B9:84:3B:30:70:27:F9:23:3B:A4:45:89:E2:6D:7C:0A:55:2B:D1:93:A0:96:75:56:AE:C9:23
  ```

**Check a download**

- The APK's SHA-256 checksum is at the bottom of each release's notes. Compare it with `sha256sum ImmichCtrl-vX.Y.Z.apk` (or `Get-FileHash` on Windows).
- Each release also has a signed build provenance attestation. With the [GitHub CLI](https://cli.github.com/), `gh attestation verify ImmichCtrl-vX.Y.Z.apk -R VoidedKN0X/ImmichCtrl` proves the APK was built by this repo's build workflow from the tagged commit, not uploaded by hand.
- The signing-certificate fingerprint above still applies: Android and AppVerifier check it on the phone.

**Permissions**

| Permission | What ImmichCtrl uses it for |
| --- | --- |
| Internet | Talking to your Immich server (and its map provider, when maps are on) |
| Network state | Waiting for a connection, and Wi-Fi-only backup |
| Notifications | Backup and offline album progress, and admin alerts |
| Photos and videos (images, videos, selected photos) | Backing up your phone and showing its photos in the timeline. Only asked for when you use these |
| Photo location | Keeping the place a photo was taken when it's backed up |
| Foreground service (data sync) | Keeping a long backup or offline album download running with a progress notification |
| Wake lock | Letting a backup finish while the screen is off |
| Run at startup | Setting automatic backup up again after the phone restarts (added by Android's WorkManager) |
| Biometrics | Optional fingerprint unlock for the app lock |
| Hide other apps' floating windows | Hide other apps' floating windows over the PIN screen, the lock screen and confirmations, so nothing can be drawn over them to trick a tap |

Android also lists a "dynamic receiver" permission (`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) that AndroidX adds to every app so only ImmichCtrl itself can send it internal broadcasts; it gives the app no access to anything. ImmichCtrl has no location, camera, microphone, contacts or Wi-Fi permissions: maps show where your photos were taken, never where you are.

See [Privacy](#privacy) for what the app sends and to whom.

## Getting started

No server? Tap **Use without a server** on the sign-in screen: ImmichCtrl shows the photos and videos on the phone, and you can sign in to a server later from the cloud button at the top.

1. Enter your Immich server address, e.g. `https://photos.example.com`.
2. Sign in with email and password, a passkey, OAuth, or an API key.
3. To back up your phone, tap your profile picture at the top right, open **Backup**, tick the albums to back up (or choose **Everything on this phone**) and turn on **Back up automatically**.

Your account, backup, **Settings** and sign out are all on that same page behind your profile picture.

## Tips and troubleshooting

- **Passkeys** need Immich 4 or newer with passkeys turned on, an https address with a name (not an IP address), and no custom headers or client certificate: the sign-in happens on your server's own page in your browser. A new passkey is made there too.
- **OAuth** uses the same redirect as Immich's official app, so servers already set up for it work. If both apps are installed, Android may ask which one should finish the sign-in.
- **Plain HTTP** works for a server on your own network or VPN (private addresses: the 192.168, 10, 172.16–31 and 100.64–127 ranges, and this phone itself), and the app warns you first because your password would be sent unencrypted. To an address on the internet ImmichCtrl refuses plain HTTP: it checks the address it really connects to, so a name that points outside your network is refused too. An address you saved before version 0.20.3 keeps working, with a warning each time the app starts. Plain HTTP is only ever used for the server addresses you chose: if your server redirects somewhere else over plain HTTP, ImmichCtrl refuses. A redirect that would re-send your password or an upload to another server is refused too.
- **Server behind Cloudflare Access or another proxy?** Tap **Advanced: custom headers** on the sign-in screen and add the headers there. You can change them later in **Settings → Networking**.
- **Home network address:** add it in **Settings → Networking**, then pick **Use home address** under **Address in use**. The app stays on the address you picked, even away from home, so pick **Use public address** before you leave (also on your profile page, or from the button on a "Couldn't load this" error). After updating from 0.2.x, the app starts on the public address.
- **Client certificates** are in **Settings → Networking** too. Install the certificate in Android's settings first (Security → Encryption & credentials), then pick it in the app.
- **Casting isn't supported.**
- **Backup stops in the background?** Open **Backup** and follow the battery warning to let ImmichCtrl run without restrictions.
- **Read-only mode** is in **Settings → Privacy and security**, or long-press your profile picture on the Photos tab. To leave it, long-press the picture again and unlock with your phone's fingerprint, face or screen lock (if the phone has one).
- **Duplicate review** needs Immich's duplicate detection, which needs smart search (machine learning) on the server.
- See [CHANGELOG.md](CHANGELOG.md) for what changed in each version.

## App lock

Turn it on under **Settings > Privacy and security > App lock (tap your profile picture, then Settings)**. It's off until you turn it on.

- **Its own app PIN** of at least 6 digits, separate from your phone's screen lock. Very obvious PINs such as 111111 or 123456 are refused.
- **Unlock with fingerprint** (optional) only accepts strong biometrics, such as the fingerprint sensor, checked by the phone's secure hardware. Face unlock that only uses the camera isn't accepted. The PIN is still needed after the phone restarts and at least every 72 hours, and adding a new fingerprint to the phone turns fingerprint unlock off until you turn it on again.
- **Your logins are encrypted with the PIN while ImmichCtrl is locked.** The key only exists in memory while the app is unlocked and is wiped the moment it locks. The PIN itself is never stored: it's stretched with 600,000 rounds of PBKDF2 and mixed with a key held in the phone's secure hardware, so a copy of the app's files isn't enough to guess it on a computer.
- **Wrong PINs:** after 5 tries you wait 30 seconds, doubling up to 15 minutes. Restarting the app or the phone, or changing the clock, doesn't skip the wait.
- **Lock again:** as soon as you leave the app (the default), after 1, 5 or 15 minutes or 1 hour away, or only when the app restarts. Sharing, photo pickers, editing in another app, the map app and Android's confirmations don't count as leaving, unless you stay away for more than 5 minutes.
- **Change app PIN** asks for your current PIN first, and turning the app lock off asks for the PIN too.
- **Forgot your PIN?** It can't be recovered, because it encrypts your login. The lock screen offers to sign out of every account and remove ImmichCtrl's offline albums, cached photos and backup history from this phone, after you confirm with your phone's own screen lock (PIN, pattern, password or fingerprint), so someone holding your unlocked phone can't simply reset it. On a phone without a screen lock the reset needs no confirmation. Your photos on the Immich server and on this phone stay.
- **With the app lock on**, the recent-apps screen always shows a blank card.
- **Backups keep working while locked**: while automatic backup (or admin alerts on an admin account) is on, that account's login stays usable in the background, encrypted with the Android Keystore as without the app lock. Every other login stays sealed with your PIN.
- **Nothing can be drawn over the lock screen or PIN pad.** While the lock screen, a PIN screen or a confirmation (delete, sign out, use HTTP, upload photos another app shared) is showing, other apps' floating windows such as chat heads are hidden, so they can't cover a button to trick you into tapping it. Apps that aren't real accessibility tools also can't read the lock and PIN screens; screen readers such as TalkBack still work. Floating windows show again as soon as those screens close, and the photo viewer and video player are never affected.

**Hide in screenshots** and **Hide in recent apps** are in the same section, work without the app lock too, and are both off by default. The first keeps ImmichCtrl out of screenshots and screen recordings; the second shows a blank card in the recent-apps view instead of the app. Sign-in, Networking (custom headers often hold proxy secrets), the locked folder, the lock screen and the PIN screens are always kept out of screenshots, whatever the switches say.

Updating from a version before 0.3.9 with the old app lock (your phone's screen lock): unlock once the old way, then choose an app PIN. This step can't be skipped.

## Privacy

**Telemetry-free.** ImmichCtrl has no analytics, crash reporting, usage stats or tracking of any kind. It only talks to your own Immich server, and to the map server it names (`tiles.immich.cloud` if it names none) when maps are on. The video player hands no playback diagnostics to Android's media diagnostics service.

### Other servers the app talks to

Apart from your own Immich server, ImmichCtrl only contacts:

- **Your server's map provider**, for the mini map in a photo's details and the Map screen: Immich's tile server (`tiles.immich.cloud`) unless your admin chose another map style. It sees your IP address and the area shown. Maps only load when the map is turned on in your server's settings, and you can turn them off in **Settings > Privacy and security > Show maps**. The mini map only loads with **Map in photo details** on (off by default); the Map screen loads when you open it. Map styles, tiles and fonts are only ever loaded over https.

Nothing else: no ads, no analytics.

## Security

Found a security problem? Please don't open a public issue: [report it privately](https://github.com/VoidedKN0X/ImmichCtrl/security/advisories/new). [SECURITY.md](SECURITY.md) says what counts, which versions get fixes and how releases are built and protected.

## How ImmichCtrl is made

ImmichCtrl is a one-person project by VoidedKN0X (VKNXWorks). Much of the code is written with the help of AI (Claude, by Anthropic). I decide what the app does, review the changes and use the app myself. Every change is listed in the [changelog](CHANGELOG.md), and you can read every line of code here.

## Build from source

You need [Android Studio](https://developer.android.com/studio), or JDK 17 and the Android SDK.

1. Clone the repo:
   ```bash
   git clone https://github.com/VoidedKN0X/ImmichCtrl.git
   cd ImmichCtrl
   ```
2. Build the app:
   ```bash
   ./gradlew assembleDebug
   ```
   On Windows, use `gradlew.bat assembleDebug`.
3. The APK is in `app/build/outputs/apk/debug/`. Copy it to your phone and install it.

Or open the folder in Android Studio and press **Run** with your phone connected.

Every library and Gradle plugin download is checked against the SHA-256 checksums in `gradle/verification-metadata.xml`; the build stops if anything doesn't match. When a dependency or plugin changes, run the **Dependency verification metadata** workflow (Actions tab), check the diff of the file it prints, and commit the new file in the same push. On Windows or macOS, Android's `aapt2` tool is a different download that isn't listed, so add `--dependency-verification=lenient` to local builds there.

## Support the project

ImmichCtrl is free and open source. If it's useful to you, tap **Support ImmichCtrl** under **About** on the You page (tap your profile picture) to sponsor development on [GitHub Sponsors](https://github.com/sponsors/VoidedKN0X). Found a problem or have an idea? Tap **Report a bug** in the same section, or open an issue. Bug reports and ideas go through the [issue forms](https://github.com/VoidedKN0X/ImmichCtrl/issues/new/choose). Starring the repo helps too.

## The Ctrl series

Native apps for self-hosted services and everyday tools, all with the same Material You design. Most of them exist for Android and for Linux phones (postmarketOS / Phosh). The Android apps install from their Releases page or the [CtrlF-Droid](https://github.com/VoidedKN0X/CtrlF-Droid) F-Droid repo, the Linux apps with apk from the [Ctrl apk repository](https://github.com/VoidedKN0X/ctrl-apk).

| App | What it's for | Android | Linux |
| --- | --- | --- | --- |
| AdCtrl | Control your AdGuard Home DNS server | [AdCtrl](https://github.com/VoidedKN0X/AdCtrl) | [AdCtrl-Linux](https://github.com/VoidedKN0X/AdCtrl-Linux) |
| ArrCtrl | Radarr, Sonarr, Prowlarr, Bazarr, qBittorrent, autobrr and Cleanuparr in one app | [ArrCtrl](https://github.com/VoidedKN0X/ArrCtrl) | [ArrCtrl-Linux](https://github.com/VoidedKN0X/ArrCtrl-Linux) |
| AskCtrl | Chat with Claude, OpenAI and your own AI servers, with your own keys | [AskCtrl](https://github.com/VoidedKN0X/AskCtrl) | [AskCtrl-Linux](https://github.com/VoidedKN0X/AskCtrl-Linux) |
| AuthCtrl | Offline two-factor authenticator with an encrypted vault | [AuthCtrl](https://github.com/VoidedKN0X/AuthCtrl) | [AuthCtrl-Linux](https://github.com/VoidedKN0X/AuthCtrl-Linux) |
| BeamCtrl | TV remote for phones with an IR blaster | [BeamCtrl](https://github.com/VoidedKN0X/BeamCtrl) | – |
| BinCtrl | Waste collection calendar for Belgium, with reminders | [BinCtrl](https://github.com/VoidedKN0X/BinCtrl) | [BinCtrl-Linux](https://github.com/VoidedKN0X/BinCtrl-Linux) |
| CallCtrl | Phone app: dialer, call history and in-call screen | [CallCtrl](https://github.com/VoidedKN0X/CallCtrl) | – |
| CameraCtrl | Private camera with RAW (DNG) on every lens | [CameraCtrl](https://github.com/VoidedKN0X/CameraCtrl) | [CameraCtrl-Linux](https://github.com/VoidedKN0X/CameraCtrl-Linux) |
| ChatCtrl | Matrix chat client for matrix.org and self-hosted Synapse | [ChatCtrl](https://github.com/VoidedKN0X/ChatCtrl) | [ChatCtrl-Linux](https://github.com/VoidedKN0X/ChatCtrl-Linux) |
| ClockCtrl | Alarms, timers, stopwatch and world clock | [ClockCtrl](https://github.com/VoidedKN0X/ClockCtrl) | [ClockCtrl-Linux](https://github.com/VoidedKN0X/ClockCtrl-Linux) |
| ContactCtrl | Contacts: browse, edit, import and export | [ContactCtrl](https://github.com/VoidedKN0X/ContactCtrl) | – |
| CordCtrl | Unofficial, native Discord client | [CordCtrl](https://github.com/VoidedKN0X/CordCtrl) | [CordCtrl-Linux](https://github.com/VoidedKN0X/CordCtrl-Linux) |
| CraftyCtrl | Manage Minecraft servers on Crafty Controller | [CraftyCtrl](https://github.com/VoidedKN0X/CraftyCtrl) | [CraftyCtrl-Linux](https://github.com/VoidedKN0X/CraftyCtrl-Linux) |
| DateCtrl | Calendar for the calendars on your phone and your accounts | [DateCtrl](https://github.com/VoidedKN0X/DateCtrl) | [DateCtrl-Linux](https://github.com/VoidedKN0X/DateCtrl-Linux) |
| DiagCtrl | Offline phone tests and reports | [DiagCtrl](https://github.com/VoidedKN0X/DiagCtrl) | – |
| DocCtrl | Private, offline viewer for PDFs, e-books and comics | [DocCtrl](https://github.com/VoidedKN0X/DocCtrl) | [DocCtrl-Linux](https://github.com/VoidedKN0X/DocCtrl-Linux) |
| FilesCtrl | File manager with NFS, SMB, SFTP, FTP and WebDAV | [FilesCtrl](https://github.com/VoidedKN0X/FilesCtrl) | [FilesCtrl-Linux](https://github.com/VoidedKN0X/FilesCtrl-Linux) |
| FluxCtrl | Native Fluxer chat client with voice and video calls | [FluxCtrl](https://github.com/VoidedKN0X/FluxCtrl) | [FluxCtrl-Linux](https://github.com/VoidedKN0X/FluxCtrl-Linux) |
| FrigateCtrl | Watch and review your Frigate NVR cameras | [FrigateCtrl](https://github.com/VoidedKN0X/FrigateCtrl) | [FrigateCtrl-Linux](https://github.com/VoidedKN0X/FrigateCtrl-Linux) |
| GalleryCtrl | Private, offline gallery with an encrypted vault | [GalleryCtrl](https://github.com/VoidedKN0X/GalleryCtrl) | [GalleryCtrl-Linux](https://github.com/VoidedKN0X/GalleryCtrl-Linux) |
| HomeCtrl | Native app for your Home Assistant | [HomeCtrl](https://github.com/VoidedKN0X/HomeCtrl) | [HomeCtrl-Linux](https://github.com/VoidedKN0X/HomeCtrl-Linux) |
| **ImmichCtrl** (this app) | Photos and backup for your Immich server | [ImmichCtrl](https://github.com/VoidedKN0X/ImmichCtrl) | [ImmichCtrl-Linux](https://github.com/VoidedKN0X/ImmichCtrl-Linux) |
| JellyCtrl | Movies, shows, music and Live TV from Jellyfin | [JellyCtrl](https://github.com/VoidedKN0X/JellyCtrl) | [JellyCtrl-Linux](https://github.com/VoidedKN0X/JellyCtrl-Linux) |
| LijnCtrl | Live De Lijn bus and tram departures | [LijnCtrl](https://github.com/VoidedKN0X/LijnCtrl) | [LijnCtrl-Linux](https://github.com/VoidedKN0X/LijnCtrl-Linux) |
| LinkCtrl | Connect your phone and computer (KDE Connect) | [LinkCtrl](https://github.com/VoidedKN0X/LinkCtrl) | [LinkCtrl-Linux](https://github.com/VoidedKN0X/LinkCtrl-Linux) |
| LumenCtrl | Private, offline photo and video editor | [LumenCtrl](https://github.com/VoidedKN0X/LumenCtrl) | [LumenCtrl-Linux](https://github.com/VoidedKN0X/LumenCtrl-Linux) |
| MailCtrl | Email for Gmail and Proton Mail | [MailCtrl](https://github.com/VoidedKN0X/MailCtrl) | [MailCtrl-Linux](https://github.com/VoidedKN0X/MailCtrl-Linux) |
| MapsCtrl | Private, offline maps and navigation | [MapsCtrl](https://github.com/VoidedKN0X/MapsCtrl) | [MapsCtrl-Linux](https://github.com/VoidedKN0X/MapsCtrl-Linux) |
| MemoCtrl | Notes on your Memos server | [MemoCtrl](https://github.com/VoidedKN0X/MemoCtrl) | [MemoCtrl-Linux](https://github.com/VoidedKN0X/MemoCtrl-Linux) |
| NaviCtrl | Music player for Navidrome servers | [NaviCtrl](https://github.com/VoidedKN0X/NaviCtrl) | [NaviCtrl-Linux](https://github.com/VoidedKN0X/NaviCtrl-Linux) |
| NtfyCtrl | Shared ntfy push service for the Ctrl apps, with topics and history | – | [NtfyCtrl-Linux](https://github.com/VoidedKN0X/NtfyCtrl-Linux) |
| PaperCtrl | Scan and browse documents on Paperless-ngx | [PaperCtrl](https://github.com/VoidedKN0X/PaperCtrl) | [PaperCtrl-Linux](https://github.com/VoidedKN0X/PaperCtrl-Linux) |
| PrintCtrl | Bambu Lab printers through Bambuddy, and Spoolman spools | [PrintCtrl](https://github.com/VoidedKN0X/PrintCtrl) | [PrintCtrl-Linux](https://github.com/VoidedKN0X/PrintCtrl-Linux) |
| ProxCtrl | Manage your Proxmox VE server | [ProxCtrl](https://github.com/VoidedKN0X/ProxCtrl) | [ProxCtrl-Linux](https://github.com/VoidedKN0X/ProxCtrl-Linux) |
| RecorderCtrl | Private, offline voice recorder | [RecorderCtrl](https://github.com/VoidedKN0X/RecorderCtrl) | [RecorderCtrl-Linux](https://github.com/VoidedKN0X/RecorderCtrl-Linux) |
| ReelCtrl | Video and music player for the files on your phone and network streams | [ReelCtrl](https://github.com/VoidedKN0X/ReelCtrl) | [ReelCtrl-Linux](https://github.com/VoidedKN0X/ReelCtrl-Linux) |
| RideCtrl | Offline maintenance, fuel and mod log for your vehicles | [RideCtrl](https://github.com/VoidedKN0X/RideCtrl) | [RideCtrl-Linux](https://github.com/VoidedKN0X/RideCtrl-Linux) |
| SeerrCtrl | Request movies and shows on Seerr / Jellyseerr | [SeerrCtrl](https://github.com/VoidedKN0X/SeerrCtrl) | [SeerrCtrl-Linux](https://github.com/VoidedKN0X/SeerrCtrl-Linux) |
| SendCtrl | Send files and text to nearby devices with LocalSend | [SendCtrl](https://github.com/VoidedKN0X/SendCtrl) | [SendCtrl-Linux](https://github.com/VoidedKN0X/SendCtrl-Linux) |
| ShutterCtrl | Remote control and photo transfer for Canon cameras | [ShutterCtrl](https://github.com/VoidedKN0X/ShutterCtrl) | – |
| SkyCtrl | Weather, air quality, pollen and warnings for your places | [SkyCtrl](https://github.com/VoidedKN0X/SkyCtrl) | [SkyCtrl-Linux](https://github.com/VoidedKN0X/SkyCtrl-Linux) |
| SoundCtrl | JBL headphones and speakers, without the account | [SoundCtrl](https://github.com/VoidedKN0X/SoundCtrl) | – |
| SumCtrl | Offline calculator, unit converter and work tools | [SumCtrl](https://github.com/VoidedKN0X/SumCtrl) | [SumCtrl-Linux](https://github.com/VoidedKN0X/SumCtrl-Linux) |
| SynapseCtrl | Administer your Matrix Synapse server | [SynapseCtrl](https://github.com/VoidedKN0X/SynapseCtrl) | [SynapseCtrl-Linux](https://github.com/VoidedKN0X/SynapseCtrl-Linux) |
| TalkCtrl | Cardo intercom settings, radio and updates | [TalkCtrl](https://github.com/VoidedKN0X/TalkCtrl) | – |
| TapoCtrl | Tapo plugs, bulbs and cameras on your home network | [TapoCtrl](https://github.com/VoidedKN0X/TapoCtrl) | [TapoCtrl-Linux](https://github.com/VoidedKN0X/TapoCtrl-Linux) |
| TextCtrl | Private SMS and MMS messaging | [TextCtrl](https://github.com/VoidedKN0X/TextCtrl) | – |
| TrueCtrl | Monitor and manage your TrueNAS server | [TrueCtrl](https://github.com/VoidedKN0X/TrueCtrl) | [TrueCtrl-Linux](https://github.com/VoidedKN0X/TrueCtrl-Linux) |
| TubeCtrl | YouTube without ads, with SponsorBlock, Return YouTube Dislike and DeArrow | [TubeCtrl](https://github.com/VoidedKN0X/TubeCtrl) | [TubeCtrl-Linux](https://github.com/VoidedKN0X/TubeCtrl-Linux) |
| VaultCtrl | Bitwarden and Vaultwarden password manager | [VaultCtrl](https://github.com/VoidedKN0X/VaultCtrl) | [VaultCtrl-Linux](https://github.com/VoidedKN0X/VaultCtrl-Linux) |
| WakeCtrl | Keep the screen awake, per app or while charging | [WakeCtrl](https://github.com/VoidedKN0X/WakeCtrl) | – |
| WrtCtrl | Manage your OpenWrt router | [WrtCtrl](https://github.com/VoidedKN0X/WrtCtrl) | [WrtCtrl-Linux](https://github.com/VoidedKN0X/WrtCtrl-Linux) |

## License

ImmichCtrl is licensed under the [GNU General Public License v3.0](LICENSE). © VKNXWorks

ImmichCtrl is an independent app and isn't made by or affiliated with the Immich project or FUTO.

ImmichCtrl bundles no fonts: it uses your phone's own fonts.
