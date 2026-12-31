# Changelog

All notable changes to ImmichCtrl. Builds 0.2.5 and earlier were numbered by GitHub Actions run, so the 0.2 section covers all of them.

To publish a new version: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add a section here, and push to `main`. Pushes without a version bump only build; they don't make a release.

## v0.23.3 (2027-01-01)

Checked before this release was published, with a made-up Immich server with 1,800 made-up photos, and builds shrunk like the released one that can reach nothing but it. Not tried: a real Immich server.

- **On a Samsung Galaxy S9,** 0.23.0, 0.23.2 and this version in turns, three rounds, each with the list of photos already on the phone. With a server that takes 20 seconds to answer, the first month was there after 21.0 to 21.3 seconds with 0.23.0 and 0.23.2, and after 1.2 to 1.3 now. With one that answers at once nothing is won: 1.1 to 1.2 seconds before, 1.2 to 1.4 now.
- Also on the S9: updated from 0.23.2 with the app lock on, while the server said nothing: a wrong PIN was refused, and the photos were there 0.9 seconds after the right one. The sign-in, a changed setting and the backup state were kept, and a new photo was backed up.
- **On an Android emulator:** a server that closes every connection; a server that went from Immich 2 to 3, and one that says it is Immich 1; two accounts, switched there and back while the server was awaited, each with only its own photos; the app lock; "Reset sync"; pulled down to refresh, a photo made a favourite and one moved to the trash while the lists were awaited, both still so after the next sync; a first start without a list on the phone, with and without photos that are only there; the new words in German with the largest text, upright and on its side.

### Fixed
- **The photos are there at once when you open the app.** ImmichCtrl keeps the list of your photos on the phone, but asked the server for its version before showing it. With a server that was busy, far away or off, you looked at a loading circle until it answered. Now the list on the phone comes first, and the server is asked meanwhile. The pictures themselves are fetched as before: one that isn't on the phone yet still has to come from the server.
- **The loading page says what it waits for.** When there is no list on the phone yet, as after signing in, the page says after five seconds that the server hasn't answered, and has "Try again". Photos that are only on this phone are shown meanwhile, with a line above them that says so.

## v0.23.2 (2026-12-31)

Checked before this release was published, with a made-up Immich server, made-up pictures and builds that can reach nothing but it. **On a Samsung Galaxy S9,** shrunk like the released one: updated from 0.23.1 with the app lock on, where the PIN, the sign-in, a changed setting and the backup state were kept and a wrong PIN was refused; the overview, an opened photo, and a new photo backed up. **On an Android emulator:** the overview, an album, a search, an opened photo, the photo editor and the page to trim a video, each opened and loaded. **Not tried:** a real Immich server, where the fault showed itself.

### Fixed
- **Pictures are fetched as in 0.23.0 again.** The new way of 0.23.1 made the app slower on a real server, and could leave it at a loading screen. It's taken out whole: the pictures fetched before you get to them, the places of their own, asking again by itself, and closing connections that seem lost. The cause isn't known yet.

The other changes of 0.23.1 stay: menus, panels, questions and the trimming page on a phone on its side, typing there, and large text.

## v0.23.1 (2026-12-31)

Checked before this release was published, with a made-up Immich server, made-up pictures and builds that can reach nothing but it, shrunk like the released one. The slow pictures this release is about were reported from a phone on a real line; they were not seen again there, but made to happen with the made-up server and a line slowed down on purpose. The times come from a Samsung Galaxy S9, three rounds each unless it says otherwise, 0.23.0 and this version in turns.

- On a good line (100 Mbit/s, 20 ms away) the first screen was full after 1.2 to 1.3 seconds with 0.23.0 and after 1.0 to 1.1 now, a jump to another month after 1.5 seconds and 1.3 to 1.4 (three rounds before the last changes to the waiting times; one more with the finished code: 1.5 and 1.0, 1.7 and 1.5). With each swipe right after that most of the new pictures came up blurred with 0.23.0, and none now.
- On a line like mobile data (20 Mbit/s, 80 ms away, now and then a lost piece) the first screen was full after 1.6 to 2.9 seconds with 0.23.0 and after 1.3 to 1.8 now. Dragged slowly, 28 or 29 of 30 new pictures came up blurred with 0.23.0, and none now. After letting go of the handle in another year it was about as quick as before: 0.8 to 1.0 seconds and 0.7 to 1.3.
- On a slower one (8 Mbit/s, 150 ms away) the first screen was full after 2.0 to 6.8 seconds with 0.23.0 and after 1.9 to 2.0 now; dragged slowly, 30 of 30 new pictures came up blurred with 0.23.0, and none, none and 6 now. An opened photo was sharp after 1.0 to 2.2 seconds and 0.9 to 1.9, so not reliably sooner.
- With every connection gone silent while the app was in the background, on both of those lines: back in the app and scrolling on, all 24 pictures on the screen were still missing after about 25 seconds in each of the six rounds with 0.23.0, and all of them were there at once in each of the six with this version. This was a line made to fall silent on purpose; whether the same lay behind the slow pictures that were reported isn't known.
- On a line of 1.5 Mbit/s, before the last changes to the waiting times, the first screen took 2.4 to 8.5 seconds with 0.23.0 and 2.6 to 3.6 with this version: when 0.23.0 was quick, it was up to a second quicker. One more round with the finished code: 16.6 seconds with 0.23.0 and 2.6 now.
- Also on the S9: a photo and a 45 MB video backed up, the same on the server byte for byte, and opened again from the server once the files were gone from the phone, the video playing; scrolling through the photos as smooth as with 0.23.0, three rounds each; the library, an album and a new name typed for it in German with the largest text, upright and on its side; a video cut on its side in German with the largest text, saved to the phone and to the server; updated from 0.23.0 with the app lock on: the PIN, the sign-in, a changed setting and the backup state were kept, and a wrong PIN was refused.
- On an Android emulator: a 45 MB video backed up while the network was away for 8 seconds, while Wi-Fi was turned off and on, and with every connection cut: each went on where it had stopped, and the server had all three once, byte for byte; the app opened without a network, and the pictures came by themselves once it was back; a new photo while the overview stood at its top; the pages, panels, menus and questions in German and French with the largest text upright, and in German on their side with the largest and the normal text (in a copy that measures every text); what is typed in questions and panels on a phone on its side, with the keyboard open, whole above it and with the buttons in reach; a photo cropped, mirrored and turned, a description, a place, a date, an album's name and description and every option of a shared link: changed, saved, and still there after the app was ended; a video cut, saved to the phone and to the server, and both played through whole.

Not tried: a change between Wi-Fi and real mobile data, a VPN, a real Immich server, and the picked photo of a stack.

### Fixed
- **Scrolling through the photos** no longer shows blurred ones first on a good connection: the next screen is fetched before you get there. Not while Android's data saver is on and you use mobile data.
- **Pictures after a change of network.** After switching between Wi-Fi and mobile data, or after some minutes without use, the connection to the server can be gone without the phone noticing. The overview then stayed grey for two minutes. Now a new connection is made at once when you come back to the app or the network changes, also under a VPN, and after 15 seconds otherwise.
- **The opened photo goes first.** The grid's small picture is shown right away, then the sharp one. The photos beside it are only fetched after that; before, all three shared the connection.
- The overview's small pictures no longer wait behind the large ones of memories, album covers and two photos side by side. Those show the small one first too.
- **A picture that didn't come is asked for again** by itself while it's on the screen, and so is a month that stayed grey. Before, it stayed empty until you scrolled away and back. The same goes for an app that was opened without a connection.
- A sign-in page of a Wi-Fi network that answers instead of your server is no longer kept as a picture.
- **Menus and panels on a phone on its side** scroll to their last button. Some ended below the edge of the screen, among them the comments of an album with the field to write one, and the panel for an API key.
- **Typing on a phone on its side.** With the keyboard open, "Save" and "Create link" stood behind it, and the comment field and the name of a new API key were squashed to a strip without the typed words. The buttons now come right after the field, one swipe away. The custom headers under Networking are no longer typed in behind the keyboard.
- **Trimming a video on a phone on its side.** With large text the video was gone and "Save to this phone" stood below the edge of the screen. The video keeps its place now, and what's under it scrolls to the last button.
- A comment you began to write stays when its panel is swiped away, and long comments are shown whole.
- With large text, the photo editor's tools, the buttons under duplicates, the tiles of the library, album names, page titles and the roles in a shared album are shown whole, and more of the explanations in the settings.
- When nobody is left to share with, the panel says so instead of staying empty.
- German: the hint in the search field uses a capital letter where a noun needs one.

## v0.23.0 (2026-12-29)

Checked before this release was published, with made-up Immich servers (4, some of it also 3 and 2.7), made-up photos and builds that can reach nothing but them. On a Samsung Galaxy S9, in a build shrunk like the released one: updated from 0.22.0 with the app lock on: the PIN, the sign-in, a changed setting and the backup state were kept, and a wrong PIN was refused; the lock was turned off and on again, with a restart after each; a photo and a 45 MB video backed up, the same on the server byte for byte, and opened from the phone and from the server; files of 40 to 100 MB in parts, with the connection cut, the app ended half-way, a lost answer and servers that take no parts; an edited photo on top of the first one; memories kept and let go; an album's map (in a build whose map comes from the made-up server) and its members; sharing people, joining and leaving a group; merging people (4 and 2.7); deleting with the server's trash off, from a photo, a selection and the duplicates, with a slow answer, none, an error, the screen turned and the app locked meanwhile; the editor with edits that can't be read; a sign-in that is refused and renewed, also from a cold start with the lock on; read-only mode, without the buttons that change something; the time of a photo typed on its side; videos in every quality, with a server that refuses, breaks off or answers with a page, and Play after a lost connection; the handle at the right edge from top to bottom and back with 600 and 3000 photos; the place in the photos after Android had ended the app, also behind an open photo, after signing in again and after turning the phone.

On an Android emulator, in builds shrunk the same way: the handle with slow months, a month that fails, on its side, right after opening and in an album; letting go, flinging on, scrolling slowly and selecting by dragging while months were loading; another number of columns in the middle of the library; a new photo coming in at the top; back to the top with the tab; the place in the photos with a fling right after the app opened again, with a second account, and in an album, also with the oldest photos first; a server that refuses the sign-in in the background; photos and albums while the internet is down and only the server can be reached; the timeline after a hotel's page; "Free up space" with photos that are missing on the server; albums that refuse a photo; settings and a lock file that are damaged, and settings that are whole again; several big files at once; the buttons of read-only mode against a walk without it; turning on fingerprint unlock with a stand-in for the finger; "Forgot PIN?" in German and French on its side; a long question in German with the largest text on its side.

Not tried: a real Immich server, other people's real groups, a real finger, a sign-in page of a real provider, and a library larger than 3000 photos. While months are still loading, scrolling can still end up about a month away from where it should.

### Added
- **Keep a memory**: tap the bookmark while it plays, and it stays under **Library > Kept memories**. The server deletes memories that aren't kept after a while.
- **An album on the map**, in the album's menu (Immich 3 or newer).
- **Who added how many photos** to a shared album, under its members.
- **Stack edited photos** (Backup, off until you turn it on): a photo you edit on the phone after it was backed up goes on top of the first version on the server, instead of next to it. Only when it clearly is the same photo.
- **Big videos are backed up in parts** (Immich 4 or newer, files from 32 MB): when the connection is lost, the backup goes on where it was instead of starting the file again, also after the app was closed. A file still only counts as backed up once the server has all of it and has compared it with its checksum. Older servers get files in one go, as before.
- **Video quality** (Settings > Viewer, when your server has real-time transcoding turned on): play videos in a smaller version that the server makes while you watch, with less data. "Adapts to the connection", or up to 1080p, 720p or 480p. The original stays the default, and it plays instead, with a message, when the server can't make a smaller one.
- **Share people with other users of your server** (Immich 4 or newer): **Library > People > Share people** shows your group, whom you invited and who invites you. In a group, the photos of everybody are looked through for the same faces. Share one person from that person's menu, or all of them at once, and choose what the other may do: see the name, change it, or also merge and delete.
- Joining and leaving a group keep your people and their names. **Recognise all faces again** doesn't, for everybody in the group, so it's asked first.
- A person's page says who shares that person with you, and with whom you do.

### Changed
- **Turning on fingerprint unlock asks for your PIN first.** That way nobody can add their own finger while the app happens to be open. If it is on already, nothing changes.
- What your server has turned on (trash, search, map, sign-in) is asked for in the way Immich 4 has for it. The older way is going to disappear from Immich; servers before 4 are still asked that way. Merging people does the same.

### Fixed
- A page from a proxy or a hotel's Wi-Fi no longer stops the timeline's own copy on the phone until the app is started again. Only Immich's own answer does.
- **"Back up now", an upload and saving an album for offline viewing start while your internet is down.** On a Wi-Fi without internet they waited, also when the server was right there at home.
- **A sign-in that Immich refused is no longer sent again by itself.** While the app was open it tried to connect again every two seconds, and the page for administrators asked every four; in the background the backup, the notices for administrators, the saving of an album and the start of the app itself went on asking too. A server that blocks an address after a few tries could lock you out. Now they stop until you sign in again, or tap "Back up now" yourself. A notification says so. A page from something in between (a proxy, a hotel's network) isn't taken for a refusal.
- After signing in again with the same account, open timelines and albums could go on asking with the old sign-in until ImmichCtrl was started again, and the page for a sign-in through the browser (OAuth) stayed open. Found by reading the code.
- **Editing a photo no longer loses the edits it already has when they can't be read.** The editor then began as if there were none, and Save replaced them. It says so now, saves nothing, and only offers to try again or to undo all edits. The same goes for edits it doesn't know, and nothing can be saved over a photo that couldn't be loaded. Found by reading the code.
- In the editor, a photo without a known size could be cropped in the wrong place. Only turning and mirroring are offered then. Found by reading the code.
- **When backed-up photos don't get into their albums, that is said**, in the notification and on the Backup page, until "Reorganise into albums" has gone through. Nothing was said before.
- **A photo could be counted as backed up although the server doesn't have it.** When the server said that it doesn't have a photo ImmichCtrl had noted as backed up, and sending it again failed, the note stayed and the photo wasn't tried any more. It also stayed when "Free up space", "Remove from this phone" or moving to the locked folder found that the photo is missing or in the server's trash. The photo always stayed on the phone then. Now the note goes at once, and the next backup asks again. **Backup > Check everything again** puts old notes right.
- **When your server has its trash turned off, deleting photos says that it is for good.** ImmichCtrl asked whether to move them to the trash, from where you could restore them, and then the server deleted them. It now asks "Delete permanently?", also when "Ask before moving to the trash" is off, and before duplicates are resolved. Because that setting can change while the app is open, ImmichCtrl asks the server again each time, just before; without an answer nothing is deleted. Only when the trash is turned off in the few seconds between that and your tap, the photos are still gone for good.
- The Backup page says "backed up" instead of "on the server", because it counts what ImmichCtrl has noted and doesn't ask the server each time.
- **One photo with an unexpected error no longer stops the backup of all the ones after it**, also when you share photos to ImmichCtrl. It is tried again with the next backup, and the Backup page says which file it was and what kind of error. Only ten such errors in a row end a backup. Found by reading the code.
- When the server doesn't take a photo into an album you picked, ImmichCtrl no longer says that it was already in there.
- **In read-only mode, people, tags and comments can't be changed any more.** From a photo's details you could still open a person or a tag and rename, hide, merge or delete it there, and in a shared album write a comment, or remove its offline copy. The buttons for that are gone while read-only mode is on; comments can still be read. Photos that were selected when you turn it on are no longer selected. Backup in the background goes on.
- **A video that stopped because the connection was lost goes on when you tap Play**, from the same place. The button did nothing until you left the video.
- **The handle at the right edge takes you through all your photos.** It let go of your finger as soon as a month was loaded, and the photos then jumped to a more recent month. The bubble with the month stands beside the handle now; it was too high. After a jump, the photos could also move on by many months while others were still loading. That happens much less now.
- **Your place in the photos and in an album is kept** when Android has ended the app in the background, or after you sign in again. The list could stand years away from where you were.
- **Settings > Privacy names the map server.** With maps on, the app also gets map pictures from the server that your Immich server names, or from tiles.immich.cloud if it names none. The text said they came from your own server.
- When the next part of a search or list can't be loaded, that is said now, with "Retry". It looked like the end of the results.
- If ImmichCtrl locked in the very moment your PIN was being checked to change it or to turn the lock off, the lock page stayed in front, but your saved sign-ins were readable to the app behind it. Found by reading the code. It stays locked now.
- If the phone's secure storage didn't answer for a moment while the lock was being turned off, a saved sign-in could get lost with the lock. It is read once now, and the lock stays on when that fails. Found by reading the code.
- Turning the lock off is refused when the app locks at that same moment, so that nothing it protects can get lost.
- Back and Cancel no longer leave a PIN page while your PIN is being checked or saved. The page says "Saving…" meanwhile.
- The PIN keys no longer move when a longer message comes or goes.
- After a wrong PIN, some of the keys you had pressed lost their background.
- With the phone on its side, the PIN keys were below the edge of the screen. They now stand beside the dots.
- With very large text, or with the phone on its side, a question whose text or title doesn't fit can be scrolled. Its last words were cut off. On its side, a question is wider too, so more of it is in sight.
- With very large text, a question's long button and "Cancel" could overlap, so that a tap could land on the wrong one. They now stand under each other, apart.
- With the phone on its side, you type the time of a photo instead of turning a clock whose right half was cut off, and the last weeks of the calendar can be scrolled to.

## v0.22.0 (2026-12-26)

Checked before this release was published, with made-up Immich servers and a made-up passkey. On a Samsung Galaxy S9 with a build like the released one: updated from 0.21.6 with the app lock on, the PIN and the sign-in were kept and a wrong PIN was refused; the lock was turned off and on again, with a restart after each; photos, one photo, favourites, an album and a search were opened. Also on the S9 in such a build: several tags put on and taken off, a tag renamed, an album pinned and unpinned as owner and editor (not offered to a viewer), similar photos, the new filters and searches over three pages with nothing missing or double (Immich 2.7, 3 and 4), Undo after archiving and after moving to the trash, also with a photo that was archived already, a trash that was emptied meanwhile and a photo that was only on the phone, and no Undo once another account is in use; favourite, tags, archive, description and three uploads after a pause, at a server that closes unused connections, each arriving exactly once; the account and backup buttons on an empty Photos page. The passkeys were checked on the S9 in a build with one change, because the made-up server has no encrypted address: signing in, leaving with Back, renaming a passkey, and photos of the locked folder in a search and on a city's page. In test builds on the S9: a passkey sign-in that was cancelled, failed, was answered by the wrong page or left with the arrow, an account that was signed in already, the app lock on, and deleting a passkey. On an Android emulator: the empty Photos page before and after (its buttons did nothing in 0.21.6), and the new pages in German, French and Dutch, light and dark, with large text and sideways. Not tried: a real Immich server, a real passkey, a real fingerprint or screen lock, and searches with several thousand photos.

What your server doesn't have isn't shown: passkeys, pinned albums and renamed tags need a newer Immich, as said below.

### Added
- **Sign in with a passkey** (Immich 4 or newer, with passkeys turned on). ImmichCtrl opens your server's own sign-in page in your browser, apart from the browser's own sign-ins where the browser can do that; where it can't, ImmichCtrl asks first. Your passkey stays with your phone or password manager. Tried with a made-up server and a made-up passkey only, not yet with a real Immich server or a real passkey. It needs an https address with a name, and doesn't work together with custom headers or a client certificate. **You > Passkeys** lists the passkeys of your account, to rename or delete.
- **Pinned albums** (Immich 4 or newer): pin an album from its menu and it stays on top. The server keeps one pin for everybody in a shared album, so ImmichCtrl says that before it pins or unpins one.
- **Several tags at once**, on one photo or a selection, and taking tags off again. Tags can be renamed from their page (Immich 3.2 or newer).
- **Similar photos**, in a photo's menu, on servers with smart search.
- **Search filters** for tags, stars and lens.
- **Undo** for a few seconds after archiving photos or moving them to the trash. Photos that were archived already stay archived.

### Changed
- Searching by file name, description, text or filters uses the newer way to search on Immich 3.2 and newer, because the old one is going away there.

### Fixed
- **A change after a short pause no longer fails.** When Immich is reached directly, it ends a connection after a few seconds without use. A favourite, an edit or another change sent just after that could end in a message that the server gave no answer, although it was there and never got the change. Changes now get their own connection. They still go out only once.
- **Photos of the locked folder stay out of searches and a city's page** while the locked folder is open. They could show there: on a city's page, and in a search with archived photos.
- Signing in again to an account that is signed in already keeps its home address, custom headers and client certificate.
- With no photos yet, the backup button and your account at the top of **Photos** didn't react to a tap.
- Undo after moving photos to the trash says so when photos that were only on your phone stay in the phone's trash.

## v0.21.6 (2026-12-26)

Checked before this release was published, on a Samsung Galaxy S9 with made-up Immich servers. A build like the released one, updated from 0.21.5 with the app lock on: the PIN and the sign-in were kept, and a wrong PIN was refused; the lock was turned off and on again, with a restart after each. In such a build: with a photo the server refused as too large, the Backup page, the button and the line above "Photos" said that not everything was backed up, also after a restart, and once the server took it, that everything was; with a web page in place of the photo, "Save to phone" saved nothing and said so, and a real photo was saved; "Save" under a description went away after saving, the new description was there when the details were opened again, and text typed while the details were still loading was kept; stars went back when the server's answer was a web page. A test build with the settings damaged on purpose: ImmichCtrl said so and uploaded nothing, and after "Try again" a waiting photo was uploaded within seconds. Not tried: a real Immich server, a real fingerprint or screen lock, sharing, trimming and offline albums with a web page in place of the file, photos waiting for Wi-Fi or in the server's trash, a phone with full storage, and a damaged lock file with this version.

### Fixed
- **"Backup is on" is only said when nothing stayed behind.** When the last backup couldn't send some photos, Photos still showed the cloud with a tick; only the Backup page told. Now the button and the line above "Photos" say "Not everything is backed up", until those photos are on the server. Photos in the server's trash or waiting for Wi-Fi don't count.
- **A web page is no longer saved as a photo or video.** When something between the phone and Immich answers with its own page, such as a proxy's sign-in, "Save to phone", sharing, trimming and offline albums took that page for the file. Now they refuse it, and offline albums fetch a page they saved earlier again.
- **The automatic backup goes on right after "Try again".** When the settings or the sign-in couldn't be read, the backup waited for its next try, which could take hours. It now starts once they are back, still only on Wi-Fi or while charging if you chose that.
- "Save" under a photo's description goes away once it is saved, and the new description is there when you open the details again. Stars that the server refused go back to what they were.

## v0.21.5 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with made-up Immich servers. One of them knows only the addresses and values in Immich's public API descriptions of 3.4.3 and 4.0.1. When it went from 3 to 4 while ImmichCtrl was open, the first change was refused, the version asked for again, and the change sent once the new way; 0.21.4 was refused there. On Immich 4: favourite, archive, date, description, rating, a person's name, the main photo of a stack, the name of an API key, leaving a shared album, crop, mirror and turn, "On this day", search with a second page, sync, and a backup of photos and a video with album sync. On Immich 3 a shorter run. A made-up Immich 5 showed the note, and a change still worked. Backup: with an upload sent on to another address, a sign-in that ended halfway, a lost connection and "Stop", the Backup page said why, also after a restart where that was tried; nothing counted as backed up that wasn't, and new photos went up by themselves afterwards. A build like the released one, updated from 0.21.4 with the app lock on: the PIN and the sign-in were kept, and a wrong PIN was refused. On its own: the lock turned on, off and on again. In a test copy: a lock file damaged in one place still asked for the PIN and took it; damaged settings were reported behind the lock page, automatic backup waited and went on with the next new photo after "Try again", and "Start over" set the damaged file aside and kept the sign-in; "Forgot PIN?" removed the sign-in, the settings and the backup history. Not tried on a phone: a real Immich 4 server, changing a place, hiding a person, live photos, sharing a photo to ImmichCtrl, full storage, a sign-in that can't be opened, a lock file damaged in both places, and the fingerprint, also for the locked folder.

### Added
- **Works with Immich 4.** On a server with Immich 4, changes to photos (favourite, archive, date, place, description, rating), people, stacks and API keys were refused, and leaving a shared album too. They are now sent the way your server's version wants. When the server was updated in the meantime, ImmichCtrl notices and sends the change the new way. Immich 2 and 3 keep working.
- A server with a newer Immich than ImmichCtrl has been tested with gets a calm note on the You page instead of "not supported", and is treated like Immich 4.

### Known
- When the server's image format is set to JPEG XL in Immich's admin settings, thumbnails and previews can stay empty, because not every phone can show that format. This isn't new in this version. WebP and JPEG work.

### Fixed
- **"On this day" shows again.** From Immich 3.1 on, the server refused how ImmichCtrl asked for it, so Photos left it out.
- **Damaged settings no longer count as none.** The accounts are in the same file as the settings. When it couldn't be read, ImmichCtrl could close at the start or look signed out with the standard settings. Now it says so, changes nothing, and lets you try again or start over. Until then "Hide in screenshots" and "Hide in recent apps" count as on, and automatic backup waits; its schedule stays. A file that is only unreadable for a moment is tried again by itself.
- The last good list of accounts is also kept in a copy. When the settings file is damaged or cut off, they come back from it, with their sign-ins as encrypted as before.
- **A change or upload that the server sends on to another address is no longer taken for done.** ImmichCtrl now says that it wasn't carried out.
- A web page that something in between sends, such as a proxy's sign-in page, is no longer taken as the server's answer to a change.
- When the phone's storage is full, a change to the settings or accounts is refused with a message, and everything stays as it was saved.
- Network errors no longer show technical text with the server's address.
- The regular check for admin alerts no longer stops and starts again each time ImmichCtrl starts.
- **The Backup page says why photos stayed behind.** It showed how many still had to go, but not that the last backup had failed. It now shows when that was, how many photos stayed behind and why: the server sent them on to another address, refused them or is full, your sign-in no longer counts, the connection was lost, or a file couldn't be read. This stays there after a restart, until a backup goes through. The notification no longer says "Backup finished" when photos stayed behind.
- **Automatic backup no longer stops without a word.** When the server refused a whole backup, for example because the sign-in had ended, or when you tapped "Stop", new photos no longer started a backup until ImmichCtrl started again or its check every six hours came round.
- "Back up now" starts right away when an earlier try is waiting for its next turn. Before, it did nothing then.

### Security
- **The app lock only goes off once that is saved.** On a phone with full storage, turning it off could delete its keys although "off" wasn't saved, and at the next start no PIN opened the lock any more. Now the lock stays on, your PIN keeps working, and ImmichCtrl says so.
- **A damaged lock file no longer opens the app.** Android reads such a file as an empty one, so ImmichCtrl took it for "no app lock". The lock is now saved in two places with a checksum. If one is damaged, the other counts and your PIN keeps working. If both are, the app stays locked.
- Signing out of the last account also deletes the checksums of this phone's photos that were kept for backups.

## v0.21.4 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with a made-up photo server and made-up photos. With 0.21.3, "Delete from this phone only" offered to remove a photo that had been edited after its backup, and the timeline showed it as backed up. With this version: that photo and one whose place in the phone's media library now belongs to another photo are shown as only on this phone; a photo that is only in the server's trash stayed, and so did one when the server gave no answer; an unchanged, backed up photo was removed after Android's own question. Moving an edited photo to the locked folder left its copy on the phone and said so, and an unchanged one went with it. A photo only on this phone that changed while the question was open stayed. Free up space offered only the two unchanged photos and named the one in the server's trash. A build like the released one, updated from 0.21.3 with the app lock on: the PIN and the sign-in were kept, also after a restart, and a wrong PIN was refused. Not tried on a phone: a trimmed clip whose upload fails, saving proxy headers when that isn't possible, real photo servers, and the new messages in Dutch, German and French. That a change goes out once was checked with unit tests only.

### Fixed
- **A phone photo that isn't safely on the server could be removed.** "Delete from this phone only" and moving to the locked folder went by an old note that the photo was backed up. A photo edited since, or another photo that got its place in the phone's media library, could then go to the phone's trash without being on the server. ImmichCtrl now checks each photo just before: size and date, the contents of the file as it is now, and that the server has exactly that photo and not in its trash. What doesn't pass stays, and ImmichCtrl says how many and why. Without an answer from the server nothing is removed.
- The timeline marks a photo as backed up only while it is still the one that was backed up.
- Deleting a photo that is only on this phone always asks first and says that it isn't backed up. If it isn't the photo on screen any more, it stays.
- **A change is sent once.** When the connection ended before the server answered, the same request could be sent again by itself, for example making an album, a comment or a shared link twice. ImmichCtrl now says that it isn't known whether it was done.
- A trimmed clip whose upload fails is saved on the phone, in Movies/ImmichCtrl, instead of being lost.
- When the phone can't save the network settings, ImmichCtrl says so and keeps what you typed.

## v0.21.3 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with a made-up photo server. A build like the released one, updated from 0.21.2 with the app lock on: the PIN and the sign-in were kept, also after a restart, and a wrong PIN was refused. A test build with made-up failures of the secure keys and a made-up fingerprint: with the PIN's key failing, nothing on the phone changed, and the PIN worked again once the key did; the fingerprint opened the lock and a new PIN was chosen; with the fingerprint failing too, the reset kept the server, and ImmichCtrl then said that the saved sign-in can't be opened. With only the key of the saved sign-in gone, signing in again worked with just the password typed, and was kept after a restart. Not tried with ImmichCtrl: secure storage that only doesn't answer for a moment, lists of offline albums that can't be opened, a server with addresses that lead nowhere, the message for a sign-in that can't be saved, a phone that really lost its key, a real fingerprint, the reset with a real screen lock, a real photo server, a save that fails because the phone can't replace a file, and the new pages in Dutch, German and French.

### Fixed
- **"Wrong PIN" for the right PIN after a phone update.** The PIN is checked with a key in the phone's secure hardware, and after a system update some phones can't use that key any more. ImmichCtrl now asks the hardware itself. If the key is lost, the lock screen says so, your fingerprint opens it, and you choose a PIN again. Without a fingerprint, the phone's screen lock lets you reset the lock and keep everything but the saved sign-in. If the secure storage only didn't answer, it says that instead of counting a wrong try.
- **A saved sign-in that can't be opened no longer looks like signed out.** ImmichCtrl says what happened, keeps it exactly as it was saved, and tries again by itself. You can also sign in again; the address and name are filled in.
- **Extra headers for a proxy are never dropped** when they can't be opened.
- Offline albums whose list can't be opened are no longer left out without a word: ImmichCtrl says so and gets the list from the server again. The photos already on the phone stay.
- Backups and offline albums wait instead of stopping while the sign-in can't be opened.
- When the phone's secure storage can't save your sign-in, ImmichCtrl says so instead of giving a technical or general error.
- When a server has several addresses and the first ones lead nowhere, which can happen with a VPN, ImmichCtrl tries them side by side instead of waiting for one after the other.

### Security
- New keys for the PIN and your sign-in are no longer made in the separate security chip but in the phone's ordinary secure hardware, and a key that still works moves over by itself. This gives up some protection against someone who takes the phone apart, for keys that survive a phone update.
- Without a key, the lists of offline albums are not saved, and never saved unencrypted.
- A key is only replaced after the new copy was read back and opened, and nothing is deleted before that.

## v0.21.2 (2026-12-23)

Checked on a test phone (Galaxy S9, Android 16) with test builds of this version, a stand-in server and made-up photos: the update over 0.21.1 keeps the PIN; a reset that was cut off right after confirming is finished at the next start, with the data gone and the lock off; a normal reset, also with automatic backup on; ticking an album in light and dark, with large text and in English, German, French and Dutch; the backup itself. Processor time in 15 seconds in the background, three runs of each version: with a video playing 10.1 to 11.2 seconds in 0.21.1 and 0.06 to 0.13 now; with the trim page open 0.84 to 0.97 and at most 0.13 now. Live photos and slideshows use the same player but were not tried one by one, and neither was a reset where something can't be deleted.

### Security
- **"Forgot PIN?" can no longer be cut off halfway.** The app now first writes down that a reset was started, then starts again, deletes everything and takes the lock off as the very last step. If the app is closed, crashes or the phone goes off in between, the next start finishes the reset before anything is shown. If something can not be deleted, the lock stays on and the app says so.
- After a reset the app says when your server could not be told: this phone can then still be in the server's list of devices, where you can remove it. The sign-in itself is gone from the phone either way.

### Fixed
- **Videos stop when you leave the app.** A video in the viewer, a live photo and a video in a slideshow went on playing, with sound, after you left ImmichCtrl. Now they pause, and go on from the same place when you come back. A video you paused yourself stays paused.
- **Trim page:** no longer keeps updating the position while the app is off the screen.
- **Backup page:** tapping the name or picture of an album ticks it, not only the small box.

## v0.21.1 (2026-12-23)

### Fixed
- **Photos in the right-hand column open and select wherever you touch them.** In a longer timeline or album, an invisible strip along the right edge swallowed taps and long presses, also on the tick that selects a whole day.
- The handle for jumping through the years only reacts when you drag the handle itself, during a scroll or just after it.

## v0.21.0 (2026-12-22)

Checked on a test phone (Galaxy S9, Android 16) against a stand-in Immich server on a computer with generated pictures, updating from 0.20.2 while signed in.

### Fixed: files could be noted as backed up when they weren't
- **What was wrong.** When the server refused a photo or video for another reason than "I already have it" (for example a format it doesn't take), or already had it but **in its trash**, backup noted the file as backed up. It was then counted as backed up, never tried again, and never reported, although the server didn't have it or was about to delete it. **Free up space was not affected**: it has always asked the server again right before offering anything and only offers files the server holds outside its trash and that haven't changed on the phone; nothing was offered for removal because of this.
- **What happens now.** A file only counts as backed up when the server answers that it made it, or that it already has it under an id and not in its trash. Anything else stays "not backed up": it is asked about again on the next run, and the notification says how many couldn't be backed up and how many sit in the server's trash (restore them there to keep them). An answer of "already have it" to an upload is checked with the server before it is trusted.
- **Your existing backup is checked once.** The first backup run after this update asks the server about everything earlier versions noted as backed up (quick: the checksums are kept) and corrects the notes; files that turn out not to be safely on the server are backed up again or reported.

### Changed
- **The mini map in a photo's details is off until you switch it on** (Settings > Privacy and security > Map in photo details). It used to load by itself when you opened the details, which told the map provider your IP address and where the photo was taken. The Map screen, which you open yourself, is unchanged.
- **Tap the tab you are on to go back to the top** of Photos, Search (your search stays) and Library, also on the side rail and when using ImmichCtrl without a server.

### Security
- **Plain http only on your own network.** A new server address on `http://` is accepted only at a private address (your home network or VPN, or this phone); for an address on the internet ImmichCtrl asks for https. An address you saved earlier keeps working and shows a clear warning.
- Connections use TLS 1.2 or newer.
- A copied API key is taken off the clipboard again after a minute, and keyboards are asked not to learn from what you type in the app's fields.
- The list of albums kept on the phone is only ever stored encrypted; if the phone's key storage isn't available, ImmichCtrl says so instead of saving it readable.
- Releases are now also signed with APK Signature Scheme v3, and every build checks the app's permissions, its libraries for known vulnerabilities (Guava was raised to a fixed release), that the app writes nothing to the system log, and runs the unit tests. Updates install over earlier versions as before.

### Fixed
- **Turning the phone no longer resets the page you are on.** On wide screens (the side rail) and back, every page keeps its place, its scroll position and what you typed.
- The example address on the sign-in screen uses 192.168.0.x.

## v0.20.2 (2026-12-15)

Checked on a phone (Android 17) against Immich's public demo server: signing in, the three tabs, an album, Back, large text and landscape.

### Fixed
- **Photos load on servers with many photos.** Right after signing in (or whenever the timeline was read straight from the server), the Photos tab could show "Couldn't load this — NetworkOnMainThreadException": answers bigger than a few kilobytes were read on the app's main thread, which Android doesn't allow. Every answer is now read in the background.
- **A notification or a shared photo works after Android closed the app in the background.** Opening ImmichCtrl that way after Android had ended it to free memory could ignore what it was opened for; an intent the app already handled is never taken twice.
- **Large text and display size: every tab fits.** The selected tab's label now gives way (it is left out when it doesn't fit whole) instead of pushing the last tab out of the bar; the bar no longer adds a second side margin. The tab keeps its name for TalkBack.
- **Library at large text:** a tile's name ("Recently added", "Locked folder") wraps to a second line instead of being cut off.
- **Settings switches show their whole explanation** instead of cutting it after three lines.
- **Empty and error messages stay clear of the tab bar** and scroll when they don't fit (large text, landscape).
- **Landscape: nothing sits under the navigation buttons or the camera cutout.** The background still runs edge to edge.
- **Quick double Back can't leave an empty screen** (Back is ignored while a screen is still opening, and never closes the first one); also for cancelling "Add account".
- **No "save password?" prompts for keys and PINs.** Other apps' autofill services are no longer offered the API key, a shared link's password or a locked-folder PIN to save as if it were a login.

### Documentation
- README: ImmichCtrl bundles no fonts (it uses your phone's), so the font licence note and the unused licence files are gone.

## v0.20.1 (2026-12-15)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **The floating tab bar sits lower.** It is now 12 dp above the navigation bar instead of 28 dp, so it sits closer to the bottom edge and covers less of the screen. Everything that floats above it (buttons and pop-up messages) and the room left at the end of lists move down with it, so the gaps stay the same.

### Documentation
- README: the Ctrl series table now lists DiagCtrl, the new offline phone test and report app. Docs only; the app itself is unchanged.
- README: the Ctrl series table now lists AuthCtrl, the new offline two-factor authenticator (TOTP, HOTP, Steam, Yandex and mOTP codes in an encrypted vault, with Aegis-compatible backups). Docs only; the app itself is unchanged.

## v0.20.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **A hidden easter egg.** A memory from exactly one year ago gets confetti when it opens in the story view.

### Changed
- **System fonts only.** The app no longer bundles its own fonts: numbers, IDs and other fixed-width text now use your phone's built-in monospace font, and everything else uses the system font as before. The app is a little smaller too.

## v0.19.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **New look: Ctrl Tonal.** The background glows are gone. Every screen is built from deep, dark tones in one colour family (soft light ones in light mode), with cards as solid rounded blocks one tone above the background instead of glass.
- **Colours follow your wallpaper.** With "Colour from wallpaper" on (the default), the background, cards, text tones and accent all come from your wallpaper. Turn it off in Settings and the same tones are worked out from the app's own colour instead.
- **Buttons and the selected tab** use the accent: main buttons are filled with it, and the selected tab sits on a soft pill of a deeper accent tone instead of a white (or black) pill.
- **Stronger blur** on the floating tab bar: what scrolls under it is blurred more, and the bar is more see-through. "Reduce transparency" in Settings still makes it solid.
- **Switches** are one solid accent colour when on (no more two-colour gradient).

## v0.18.0 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **New look: Ctrl Island.** Cards and settings lists now sit in frosted-glass islands with rounded corners and a thin edge, over a true-black (or light) background with soft glows in two colours. Text inside cards keeps clear of the edges.
- **New app icon.** A drawn stack of photos on a tile that follows your phone's theme: light in light mode, dark graphite in dark mode. With themed icons turned on, it takes your system colours like the other icons.
- **Reduce transparency** (Settings): turns the glass into solid panels and switches off the blur, if you find it easier to read or want to save a little battery.

### Changed
- **Colours from your wallpaper are now on by default.** The accent and the second glow colour come from your wallpaper (Material You). To keep the app's own violet, turn off "Colour from wallpaper" in Settings; if you had turned it off before, it stays off.
- **Switches** run from the accent into the second colour when on, the knob is white and springs across, and the phone gives a light tick when you flip one.
- **Tab bar**: the floating tab bar is frosted glass that blurs whatever scrolls under it, and the selected tab is a soft tint of the accent instead of a solid white (or black) pill.

## v0.17.3 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The status bar stays black while you look at photos and videos.** The tinted, glowing strip of the main screens was drawn over the top of the viewer, memories, slideshows, the video trimmer and photos opened from other apps; these now have a plain black status bar.

## v0.17.2 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Text and icons are readable again.** The previous version made screen backgrounds see-through to show the glow, and on those screens text and icons without their own colour, such as screen titles, list names and top-bar icons, fell back to black on the dark background. They use the theme's text colour again.
- **No more bright blocks in lists.** Every row drew its glow past its own edges, so the rows stacked their glow on top of each other and the top of a list showed a bright, hard-edged block of colour. Each row now draws only its own part of the glow, so the glow looks the same as on the rest of the screen.
- **Labels above the big number are no longer cut off.** The first and last letters of the small labels at the top of the main card (for example the label on the left and the sort order on the right) were clipped by the card's rounded corners, left over from when the card had a box.

## v0.17.1 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The glow on every screen.** Screens, top bars, tab rows and the lock screen used to paint a plain background over the accent glow, so it only showed on some screens, or only behind the status bar. They now draw the same glow, lined up with the rest of the app, so it looks the same everywhere and nothing shows through when a list scrolls under a top bar.
- **A softer status bar over pictures.** The layer behind the clock is now slightly see-through (92%), so over a backdrop or artwork it reads as a soft shade rather than a solid band, while text that scrolls under it stays hidden.

## v0.17.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **The status bar follows the theme.** The strip behind the clock and icons now shows the app's soft accent glow over its background instead of plain black (or white), and lists scroll softly under it instead of stopping at a hard edge.

## v0.16.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **Your phone's own font.** All text now uses your phone's system font (Roboto, or the font your phone maker uses) instead of the bundled Instrument Sans, so the app matches the rest of your phone. Numbers and code keep JetBrains Mono. The app is a little smaller because it no longer carries its own font.
- **A floating tab bar.** The tab bar at the bottom is now a rounded pill only as wide as its tabs, centred, slightly see-through with a soft shadow and no outline. The selected tab is a round white pill (black in light mode) with its name; the others show just their icon.
- **A smaller tab title.** Each tab's title is now 24-point semibold instead of the big bold heading, and sits right under "ImmichCtrl", so lists start higher on the screen.
- **Icons in small tiles.** Icons in lists and settings sit in small rounded grey tiles, and grey icons are drawn in the text colour so they're easier to see.

## v0.15.1 (2026-12-02)

Built and checked by CI only: not yet run on a phone when it was published.

### Fixed

- **"Colour from wallpaper" now reaches every control.** With the switch on, standard controls such as loading spinners, text cursors and selections, sliders and date or time pickers also take your wallpaper's colour instead of staying in ImmichCtrl's own colour.

## v0.15.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Colour from wallpaper.** A new switch in Settings, "Colour from wallpaper", lets ImmichCtrl use your wallpaper's colour (Material You) as its accent instead of its own, for the glow, switches, highlights and anything else in the accent colour. It's off by default; black, white and the rest of the look stay the same.

### Changed

- **No more boxes.** Lists, settings groups, cards and stat tiles no longer sit in grey boxes: everything is straight on the background, separated by spacing and thin lines, like AdCtrl.
- **The big card at the top is no longer a coloured box.** Its big number and text now sit straight on the background in white (black in light mode), with the accent kept for highlights.
- **A simpler header.** The top of each tab shows "ImmichCtrl" small and grey instead of the capitalised wordmark.

## v0.14.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **A new look: Pulse.** ImmichCtrl gets the calmer, more modern design that AdCtrl got first, replacing the violet "Signal" look. Dark mode is now pure black with deeper, borderless cards; light mode is a soft cool white. Dark or light still follows your phone.
- **A colour of its own.** ImmichCtrl's accent is now violet instead of violet, so each Ctrl app is easy to tell apart while they all share the same look.
- **A soft glow.** A faint violet glow sits behind the top of the screen.
- **The selected tab is a white pill** (black in light mode) in the tab bar, instead of a violet one.
- **Rounder controls.** Switches, chips, small buttons and the profile picture are now fully round.
- **A new font.** Text uses Instrument Sans instead of Space Grotesk, and small labels use it too instead of a monospaced font, so the app reads more calmly. Section names are no longer in capitals.
- **Cards no longer have outlines**; they stand out from the background by their colour alone.

## v0.13.2 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **"Forgot PIN?" now asks for your phone's screen lock.** Before, anyone holding your unlocked phone could tap "Forgot PIN?" on ImmichCtrl's lock screen and reset it, which signs out every account and removes the offline albums, cached photos and backup history. Now the reset first asks for your phone's own PIN, pattern, password or fingerprint. If you cancel or it fails, nothing is removed. If your phone has no screen lock at all, the reset works as before. The warning about what gets removed is unchanged.

### Fixed

- **"Remove location when sharing" now also covers HEIC photos.** Phones that take HEIC photos (many do by default) shared the original with the location still inside, even with the switch on. Now such a photo is sent as Immich's JPEG preview without any location, the same way a photo whose location couldn't be removed already was. JPEG, PNG and WebP photos are sent as before, with only the location taken out. The switch's description in Settings says this now.
- **Photos only on this phone lose their location too.** With "Remove location when sharing" on, photos that weren't backed up yet were shared exactly as they are, location included. Now a copy without the location is sent: JPEG, PNG and WebP photos have it taken out, and HEIC and other photos are sent as a JPEG copy made on the phone (at most 4096 pixels on the long side). If the location can't be removed for sure, the photo isn't shared and you see an error. Videos are still sent as they are.
- **One unreadable photo no longer stalls the backup.** If a photo or video on the phone couldn't be read while it was being backed up (deleted or moved in the meantime, no longer readable, or its size changed), the backup treated that as a lost connection: it stopped and tried again later, and stopped at the same file every time, so newer photos were never backed up. Now that file counts as "couldn't be uploaded" and the backup carries on with the rest. The same goes for a shared photo that can't be read: it's counted as failed instead of being retried forever.

### Changed

- **Smaller app.** The release build no longer keeps all of the map library's code untouched, so unused parts of it are left out of the APK. The mini map and the Map screen should work as before; this needs a check on a phone.

## v0.13.1 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Removed

- **The app's own log.** Settings → Connection and help → Logs is gone, with its Copy, Share ("ImmichCtrl log") and Clear buttons. Behind it, ImmichCtrl no longer keeps a running list in memory of what it does (connections, sync, backups, offline albums, trimming, sharing, failed server requests, admin alerts), and test builds no longer copy those lines to Android's system log. The settings group that held it is now called **Connection** and only has Networking.
- **All logging in release builds.** The release build now also strips warning, error and other log lines (until now only verbose, debug and info lines were stripped), including any from libraries.

Errors you see in the app (messages, notifications, failed backups) are shown exactly as before. Nothing else changes.

## v0.13.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **ImmichCtrl in French and German, following the phone's language.** When your phone is set to French or German, every screen, message and notification of ImmichCtrl now appears in that language (French with "vous", German with "du"), next to the English and Dutch it already had. ImmichCtrl also now tells Android which languages it has, so Android's per-app language setting (Settings › Apps › ImmichCtrl › Language) offers English, Dutch, French and German. Names of products and formats (Immich, OAuth, Cloudflare Access, HEIC, OCR…) and the folder names Pictures/ImmichCtrl and Movies/ImmichCtrl stay as they are. Translated by Claude, not yet checked by a native speaker or run on a phone.

## v0.12.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Signed-in devices.** You (tap your profile picture) now has **Signed-in devices**: every phone, browser and app that is signed in to your Immich account with a password or OAuth, with the device and its system, when it was last active, the app version and when the sign-in was made and runs out. The device you're holding is marked "This device". Tap the sign-out icon next to another device to sign just that one out, or **Sign out all other devices** to sign out everything except this phone; both ask first. When ImmichCtrl itself signs in with an API key it isn't in the list (API keys aren't sessions), and the button then says "Sign out all devices". Uses Immich's sessions API (`GET /sessions`, `DELETE /sessions/{id}`, `DELETE /sessions`), which every supported server has. Built by CI only; not yet run on a phone.
- **API keys.** You → **API keys** lists the keys other apps and scripts use to reach your account, with what each may do and when it was made. The plus button makes a new key: give it a name and either allow everything or tick exactly the permissions it gets (Immich's own permission names, grouped). The new key's secret is shown once, with a **Copy key** button; Immich never shows it again and ImmichCtrl doesn't store it. While it's on screen the app hides it from screenshots, and the copy is marked as sensitive so Android keeps it out of the clipboard preview. Tap a key to rename it, change its permissions or delete it. The key ImmichCtrl itself signs in with is marked, and deleting it warns you that the app will stop reaching your server. An older server that doesn't know one of the ticked permissions refuses the key with a message instead of making it. Built by CI only; not yet run on a phone.
- **Notifications inbox.** You → **Notifications** shows what your server has told your account: failed backups and jobs, album invitations and updates, and messages from the administrator, newest first, with unread ones marked and the number of unread ones on the You page. Tapping one marks it as read, and opens the album when it's about one. You can mark everything as read, delete a single notification or delete them all (they're removed from the server for good, on all your devices). This is an inbox you open yourself: ImmichCtrl doesn't add push or status-bar notifications for it. On an Immich version without an inbox the row is left out. Built by CI only; not yet run on a phone.
- **Hide, show or merge several people at once.** In Library → People, long-press a face (or tap the new tick button at the top) to start selecting, then tap everyone you mean. The eye button hides them all in one go, or shows them again when you're on the Hidden list; the merge button (two or more selected) asks which person to keep and folds the others into that one, who keeps their name, birthday and cover face. Back or the cross leaves selecting. Hiding and merging one person from that person's own page worked before and still does. Uses Immich's bulk people update (`PUT /people`) and merge (`POST /people/{id}/merge`, falling back to the newer `POST /people/merge` on servers that no longer have the old address). Built by CI only; not yet run on a phone.
- **Uploads at the same time.** Backup → Rules → **Uploads at the same time** lets backup send 1 to 4 photos or videos at once (1, one after another, is still the default). More at once is quicker on a fast connection to your server and uses more battery and memory. If the connection drops, the uploads still waiting stop at once and the backup carries on later where it was, as before.
- **Finer backup rules.** The same new Rules group has three more choices, which apply to automatic backup and to **Back up now**: **Videos only on Wi-Fi** (shown when backup may use mobile data: photos go over mobile data, videos wait for a connection that isn't metered and are sent by the next run on Wi-Fi), **Skip large videos** (leave videos over 100 MB, 250 MB, 500 MB, 1 GB, 2 GB or 4 GB on the phone) and **Only what was taken since** (a date; older photos and videos aren't backed up). The "to back up" count follows the size and date rules. Photos you pick and upload yourself, and files shared to ImmichCtrl, are always sent whatever the rules say. Built by CI only; not yet run on a phone.
- **Trim videos.** A video in the viewer now has a **Trim** button (scissors) in the island. Drag the two handles to choose the piece to keep; the picture follows the handle you move, and play runs just that piece. **Save as a new video in Immich** uploads the piece as a new video dated to where it starts in the original (and at the same place, when the original has one); **Save to this phone** puts it in Movies/ImmichCtrl. The original is never changed. The piece is copied on the phone without re-encoding, so no quality is lost and it takes seconds, but a copy can only begin on a key frame: the result starts on the last key frame before the start you picked, which can be a second or two earlier. When the video is also on the phone that copy is used; otherwise the original is downloaded first into the app's cache and removed afterwards. Videos in formats that can't be copied into an MP4 say so instead. Immich has no trim of its own on the server (its editing API only knows crop, rotate and mirror), which is why this happens on the phone. It also works for videos that are only on the phone, including in **Use without a server**. Built by CI only; not yet run on a phone.
- **Back up and restore the app's settings.** Settings → **Back up and restore** saves ImmichCtrl's settings to a small JSON file in a place you pick (**Save settings to a file**) and reads one back (**Restore settings from a file**). The file holds preferences only: the grid, viewer, sharing, slideshow, album sorting, the two "Hide in…" switches, maps, server alerts, the image cache size, and the backup choices (which phone albums, Wi-Fi and charging, videos, the new rules, album sync). It never holds your accounts or anything used to sign in (passwords, tokens, API keys, custom headers, client certificates, trusted certificates), nor the app lock, its PIN or when it locks again, the locked-folder fingerprint, read-only mode, or whether automatic backup is on and for which account. Before anything is restored the app lists every setting the file would change, with its value now and after, and asks. A restore never signs you in, never trusts a certificate, never allows an address, never turns automatic backup on, never touches the app lock, and can switch "Hide in screenshots", "Hide in recent apps", "Remove location when sharing" and "Ask before moving to the trash" on but never off. Values the app can't have, and files that aren't ImmichCtrl settings files or come from a newer version, are refused. Built by CI only; not yet run on a phone.
- **ImmichCtrl in Dutch, following the phone's language.** The whole app is now translated into Dutch (Belgian Dutch, informal). There is no language setting in the app: Android picks the language from the phone, so a phone set to Nederlands shows ImmichCtrl in Dutch and every other language gets English as before. Technical names (Immich, API key permissions, HTTP, OAuth), units and the app's name stay as they are. Dates, month headings and "5 minutes ago" follow the phone's language too. Texts that used to be fixed when the app started (the tab names, the search types, album filters, sort and share choices, job names on the admin page, the names of the notification channels) are now looked up when they're shown, so they change with the phone's language without restarting the app; month headings of a timeline that is already loaded change the next time it refreshes. Built by CI only; not yet run on a phone, and the translation hasn't been read on a real screen, so a label may turn out too long for its place.

### Project

- **Checksum list regenerated without the old entries.** `gradle/verification-metadata.xml` was regenerated on CI with the fixed workflow and committed exactly as printed (its SHA-256 matches the log). It now lists only the 490 components the build downloads today; the leftovers from earlier library and build-tool versions are gone.
- **The checksum list no longer collects old entries.** The hand-started workflow that regenerates `gradle/verification-metadata.xml` used to add the new checksums to the existing file, so entries for library versions that are no longer used stayed in it. It now clears the old entries first and writes only what the build uses, and prints the file's SHA-256 so the copy that gets committed can be checked against the log. Nothing in the app changes.
## v0.11.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published. It is the first release built with the new build tools (Android Gradle Plugin 9, stricter code shrinking), so update over your installed version and check that your data and settings are still there.

### Fixed

- **Fixed before release: the app would have crashed at start with the new build tools.** ImmichCtrl uses WorkManager for its background work, and WorkManager stores its jobs in a small Room database that is created by name when the app starts. The shrinker (R8) in Android Gradle Plugin 9 is stricter than the old one and removed the constructor that needs, which makes the app stop right at launch (a known problem with Room 2.6.1 under Android Gradle Plugin 9). A keep rule for that constructor, the same one newer Room versions ship themselves, is now in `app/proguard-rules.pro`. No released version was affected: the new build tools have not been in any release. Built by CI only; not yet run on a phone.

### Changed

- **Loading a month no longer reworks the whole photo grid.** Every time one month's photos arrived while you scrolled, the app worked out every row of the entire timeline again (month headings, day headings and rows of photos, for all your years of photos) before it could draw the next frame. It now keeps each month's rows and only works out the months that actually changed; the rest are reused as they are. The resulting list is exactly the same as before, so nothing looks or scrolls differently, and selecting, dragging a selection and the fast scroller work on the same rows. It matters most in large libraries, where it removes a stutter each time a month finishes loading during a fast scroll.
- **Blurred previews are prepared off the main thread.** While a thumbnail loads, its cell shows a small blurred preview that the app works out from a short code stored with every photo. That used to be done while drawing the frame, for every new cell, which costs the most during a fast scroll through months you haven't looked at yet. A preview that was already worked out still shows at once; a new one is now worked out in the background and appears as soon as it's ready, normally one frame later, with the cell's plain grey background showing until then. The full-screen viewer is unchanged.
- **Album covers, phone folder covers and faces are drawn the simpler way.** These images (Library albums, the album picker, people and faces, the folders on the Backup and On this phone screens) used a heavier image component that composes each cell twice so it can swap in a loading colour or a fallback icon. They now use the same lighter component as the photo grid and switch the loading colour and the icon themselves. They should look exactly as before: a plain colour while loading, the image fading in, the icon when there is no image or it can't be loaded.
- **The blurred preview is no longer drawn under every loaded thumbnail.** It used to stay there for good, hidden behind the photo, so every cell of the grid was painted twice. It's now left out once the thumbnail has completely faded in over it (about a third of a second after it appears), and only for thumbnails that fill the cell and have no transparent parts. Transparent or animated images, images that failed to load and images that are still loading keep the preview underneath exactly as before, and the fade-in itself still happens over the preview.
- **Newer build tools and libraries; nothing changes in how ImmichCtrl looks or works.** ImmichCtrl is now built with the current stable toolchain: Android Gradle Plugin 8.11.1 → 9.5.1, Gradle 8.14.3 → 9.9.2, Kotlin 2.2.0 → 2.4.21 (with its Compose and serialization compiler plugins) and Compose BOM 2025.07.00 → 2026.09.00 (Compose 1.12.1, Material 3 1.4.0). The libraries move to the versions the newest Ctrl apps use: activity-compose 1.10.1 → 1.13.0, core-ktx 1.16.0 → 1.18.0, lifecycle 2.9.1 → 2.10.0, navigation-compose 2.9.1 → 2.9.8, datastore 1.1.7 → 1.3.0, kotlinx-serialization 1.9.0 → 1.13.0 and kotlinx-coroutines 1.10.2 → 1.11.0. Every other library stays on the version it had. No library was added, and the app is still Google-free (CI checks it).
- **Compiled against the Android 17 SDK.** Compose 1.12 needs `compileSdk` 37, so that goes from 36 to 37. The Android versions ImmichCtrl runs on and targets are unchanged (`minSdk` 35, `targetSdk` 36), so Android treats the app exactly as before.
- **The app is shrunk by a newer R8.** Android Gradle Plugin 9 compiles Kotlin itself (the separate Kotlin Android plugin is gone from the build files) and brings the R8 version that understands Kotlin 2.4. ImmichCtrl's own keep rules are unchanged.
- The checksums Gradle verifies every download against (`gradle/verification-metadata.xml`) were regenerated on CI for the new versions. Built and checked by CI only; not yet run on a phone.

### Security

- **The signing key is no longer available to the build.** Until now the release key and its passwords were present in the same GitHub Actions job that runs Gradle, so any build plugin or library could in principle have read them. The build job now has no secrets at all and produces an unsigned APK. A separate job, which checks out no code and runs no Gradle, signs it with `apksigner`, and then refuses to hand it on unless it is signed by exactly the certificate published in SECURITY.md and README.md and its contents are identical to what the build job made. Releases are signed with the same key and the same signature scheme (v2) as before, so updates install as usual. The app itself is unchanged by this.
- **The build checks that the published fingerprint and the enforced one are the same.** If `build.yml`, SECURITY.md and README.md ever disagree about the signing certificate, the build fails.

### Project

- **Builds no longer use a saved Gradle cache.** Builds of Ctrl apps sometimes failed with "Dependency verification failed ... from repository Gradle Central Plugin Repository", and kept failing until the caches were deleted by hand. The cause (reproduced on DateCtrl): with a restored cache Gradle still fetches the plugin files from Maven Central on every build; when Maven Central can't be reached for a moment, Gradle takes the Kotlin plugin "marker" file from the Gradle plugin portal instead, the portal serves a different file under the same name, verification rightly refuses it, and the failed run then saved that state as the cache for every later run. Now every build and the weekly code scan start from a clean Gradle home, and the plugin portal is no longer a plugin source at all (`settings.gradle.kts`): everything the build needs is on Maven Central and Google's Maven. Dependency verification itself is unchanged and as strict as before. Builds take a minute or two longer.

## v0.10.0 (2026-11-20)

**This release encrypts some of what the app stores on the phone. An older version cannot read it afterwards, so export or back up anything you need before you update (details below).** Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **The lists of your offline albums are now encrypted on the phone.** For every album you keep offline, ImmichCtrl saves a small file (`album.json`) with the album's name and, for each photo and video in it, its id on the server, when it was taken, whether it's a favourite and its file name on the phone. Those files are now encrypted with AES-256-GCM. The key is 32 random bytes kept in `data.key` in the app's private folder, itself encrypted by a key in the Android Keystore that can't be exported (in the StrongBox security chip when the phone has one). It needs no fingerprint or PIN and has nothing to do with the app lock, so offline downloads and backups keep running with the screen locked. This protects those files when they're copied off the phone; it doesn't protect against something that can already run as ImmichCtrl.
- **Moving over is automatic and can't lose an album.** The first time your offline albums are loaded after the update (in the background, when the app starts or you switch accounts), each existing list is encrypted: the encrypted copy is written next to it, saved to disk, read back, decrypted and compared with the original, and only then put in its place in one step. If anything fails, the old file stays in use and it's tried again the next time. The app reads both kinds from now on.
- **What is deliberately not encrypted, and why:**
  - *The offline photos and videos themselves* (`offline/…/*.jpg` and `*.mp4`): the image loader and the video player open them straight from their files, videos can be far too large to decrypt in memory, and they're copies of what is on your server. They are ordinary files in the app's private folder, as before.
  - *The timeline copy and the backup history* (the sync database and `backup.db`): these are SQLite databases that are searched and sorted constantly; encrypting them needs a database encryption library, which the app doesn't include.
  - *The thumbnail and preview cache and the map tile cache*: read constantly while scrolling, and downloaded again whenever needed.
  - *Photos waiting to be uploaded or shared* (`cache/incoming`, `cache/shared`): short-lived copies that the uploader reads as a stream or that other apps open, removed afterwards as before.
  - *Settings*, including the saved accounts (server address, name and e-mail; the login itself was already encrypted) and which phone albums are backed up.
  - The in-app log only lives in memory and was never written to the phone's storage.
- **If the key can't be used** (for example the Keystore lost it): an encrypted album list can't be opened, so that album is missing from Library → Offline until the key works again; its files are not deleted. New lists are saved as ordinary files, as before this update. Nothing is asked of you, and making the album available offline again downloads a fresh list.
- **Don't go back to an older version without expecting to redo offline albums.** ImmichCtrl 0.9.0 and earlier can't read the encrypted lists: they would show no offline albums (the photos stay on the phone until you remove the album or sign out). Your photos on the server are not affected, and there's nothing to export first: offline albums are copies.

## v0.9.0 (2026-11-20)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Removed

- **The home screen widgets are gone.** The "On this day" (Memories) and Random photo widgets have been removed, together with their background refreshes (every few hours and just after midnight). If you had one on your home screen, your launcher will show it as unavailable after the update and you can remove it. When the app next starts it cancels the refresh jobs the widgets had scheduled and deletes the small copy of the day's photo that was kept for the widget.
- **The "Back up photos" quick settings tile is gone.** Backups are started from the Backup screen as before, and automatic backup is unchanged. If the tile was in your Quick Settings panel, Android removes it after the update.
- The app lock description in Settings no longer mentions widgets. The **Memories** switch in Settings (On this day at the top of Photos) is unchanged.

### Changed

- **A little less work while scrolling the photo grid.** Two small things the grid did over and over are now cheaper, with nothing looking different: counting how many photos a timeline holds (asked for constantly by the grid and the full-screen viewer) is worked out once each time the timeline changes instead of adding up every month on every question, and the grid no longer looks up a text name for every row while laying out the list.

## Project updates (2026-11-19)

### Project

- **The weekly code scan no longer fails at random.** CodeQL has to watch the app being compiled, but its build could take the compiled code from Gradle's build cache instead, and then the scan stopped with "CodeQL detected code written in Java/Kotlin but this run didn't build any of it" (and GitHub mailed a failed run). The scan's build now runs with `--no-build-cache`, so the code is always compiled. No app changes, so no new version.

## v0.8.0 (2026-11-13)

Shared links keep their expiry date when you change them, and the "On this day" widget shows one memory a day.

### New

- **More expiry choices for shared links:** 90 days and 1 year, next to never, 1 day, 7 days and 30 days.
- **"On this day" widget: one photo a day.** The Memories widget now picks one memory photo per day and keeps it all day, and switches to the new day's memories a few minutes after midnight (it used to pick a different photo every 6 hours and could show yesterday's memories until the morning).
- **The widget's photo is kept small on the phone** (at most 512 pixels, in ImmichCtrl's private cache), so the refreshes during the day don't download it again. It's removed when the app lock is turned on, when you sign out and when you remove the widget.

### Fixed

- **Changing a shared link no longer changes its expiry date.** Editing a link's description, password or switches used to round its expiry to the nearest of 1, 7 or 30 days (a link valid for 6 months became valid for 30 days). Now the link keeps its own date (shown as **Keep**) unless you pick another one.
- **Oversized widget pictures are refused.** A picture larger than 20 MB from the server is no longer read into memory for the widget.

## v0.7.6 (2026-11-13)

### Security

- **Saved logins are protected by the phone's secure chip where it has one.** On a fresh install (or after clearing the app's data), the key that encrypts your access tokens, API keys and proxy headers is now created in the phone's StrongBox secure element when the phone has one, and in the normal Android Keystore otherwise. If you already use ImmichCtrl nothing changes for you: your existing key keeps working and you stay signed in.

### Performance

- **Faster start.** The first photo grid no longer waits for the image cache size setting to be read from storage on the main thread; it's read in the background when the first thumbnail is fetched. The cache keeps the size you chose in Settings.

### Project

- The Gradle wrapper download is now checked against its published SHA-256 checksum before a build runs.

## 0.7.5

### Changed

- **The admin page stops asking the server when ImmichCtrl isn't on screen.** The job queues were refreshed every 4 seconds for as long as the page was open, also with the app in the background. That now pauses when you leave the app and catches up at once when you come back, which saves battery and data.
- **Slightly smaller download.** The bundled JetBrains Mono font (numbers, readouts and labels) no longer carries the Cyrillic, Vietnamese and maths-alphabet letters ImmichCtrl never shows itself, which takes about 0.1 MB off the download and 0.2 MB off the installed app. Everything looks the same; if a name or a log line shown in that font uses one of those scripts, those letters are now drawn with your phone's own font.

## 0.7.4

ImmichCtrl now needs Android 15 or newer.

### Changed

- **Needs Android 15 or newer.** Android 13 no longer gets security updates and Android 14's end early 2027, so ImmichCtrl now supports Android 15, 16 and 17 only. On older phones the version you have keeps working, but it won't get updates.

## 0.7.3

Floating windows from other apps can no longer cover the lock screen, PIN screens or confirmations, and photos shared from other apps must really belong to them.

### Security

- **No floating windows over the lock screen, PIN screens and confirmations.** While the lock screen, choosing or changing your PIN, turning the lock off, **Forgot PIN?**, or a confirmation is showing, other apps' floating windows, such as chat heads and screen overlays, are hidden. A malicious app can then no longer lay something over a button to trick you into tapping it. This covers every delete, sign-out and "use an unencrypted connection" confirmation, and the question whether to upload photos another app shared. Floating windows show again as soon as that screen closes; the photo viewer, video player and the rest of the app are never affected. This uses a new permission, "Hide other apps' floating windows", which Android grants at install without asking.
- **Lock and PIN screens are hidden from apps that misuse accessibility** (Android 14 and newer). Only real accessibility tools, such as TalkBack and other screen readers, can read the lock screen and PIN pad; other apps with accessibility access can't see what's on them. Screen readers work exactly as before.
- **Shared and opened photos must belong to the app that sends them** (Android 15 and newer). When another app shares a photo or video to ImmichCtrl or opens one with it, Android now checks that the sending app can read that file itself, so no app can make ImmichCtrl read (and upload) something it isn't allowed to see. Sharing and "Open with" from the gallery, camera, file manager and other apps work as before.
- **Stricter handling of requests from other apps** (Android 16 and newer). Other apps can only open ImmichCtrl the way it expects: the home-screen icon, sign-in from the browser, "Open with", sharing and the Quick Settings tile keep working, and anything else is refused by Android.

### Project

- **Every library and Gradle plugin download is checked.** The build now refuses any library or plugin whose SHA-256 checksum doesn't match the list in the repo, so a changed or swapped download can't end up in the app.
- README: a **Check a download** section (the SHA-256 in the release notes and `gh attestation verify`), the new permission in the permissions table, and how to update the checksum list when a dependency changes.

## Project updates (2026-11-05)

### Project

- **Releases can be checked against this repo.** Each release now carries a signed build provenance attestation (made by GitHub with Sigstore) that ties the APK to this repo's build workflow and the tagged commit, and the release notes list the APK's SHA-256 checksum.
- **Tighter build workflows.** Every workflow starts with no permissions and each job gets only what it needs; only the release job can write, and only to publish the release and its attestation.
- **New security checks on GitHub:** zizmor checks the workflows for security problems on every workflow change, and CodeQL scans the app's code every week and on every app change (results in the Security tab; it never blocks a release).
- **New manual workflow** that records the SHA-256 of every library and Gradle plugin the build downloads, so the build can refuse anything that has been changed or swapped. No app changes, so no new version.

## 0.7.2

Redirects can no longer send your password or uploads to another server or move you to plain HTTP elsewhere, maps only load over https, and video playback stays private.

### Security

- **Plain HTTP only to the servers you chose, even after a redirect.** Before, once a plain-HTTP connection to your server was allowed, your server (or something pretending to be it on the network) could redirect a request to plain HTTP on a completely different address and ImmichCtrl would follow it. Now every plain-HTTP step of a redirect has to be one of your own server addresses (your public or home address, after you accepted the HTTP warning); anything else is blocked with "Blocked an unencrypted (HTTP) connection". Redirects within your own server, HTTPS redirects and the switch between your home and public address work as before.
- **Your password and uploads never follow a redirect to another server.** Some redirects make the app send the same request again, including what's in it: your password when signing in, a PIN, or a photo being uploaded. ImmichCtrl already removed your login and proxy headers on a redirect to another address, but the contents still went along. Such a redirect is now refused with "Blocked a redirect that would have sent your data to …". Redirects to the same server keep working, including a server that moves you from http:// to https:// on the same name.
- **Maps only load over https.** The map library downloads its styles, tiles, fonts and icons with its own connection, which didn't go through ImmichCtrl's checks. It now gets a connection that only allows https, also for redirects, so a map style can never load parts of the map over plain HTTP. Maps from Immich's own tile server (`tiles.immich.cloud`) and other https map styles work as before.
- **Other apps can no longer change how ImmichCtrl is optimised.** A small component from Android's build tools let any app tell ImmichCtrl to write or skip its start-up speed profile. ImmichCtrl doesn't need it, so it is gone; the app starts just as fast.

### Privacy

- **No playback diagnostics are handed to Android.** The video player used to report playback details (such as the video format, buffering and errors) to Android's own media diagnostics service, which can pass them on to Google when the phone shares usage and diagnostics data. This is now turned off, so no playback diagnostics are handed to Android. Videos play exactly as before.

## 0.7.1

Four permissions ImmichCtrl never used are gone, and release builds no longer keep library debug logging.

### Privacy

- **No more location or Wi-Fi permissions.** The map library ImmichCtrl uses added the location permissions (for a "my location" dot) and the Wi-Fi state permission. ImmichCtrl's maps only show where your photos were taken and never asked where you are, so all three are now removed. Android no longer lists location or Wi-Fi under ImmichCtrl's permissions. Photo locations from your backups are unaffected (they use the separate photo-location permission).
- **The old fingerprint permission is gone.** `USE_FINGERPRINT` is only used by Android 8 and older; fingerprint unlock for the app lock already uses the current biometrics permission, so it works as before.
- **No debug logging in release builds.** Debug, verbose and info messages from the libraries ImmichCtrl uses are now stripped from the app, so nothing about your server or photos can end up in the phone's system log. ImmichCtrl's own log (Settings → Logs) stays in the app as before.

### Project

- The build now checks that the Gradle wrapper is an official Gradle release, and fails if any Google Play services, Firebase, ML Kit, Play Core or Tink library ever ends up in the app.
- `.gitignore` also covers signing-key property files, `.p12` keys, `local.properties` in any folder and `google-services.json`, so they can't be committed by accident.
- README: every permission in the app is now listed with what it's for, and the Ctrl series list now has all 28 apps.

## 0.7.0

ImmichCtrl can now be used as the phone's gallery without an Immich server.

### New

- **Use without a server.** The sign-in screen has a new **Use without a server** button. ImmichCtrl then shows the photos and videos stored on the phone: a **Photos** tab with everything, newest first and grouped by date, and an **Albums** tab with the phone's folders (Camera, Screenshots, WhatsApp and so on). Photos open in the full viewer with zoom, video playback, details, sharing and deleting.
- **Photos from other apps** (a file manager or a chat) also open in ImmichCtrl when there's no server.
- **Sign in later:** the cloud button at the top of Photos and Albums signs in to an Immich server; ImmichCtrl then switches to the full app with your server's timeline, and your phone photos keep showing as before. Signing out of every server brings back the phone-only gallery.
- The profile picture opens Settings while there's no server, with the app lock, viewer, slideshow and grid options.

### Changed

- **Upload is only offered when you're signed in** to a server, in the viewer and in phone albums.
- **Settings hides server-only options** (timeline sync, networking and logs) while there's no server.

## Project updates (2026-11-03)

### Project

- **README:** the Ctrl series list now links to ChatCtrl, the Matrix chat app in the series. No app changes, so no new version.
- **README:** the Ctrl series list now includes SumCtrl, the offline calculator, unit converter and work-tools app. No app changes, so no new version.

## 0.6.3

Safety fixes from a security review, plus clearer shared-link options and a beginner-friendly project page.

### Security

- **Offline albums only save files inside the album's own folder.** A photo id from the server is now checked before it's used as a file name, so an unexpected id can never write outside the offline album's folder on your phone.
- **Other apps can no longer ask ImmichCtrl to open arbitrary screens.** ImmichCtrl's main screen can be started by any app; it now only accepts the requests its own widgets and notifications send (a memory, a photo, Backup or the admin page), and ignores anything else. Opening a photo this way still shows only what your signed-in account can see, and nothing opens while the app lock is up.

### Changed

- **The shared-link dialog says who can see the link.** When you create or edit a shared link, the dialog now says that anyone with the link can open it without signing in, that a password or an end date limits who sees it, and that "Show photo details" also shares where the photos were taken.

### Project

- New **SECURITY.md**: how to report a security problem privately, which versions get fixes, and the release signing key's fingerprint.
- New **issue forms** for bug reports and feature requests on GitHub, with a reminder to remove server addresses, passwords and API keys first. Blank issues are off, and security problems are pointed to the private report form.
- README: clearer install steps for first-time GitHub users (which file to tap under **Assets**), a new **Is it safe to install?** section with the signing fingerprint and every permission explained, a **How ImmichCtrl is made** section, a note that ImmichCtrl isn't affiliated with the Immich project or FUTO, the full Ctrl series list, and the empty Screenshots section removed.

## 0.6.2

### Fixed

- **Popup menus no longer show a grey box.** The menu that opens when you tap your profile picture on the **You** page (**Choose a new picture** / **Remove picture**) was drawn with Android's default shadow, which showed up as a grey, square-ish edge around it, most visibly in light mode. It's now a flat Ctrl / Signal panel: the card colour (white in light mode, graphite in dark mode), 16dp rounded corners, a thin border and no shadow. Its text uses the normal text colour, with grey for icons and disabled items. This is the only popup menu in ImmichCtrl; any menu added later gets the same look. Nothing changes in what the menu does.

## 0.6.1

### Fixed

- **No more crash when leaving the app during a timeline sync.** Switching accounts, signing out, or the app locking while the timeline was still syncing could make ImmichCtrl crash, or quietly create an empty copy of the timeline again right after it was closed. A sync that is stopped now ends cleanly and straight away, and the copy on the phone is only touched while it's open.
- **Signing out always removes the timeline copy.** If you signed out while the copy was still being opened or synced, its file could be left on the phone. It is now deleted once the sync has stopped, every time.
- **Signing out or "Forgot PIN?" finishes even when the screen closes.** Clearing an account's offline albums, cached photos and timeline copy kept going only while the screen you signed out from stayed open; it now always runs to the end.
- **Reset sync waits for a running sync** before emptying the copy, so the two can't write over each other, and a sync asked for meanwhile (pull to refresh, a live update) still runs afterwards.
- **Settings › Timeline sync no longer shows a stale status** (for example "Syncing…" or an error) from an account you just switched away from, and a sync stopped on purpose is no longer shown as "Last sync failed".
- **Months don't stay empty after an account switch.** A month that was loading from the phone's copy while it closed now loads again from the server instead of staying blank until you pull to refresh.
- **Fingerprint prompt on the lock screen** is no longer opened while the app is closing (Back on the first screen or swiping it away with "Lock again" set to immediately), which could crash the app on some phones.
- **Live updates** no longer risk a crash when the connection drops at the same moment as the app goes to the background.
- **A failure in a background task** (sync, live updates, clean-up after signing out) is now written to the in-app log instead of closing the app.

### Security

- Removed WorkManager's debugging receiver from the app, so nothing outside ImmichCtrl can ask it about or poke at its background jobs.

### Changed

- Internal cleanup: removed an unused setting key from the timeline copy.

## 0.6.0

### New

- **Timeline sync.** On Immich 2.x and 3.x servers, ImmichCtrl now keeps a copy of your timeline on the phone using Immich's sync stream, the same way the official app does. The first time, it downloads the list of your photos and videos (not the photos themselves) in the background; after that only what changed comes down. Photos, Favourites, Archive and your albums then open straight from the phone, with no waiting for each month to load, and fast scrolling through a big library no longer pauses on months that haven't loaded yet.
- **What's kept:** your own photos and videos, partners' photos (for partners you show in your timeline), photos in albums shared with you, which photos are in which album, stacks, and the date, place, size and file name shown on thumbnails and in the viewer. Nothing from the locked folder is ever kept on the phone; a photo moved into it disappears from the copy. Trashed photos are left out of the timeline as before.
- **It stays up to date by itself:** a sync runs when the app opens or comes back to the foreground, when you pull to refresh (the spinner stays until the sync is done), when live updates say something changed on the server (a new upload, an edit, a deletion, an album change from another device), and after you favourite, archive, delete, restore or add photos to an album in the app. Each sync only downloads changes since the last one, and is picked up where it stopped if the connection drops.
- **Settings › Timeline sync** shows what the sync is doing (downloading the first time with a running count, syncing changes, or how many items are synced and when), with **Sync now** to sync straight away and **Reset sync** to delete the copy on the phone and download it again from scratch (after a confirmation). Your photos on the server aren't touched by either.

### Changed

- **Large libraries use little memory while syncing:** the sync stream is read one line at a time and saved in batches of 1,000 items, each in one database write, and every saved batch is confirmed to the server straight away, so an interrupted first sync doesn't start over.
- If the server asks for a fresh start (for example after the phone was away for more than 30 days, or the server's sync data was reset), ImmichCtrl clears its copy and downloads it again by itself. A new sign-in to the same account starts a new copy too, because the server keeps sync progress per sign-in.
- **Older servers and API keys keep working as before.** Immich only allows the sync stream for email/password and OAuth sign-ins, so accounts added with an API key, servers older than Immich 2, and servers that refuse the sync stream load the timeline month by month like 0.5.0 did; Settings › Timeline sync says so. Until the first sync has finished, the timeline also loads month by month, so nothing is blank while it downloads.
- People, tags, a partner's own page, the trash, the locked folder and Recently added still come straight from the server. Album contents come from the phone's copy on Immich 3; on Immich 2 albums still load from the server.
- **Signing out deletes that account's timeline copy** along with its offline albums and cached photos. The copy is never included in phone backups or device transfers.

## 0.5.0

### New

- **Light mode that follows the device theme.** ImmichCtrl now switches between the dark Ctrl / Signal look and a new light one ("Signal Light") by itself, whenever you switch your phone's dark theme on or off, including on a schedule or at sunset. There is no setting for it inside the app, and wallpaper colours (Material You) are still not used.
- **Signal Light colours:** a warm off-white background (#F5F5F1), white cards and sheets with light grey hairline borders, near-black text and grey secondary text. Accent fills (the selected tab, main buttons, switches that are on, the You page card, filled PIN cells, selected photos) keep the same violet (#B48CFF) with dark content. Violet text and icons (the slash in IMMICH/CTRL, "on" statuses, links, focused text fields, the fingerprint key, Library shortcut icons, text buttons in dialogs) use a deeper violet (#6A3BDB) in light mode so they stay readable on white.
- **Status and navigation bars** match the background in both modes, with dark icons in light mode and light icons in dark mode.

### Changed

- **Every screen works in light mode:** Photos, Search, Library, albums, people, places and the map, shared links, partners, tags, folders, trash, the locked folder, backup and Free up space, sign-in, Settings, the You page, Networking and logs, and server administration. The same goes for the floating tab bar (white at 92% with a grey border), switches (light grey track and grey knob when off), progress bars (light track with a near-black fill, violet for storage), text fields, dialogs, bottom sheets and menus.
- **The lock and PIN screens** follow the theme too: white keys with a light grey border, empty PIN cells with a grey outline, and the same violet lock badge and filled cells.
- **Maps** (Map, Places and the small map in a photo's details) use the server's light map style in light mode and its dark style in dark mode.
- **Notifications** for backup, offline albums and server alerts are tinted with the ImmichCtrl violet: the deep violet in light mode, the bright one in dark mode.
- **Home-screen photo widgets** use a light grey placeholder behind the photo in light mode (dark grey in dark mode).
- **Profile pictures without a photo** keep Immich's avatar colour, stronger in light mode, with the initial in near-black so it stays readable.
- Captions and badges drawn over photos (memories, video length, stack count, favourite and backup icons, the selection box) stay white on a dark shade in both modes, so they're readable on any photo.

### Kept dark

- **The photo viewer, slideshows, memories, "Open with ImmichCtrl" and the editor stay dark in light mode as well**, with light status bar icons while they're open, so photos and videos are seen on black without a bright frame. Their sheets (details, faces, "more" menu) are dark too. Everything else follows the phone.

## 0.4.0

ImmichCtrl gets the new Ctrl / Signal look shared by every Ctrl app: near-black, one violet accent, hairline borders and two new typefaces. Only the look changes; every screen, feature, setting and gesture works as before.

### Changed

- **New colours, dark only.** The background is now near-black (#08080A), cards and sheets are a slightly lighter graphite (#141417) with a thin border instead of tints and shadows, text is off-white, and everything that's "on", selected or the main action uses one violet accent (#B48CFF) instead of periwinkle. The status and navigation bars match the background and always use light icons.
- **New fonts.** Space Grotesk for all text and headings, JetBrains Mono for numbers, counts, dates in the timeline, server addresses and section labels. Both fonts are built into the app (no font downloads, nothing from Google). The home-screen photo widgets use Space Grotesk too.
- **New header on Photos, Search and Library.** The top of each tab now shows the IMMICH/CTRL wordmark on the left and a square profile button (44dp, rounded corners) on the right, with a small violet square in its corner while you're signed in. Tapping it still opens the You page; long-pressing it on Photos still toggles read-only mode. On Photos, the backup button is a matching square button (violet when backup is on, a progress ring while backing up) and a small label above the big "Photos" title says whether backup is on, off or running.
- **Pushed screens** (albums, people, places, settings, backup and so on) have a square back button and the title next to it, without a coloured bar behind.
- **Floating tab bar.** The bottom tabs are a floating bar with rounded corners and a thin border, 20dp from the screen sides and a little higher above the gesture bar. The selected tab is a violet block with its icon and name; the other tabs show only their icon. The frosted-glass blur is gone. On tablets the side rail uses the same colours.
- **Photo grid.** Thumbnails now have small rounded corners (6dp) with the 2dp gaps kept, including at the screen edges. Day headings are in small uppercase mono type. Selected photos get a violet outline and a violet square tick instead of a round check, and the month bubble while dragging the fast scroller is a violet rounded rectangle.
- **Albums as cards.** In Library, album covers sit in bordered cards with the name underneath and the item count, owner and date in mono type. The list view uses the same cards as rows. Library's shortcuts (Favourites, People, Places and the rest) are bordered tiles with a violet icon, "Available offline" albums are plain rows with a status and a small square dot, and the album count is shown next to "Albums".
- **Memories** on Photos have 22dp rounded corners and a thin border.
- **Viewer and slideshow controls.** The floating controls at the bottom of the photo viewer, the video seek bar, the selection bar and the slideshow controls are solid graphite panels with a thin border and rounded corners instead of blurred glass pills. The viewer's back button is a square button, the time and place line under the date uses mono type, and slideshow progress bars are violet.
- **Switches.** Every switch is the series' rounded-rectangle switch: violet with a dark knob when on, dark grey with a grey knob when off. Screen readers still announce them as switches.
- **Settings and You.** Groups of settings have small uppercase section labels and sit in bordered cards, with a thin line between rows and plain grey icons. The You page shows your picture (or your initials on violet) in a rounded square next to your name and server address, a violet card with your photo and video count, and a violet **Support ImmichCtrl** button at the bottom above the "GOOGLE-FREE · TELEMETRY-FREE · ARM64" line. Storage bars are thicker (6dp) and violet.
- **App lock.** The lock screen has a violet rounded-square lock badge, a "VKNXWORKS · CTRL" label, a large title and square PIN cells (violet when filled). The keypad is a full-width 3-column grid of rounded keys in JetBrains Mono, with a violet-outlined fingerprint key bottom-left (when fingerprint unlock is on), 0 in the middle and delete on the right. With fingerprint on and a PIN of a different length than usual, an **OK** button appears under the keypad. **Forgot PIN?** is still below. The PIN, fingerprint and lockout behaviour is unchanged. The PIN setup and change screens use the same keypad.
- **Dialogs, sheets and text fields.** Dialogs and bottom sheets are graphite with 26dp rounded corners and a thin border. Text fields (sign-in, search, album search, comments, descriptions, Networking and the edit dialogs) are graphite boxes with a thin border that turns violet, with a violet cursor, while you type.
- **Buttons.** Main buttons are violet blocks with dark text and rounded corners (56dp tall) instead of round pills; secondary buttons (such as **Sign in with OAuth** and **Stop** in Backup) are graphite with a thin border. Empty-screen messages use a rounded-square icon badge and the same main button.
- **Avatars and faces** (people, partners, album members, the viewer's "whose photo" chip) are rounded squares instead of circles. Video length and stack count badges on thumbnails use mono digits.
- **Sign-in** shows the IMMICH/CTRL wordmark and a "VKNXWORKS · CTRL" label above the title.

### Removed

- **Settings › Appearance** (the **Theme** choice of Follow system, Dark, Light or Pure black, and **Use wallpaper colours**) is gone, because the Ctrl / Signal look is dark only with one accent. Whatever you had chosen is kept in your settings but no longer changes the colours, so if you used the light theme or wallpaper colours, ImmichCtrl now shows the dark Signal colours.
- The Manrope font is no longer included; Space Grotesk and JetBrains Mono replace it. Their licences (SIL Open Font License 1.1) are included in the app and the repository.

## 0.3.17

### Fixed

- **ImmichCtrl now asks for permission to show notifications when it needs it.** On Android 13 and later an app has to be allowed to show notifications, but ImmichCtrl only asked when you turned on automatic backup. Server alerts for admins (on from the start), **Back up now**, uploading photos from this phone or shared from another app, and saving albums offline all show notifications, and on a fresh install they were silently dropped, including the progress notification that keeps long backups and downloads running. ImmichCtrl now asks once, by itself, when the main screens show with automatic backup or server alerts on, or the first time an upload or offline album starts, and never nags again after that.
- **The server alerts switch tells the truth.** While notifications are blocked, **Notify me about the server** in **Settings > Notifications** no longer shows "on". A **Notifications are off** row says so, with an **Allow** button; turning the switch on asks for notifications too.
- **Allow works even after you've said no.** The **Notifications are off** warning on the **Backup** screen used to ask Android again, which does nothing once you've refused twice. **Allow** now shows Android's dialog while Android still offers it, and otherwise opens ImmichCtrl's notification settings. Coming back from there updates the Backup and Settings screens straight away.
- Showing Android's notification dialog or settings no longer locks the app when you come back to it.

## 0.3.16

### Fixed

- **Fingerprint unlock works again after you leave the app.** Once you'd left ImmichCtrl with the back gesture or by swiping home, the lock screen no longer asked for your fingerprint when you came back, and tapping **Use fingerprint** could do nothing either; only the PIN worked until the app was force-closed. The fingerprint prompt was asked for while ImmichCtrl was still going to the background or coming back on screen, the phone dropped it without answering, and the lock screen only asked once per lock. Now the prompt only opens once ImmichCtrl is fully back on screen, a prompt that never answered can't block the next one (tapping **Use fingerprint** always opens a fresh one), and the lock screen offers your fingerprint again every time you come back to it. The same applies to the prompt for turning on fingerprint unlock in **Settings** and to the one-time screen-lock check after updating from the old app lock.

### Security

- **A prompt that never answered can no longer keep the app lock from engaging.** While the phone's screen-lock prompt is open (for example the one for leaving read-only mode), leaving ImmichCtrl doesn't lock it right away, because that prompt can open the phone's own screen-lock page. If the phone dropped such a prompt without answering, ImmichCtrl still treated it as open, so the next time you left the app it didn't lock as soon as you left. Now an unanswered prompt stops counting after a minute and a new prompt always replaces it. Time away during a prompt is still counted as before.

## 0.3.15

### Security

- **The app lock now also counts time away while an unlock prompt is open.** When you left ImmichCtrl while the phone's fingerprint or screen-lock prompt was showing (for example the one for leaving read-only mode), the time you were away wasn't counted, so ImmichCtrl didn't lock when you came back, however long you'd been gone. Now that trip counts like opening the share sheet or another app from ImmichCtrl: it doesn't lock just for showing the prompt, but if you stay away for 5 minutes or longer (or your chosen lock time, if that's longer), you have to unlock again.

### Privacy

- **No hidden dependency list in the app file any more**: the build tools used to tuck an encrypted list of the libraries ImmichCtrl is built with into the APK's signature block. Only Google can read it, so nobody checking the app could see what it holds. It's now left out, the same as in the other Ctrl apps. Nothing changes in how the app works.

## 0.3.14

### Changed

- **Whole sentences instead of joined pieces, ready for translations**: the " · " between details (album and photo details, shared links, people, partners, server administration, accounts, the viewer's title line and the info sheet) now comes from the app's text resources. The wording stays the same.

## 0.3.13

### Changed

- **Your profile picture looks the same as in the other Ctrl apps**: at the top right of Photos and the other tabs it's now the series' round picture: your Immich profile picture when you have one, otherwise the first letter of your name on a softly tinted circle in the app's colour (before, a slightly smaller circle in a stronger tint).
- **Settings › Appearance › Use wallpaper colours** now reads "Replaces the default colours with ones from your wallpaper", the same wording as every Ctrl app (before: "Replaces ImmichCtrl's periwinkle with colours from your wallpaper"). What the switch does hasn't changed.
- **All text is now in one place, ready for translations.** About 750 pieces of text that were written straight into the code (Photos, Search and its filters, Library, albums, people, places, the viewer and its menus, the editor, slideshows, backup and Free up space, sign-in, Settings, Networking, server administration, notifications, the backup tile, widgets and error messages) now come from the app's text resources. The wording stays the same.

### Fixed

- **Counts read correctly in the singular and plural** everywhere they're shown, such as "1 item", "1 photo", "1 group resolved", "1 star", "Uploading 1 item to Immich" and "1 background job failed" in server alerts.

## 0.3.12

### Changed

- **Hide in screenshots** and **Hide in recent apps** are now two separate switches in Settings › Privacy and security, both off by default, the same in every Ctrl app. Hide in screenshots makes screenshots, screen recordings and casting show a blank screen; Hide in recent apps shows a blank card in the recent-apps view instead of the app (screenshots still work). Before, 0.3.11's single "Hide in screenshots and recent apps" setting blocked screenshots, and the recent-apps view always showed a blank card. **What changes for you:** if you had turned that setting on, both new switches are on. If you never turned it on, both are off, so the recent-apps view now shows ImmichCtrl's preview; turn Hide in recent apps on if you want the old blank card. With the app lock on, the recent-apps view always shows a blank card.
- **Always protected, whatever the switches say:** sign-in, Networking (Settings → Networking, where custom headers often hold a reverse proxy's secrets), the locked folder, the lock screen and the PIN screens are never in screenshots, screen recordings or casting. Sign-in and Networking are new to this list.
- The app lock's text and the Privacy and security rows now come from the app's translatable text resources, with the same wording as the other Ctrl apps. Nothing else changes in how they work.
- **README**: the App lock section now uses the same wording as the other Ctrl apps and describes the two switches.

## 0.3.11

Settings and the app lock now match the other Ctrl apps, with a new setting to keep ImmichCtrl out of screenshots.

### New

- **Hide in screenshots and recent apps** (**Settings → Privacy and security**, off by default): screenshots, screen recordings and casting show a blank screen. The recent apps view never shows your photos, and the locked folder, the lock screen and the PIN screens are always hidden, whatever this setting says.

### Changed

- **"Privacy" is now "Privacy and security"**, with the same rows, order, wording and icons as every Ctrl app: **App lock**, **Change app PIN**, **Unlock with fingerprint**, **Lock again** and **Hide in screenshots and recent apps**, then ImmichCtrl's own Fingerprint for the locked folder, Read-only mode and Show maps. Change app PIN now shows an arrow like the other rows that open a screen, and Unlock with fingerprint is greyed out until the phone has a fingerprint set up. The note under the section also says what ImmichCtrl connects to.
- **Settings are in the same order as the other Ctrl apps**: Appearance, then **Notifications** (formerly "Admin alerts", only on admin accounts), Privacy and security, and then Photos, Viewer, On this phone, Slideshow, Connection and help and Storage on this phone.
- **"Colours from your wallpaper" is now called "Use wallpaper colours"**, as in the other Ctrl apps.
- **The fingerprint prompts** now say what they're for ("Confirm it's you to see your photos" when unlocking, "Confirm your fingerprint" when turning fingerprint unlock on).
- **README**: a new App lock section that explains the PIN, fingerprint unlock, the wrong-PIN wait, how backups keep working while locked, Lock again, hiding the app in screenshots and recent apps, Forgot PIN and the one-time step when updating from the old lock. Settings paths now say "Privacy and security", and the Ctrl series table lists AdCtrl and MemoCtrl.

### Security

- **The in-app log stays in the app.** Settings → Logs keeps working as before, but release builds no longer also copy each entry to Android's system log, where file names, album names and server addresses could be read with developer tools.

## 0.3.10

### Security

- **Trips out of the app no longer skip the lock if you stay away.** Sharing, photo pickers, editing in another app, the map app and Android's confirmations still don't count as leaving the app, but if you don't come back within 5 minutes (or your "Lock again" time, if that's longer), ImmichCtrl locks anyway. Before, such a trip never locked, however long you were gone.

## 0.3.9

The app lock now works the same way as in every other Ctrl app, with the strongest protection of the options compared.

### Changed

- **App lock now has its own PIN**, separate from your phone's screen lock. It needs 6 to 12 digits, and very obvious ones (like 111111 or 123456) are refused. Someone who knows or has seen your phone's PIN can't open ImmichCtrl with it.
- **Updating with the app lock already on:** the first time you open ImmichCtrl, unlock once more with your fingerprint, face or screen lock as before (skipped if the phone no longer has a screen lock), then choose your app PIN. You can't skip this step.
- **Fingerprint unlock is optional** (**Settings → Privacy → Unlock with fingerprint**). It only accepts strong biometrics such as the fingerprint sensor, not face unlock that only uses the camera, which a photo can sometimes fool. The PIN is still needed after the phone restarts and at least every 72 hours, the same as Android does for your screen lock.
- **"Lock again"** now offers: as soon as you leave the app (the default), after 1, 5 or 15 minutes, after 1 hour, or only when the app restarts. "30 seconds" is gone; if you had it, the app now locks as soon as you leave.
- **Sharing, picking photos, permission pages, the map app, the sign-in page and Android's delete and trash confirmations no longer count as leaving the app**, so coming back from them doesn't ask for the PIN, even with "As soon as you leave the app". Going to the home screen or another app yourself still does. (This replaces the old few seconds of grace after leaving.)
- **Change app PIN** is in Settings and asks for your current PIN first. Turning the app lock off also asks for the PIN.
- **Photo widgets show "ImmichCtrl is locked"** instead of your photos while the app lock is on, so the home screen doesn't show your photos to anyone holding the phone.

### Security

- **Your login is encrypted with your PIN while ImmichCtrl is locked.** The key that decrypts it only exists in memory while the app is unlocked, and is wiped the moment it locks; the signed-in session is closed with it. A locked app, or a copy of its files, can't use your access token or API key. Proxy headers saved for your server are protected the same way.
- **While automatic backup is on, your login stays usable in the background for backups.** The account automatic backup runs for keeps a login that's only encrypted by the phone's Keystore (as before), so photos keep backing up while the app is locked. The same goes for an admin account with admin alerts on, so alerts keep arriving. Turning those off seals that login too. The app's screens are locked either way.
- **The PIN can't be guessed off the phone.** It's never stored. It's stretched with 600,000 rounds of PBKDF2 and mixed with a secret held in the phone's secure hardware (StrongBox where available), so copying ImmichCtrl's files to a computer isn't enough to try PINs there.
- **Wrong PINs lock the screen**: after 5 tries you wait 30 seconds, doubling with every further 5 wrong tries up to 15 minutes. Restarting the app or the phone, or changing the clock, doesn't reset the wait.
- **Fingerprint unlock can't be faked**: the fingerprint has to unlock a key in the phone's secure hardware, so a tampered "success" on a rooted phone doesn't open the app. Adding a new fingerprint turns fingerprint unlock off until you turn it on again with your PIN.
- **Forgot your PIN?** The lock screen offers to sign out of every account and remove offline albums, cached photos and backup history from the phone. Because the PIN encrypts your login, there's no way around it. Your photos on the Immich server and on the phone stay.

## 0.3.8

### Fixed

- **Video seekbar no longer hidden behind the island.** When watching a video, the glass island at the bottom (Share, Favourite, Delete and the rest) partly covered the seekbar. The seekbar now has its own frosted glass bar directly above the island, so both are fully visible and never overlap.

### Changed

- **New video controls.** The seekbar bar has a play/pause button, the current position, a seekbar you can drag to jump anywhere in the video, and the video's length. Like the island, it shows and hides when you tap the video. Live photos are unchanged.

## 0.3.7

### Fixed

- **Selection bar is frosted glass again.** When you selected photos, the bar at the bottom (with Share, Favourite, Add to album, Delete and the rest) was completely see-through, so the photos underneath showed straight through its buttons. It now blurs and tints the photos behind it like the tab bar does. This applies everywhere you can select photos: Photos, albums, partners' galleries, search results, favourites, archive, trash, the locked folder and your phone's albums.

## 0.3.6

### New

- **Partners at the top of Library.** Everyone who shares their photos with you now shows up automatically at the top of the Library tab, with their profile picture and name under "Shared with you". Tap someone to open their gallery: only their photos, never mixed with yours. "Manage" takes you to the Partners screen. The row only appears when someone shares with you.
- **Whose photo is this?** When you open a photo that belongs to someone else (a partner's, or one from a shared album), the viewer shows their picture and "Name's photo" under the date.

### Changed

- **Partner galleries** are titled "Name's photos" and start with a short note that the photos are theirs and that yours aren't mixed in (or that they also appear in your Photos tab, if you turned that on).
- **Partners screen**: the switch next to each person is now labelled "Also in Photos", and the explanation says it's only for mixing their photos into your own timeline. It stays off unless you turn it on.
- **README**: partner sharing describes the new Library row.

## 0.3.5

### Changed

- **64-bit ARM phones only.** ImmichCtrl now ships only the 64-bit ARM (arm64-v8a) build that nearly every phone from the last several years uses, like every Ctrl app, so the download is smaller. Old 32-bit phones and x86 devices (emulators, some Chromebooks) are no longer supported.
- **README**: Requirements say 64-bit ARM phones only

## 0.3.4

Released 2026-10-20. ImmichCtrl is now Google-free and de-Googled. Nothing changes in how you use it.

### Privacy

- **No mention of Google left in the app's own code.** ImmichCtrl has no Google Play services, Firebase or other Google services and never contacts Google: it only talks to your Immich server and your server's map provider when maps are on. The last mention of Google in ImmichCtrl's own files, a technical note in its setup file, is gone. It works the same on de-Googled phones such as GrapheneOS, CalyxOS, /e/OS and LineageOS without Google apps.

### Changed

- **README**: the Google-free line now reads "Google-free and de-Googled": no Google Play services, Firebase or other Google services, the app never contacts Google, and it works the same on de-Googled phones (GrapheneOS, CalyxOS, /e/OS, LineageOS without Google apps). It's the only place Google is mentioned in the README.
- **README**: the tip about casting now just says casting isn't supported, and the Privacy section ends with "Nothing else: no ads, no analytics."

## 0.3.3

### Privacy

- **No more usage stats: ImmichCtrl is now telemetry-free.** The optional anonymous usage stats are gone completely, along with the Usage stats setting and the one-time question. The app no longer contacts VKNXWorks' stats server at all, and the settings it used are deleted from your phone when you update. ImmichCtrl now only talks to your Immich server and, when maps are on, your server's map provider.

### Changed

- **README**: a Screenshots section (screenshots are coming soon), and a link preview image (`.github/assets/social-preview.png`) with ImmichCtrl's icon, name and summary, for when the repo is shared on Reddit, Discord or elsewhere
- **README**: a Privacy section and a Telemetry-free badge replace the Usage stats section, and the link preview image has a Telemetry-free tag

## 0.3.2

Released 2026-10-19.

### Changed

- **One About section in every Ctrl app**: Support, Report a bug, Source code and Licence (GPL-3.0), with the version underneath, at the bottom of the You page (tap your profile picture). Every Ctrl app now has the same four rows, in the same order, with the same wording and icons
- **Report a bug** is a new row in **About** that opens ImmichCtrl's GitHub issues page, where you can report a problem or suggest an idea
- **Source code and issues** is now called **Source code**, since reporting bugs has its own row. It still opens ImmichCtrl's GitHub repository
- In **Server administration**, the section showing your server's Immich version is now headed **Server** instead of **About**, so **About** only ever means the app itself

## 0.3.1

Released 2026-10-19.

### New

- **Support ImmichCtrl** under **About** at the bottom of the You page (tap your profile picture) opens VKNXWorks' GitHub Sponsors page in your browser. ImmichCtrl is free and open source, and sponsoring helps keep it that way
- **Source code and issues** in the same **About** section opens ImmichCtrl's GitHub repository, where you can read the code or report a bug
- **Licence** in the same section opens the GNU General Public License v3.0 that ImmichCtrl is released under

## 0.3.0

Released 2026-10-19. ImmichCtrl is now completely Google-free, and you decide which server address it uses.

### New

- **You choose which address the app uses.** If you've saved a home network address for your server, **Settings > Networking** now has an **Address in use** section with two choices: **Use public address** and **Use home address**. The app uses the one you pick for everything (photos, videos, backup, live updates) and stays on it, even after you leave Wi-Fi or restart the app, until you pick the other one
- **Switch from your profile page.** When a home address is saved, the page behind your profile picture shows which address you're on under **Server**, with a **Use home address** or **Use public address** row to switch in one tap
- **Switch from an error.** When something fails to load and you have a home address saved, the error now says which address you're connected through and offers **Use home address** or **Use public address** next to **Retry**. Tapping it switches and tries again straight away. The app never switches on its own

### Changed

- **No more automatic switching between addresses.** The app used to check, whenever you were on Wi-Fi or Ethernet, whether your home address answered, and switch to it (and back to the public address when it stopped answering) by itself. It no longer watches your network or tests addresses in the background. If you're at home and want the faster home address, pick it once; pick the public address again before you leave your home network, or the app won't be able to reach your server
- **After updating, you're on your public address.** Accounts with a home address saved start on the public address (the one you signed in with). Your home address is kept: pick **Use home address** in **Settings > Networking** or on your profile page if you want it
- **Removing the home address** (clearing it in **Settings > Networking** and saving) moves you back to the public address
- The **Check the home address again** button is gone, since there's nothing to check any more
- The warning shown when you save a home address that uses plain HTTP now explains that the app doesn't check which network you're on, so you should pick the public address before leaving home
- The **Networking** entry in Settings now reads "Public or home address, custom headers, client certificate"
- **README brought up to date.** It now says ImmichCtrl is Google-free, describes how picking an address works, and no longer mentions casting. Earlier README updates since 0.2.13 are included too: the feature list mentions the **Show maps** switch, that maps follow your server's map setting and **Remove location when sharing**; **Getting started** explains that Backup and Settings are behind your profile picture, with the current button names; the read-only tip says how to turn it on from the profile picture and that leaving it asks for your phone's fingerprint, face or screen lock; and **Usage stats** lists turning automatic backup on or off, Quick Settings tile backups and whether search filters were on, matching what the app sends

### Removed

- **Casting to Chromecast and Google TV.** The Cast button in the photo viewer is gone. Casting needed Google's Cast library from Google Play services, which reports Cast usage to Google, so it doesn't fit a Google-free app. There's no replacement for now

### Privacy

- **Google-free.** ImmichCtrl no longer contains any Google Play services code (the Cast library was the last part) and never talks to Google. It also no longer asks Google Play services for an emoji font when it starts: emoji now use your phone's own emoji font
- **No network watching.** The app no longer registers for Wi-Fi and network changes or sends test requests to your home address in the background

## 0.2.13

Released 2026-10-19. Fourth security and privacy review, focused on what the app sends to anyone other than your own server.

### Security

- **Maps follow your server's map setting.** If your Immich admin turned the map off (Administration > Settings > Map), ImmichCtrl still showed the photo's mini map and the Map screen, loading map tiles for the photo's location from Immich's tile server (`tiles.immich.cloud`). Maps now only load when the server's map is on, just like in Immich's own apps. Map styles that aren't https are never loaded
- **New "Show maps" switch.** Map tiles come from your server's map provider (Immich's tile server unless your admin picked another), which sees your IP address and the area of the map, so roughly where a photo was taken. You can now turn maps off in **Settings > Privacy > Show maps**: the mini map in a photo's details disappears and the Map screen says maps are off. It's on by default, as before
- **Map tiles are removed when you sign out.** The map tiles the app keeps for faster loading (which show the places your photos were taken) are now deleted along with the rest of that account's cached photos when you sign out
- **Cast only starts when you tap the Cast button.** Casting uses Google's Cast library from Google Play services, which reports Cast usage to Google. It used to start whenever you opened a photo or video; now it only starts once you tap the Cast icon. Casting itself works as before. On phones without Google Play services, the icon disappears after the first tap
- **Copied logs are marked as sensitive.** **Settings > Logs > Copy** now marks the log as sensitive, like shared links and text from photos already were, so Android doesn't show it in the clipboard preview and keyboards don't keep it in their clipboard history. The log can include your server's name and error details
- **Server alerts stay off the lock screen.** Admin alerts (failed jobs, disk space, new Immich versions) include your server's name and details; on a locked phone they now only say "Immich server alert"
- **No settings carried over between accounts.** When you switched to an account on another server, the previous server's settings (such as its map provider and the public address used for shared links) were kept until the new server answered, or for good if it didn't. They're now cleared on every switch, so a shared link can't use the other server's address
- **Switching usage stats off takes effect straight away.** Turning off **Settings > Usage stats** now also throws away any stats still waiting to be sent and stops one being sent at that moment, and switching them on again starts a new random session

### Changed

- **Usage stats share less.** Turning automatic backup on or off no longer says whether you back up everything or chosen albums, and sharing photos is now just "share", without whether you picked the smaller or the original size. The stats now match exactly what the README promises
- **The README says which other servers the app talks to:** Immich's tile server (or your admin's map provider) for maps, and Google Play services when you cast
- **All Ctrl apps in the README.** The README's Ctrl series table now lists all 14 apps. New in the table: [ArrCtrl](https://github.com/VoidedKN0X/ArrCtrl) (Radarr, Sonarr, Prowlarr, Bazarr, qBittorrent, autobrr and Cleanuparr in one app), [PaperCtrl](https://github.com/VoidedKN0X/PaperCtrl) (scan and browse documents on Paperless-ngx), [ProxCtrl](https://github.com/VoidedKN0X/ProxCtrl) (manage your Proxmox VE server) and [TrueCtrl](https://github.com/VoidedKN0X/TrueCtrl) (monitor and manage your TrueNAS server). Every app in the table is also in the [CtrlF-Droid repo](https://voidedkn0x.github.io/CtrlF-Droid/) for automatic updates.

## 0.2.12

Released 2026-10-19.

### New

- **Optional anonymous usage stats.** After you sign in, ImmichCtrl asks once whether you'd like to share anonymous usage stats. Nothing is sent unless you tap **Share stats**, and you can switch it on or off any time in **Settings > Usage stats**
- **What's shared:** which screens you open (for example "Album", "Person" or "Backup", never which album, person or place), whether automatic backup is on, when you turn it on or off or start a backup by hand or from the Quick Settings tile, which kind of search you use (smart, file name, description or text in photo, and whether filters were on), and which photo actions you use (share, share a link, save to phone, add to an album, new album) with a rough number of photos ("1", "2-10", "11-100" or "100+"). Also the app version, Android version, phone model, language, and whether it's a phone or tablet
- **What's never shared:** your server address, email, username or passwords, your photos or anything about them (IDs, file names, dates, locations), album, people, place or tag names, what you search for, exact photo counts, or any ID that follows you between sessions. Each session gets a new random ID, and stats from before and after you switch them off and on again aren't linked
- **Where it goes:** to VKNXWorks' own self-hosted server (Aptabase), not to Google or any analytics company. Stats that can't be sent are dropped, never saved for later. Builds you make from source can't send stats at all, and the setting doesn't appear in them

### Changed

- **PrintCtrl in the Ctrl series list.** The README's table of Ctrl apps now includes [PrintCtrl](https://github.com/VoidedKN0X/PrintCtrl), the app for Bambu Lab printers through a self-hosted Bambuddy server, and Spoolman spools.
- The README has a new **Usage stats** section listing exactly what's collected

## 0.2.11

### Security

- **Nothing stays usable above the app lock.** When ImmichCtrl locked itself, the lock screen was drawn over the app, but anything that opens in its own window (a delete confirmation, the share options, the album picker, menus and other pop-ups) stayed on top of it and could still be used without unlocking. The screens underneath also kept running behind it: a video kept playing, and screen readers could still read what was there. While the app is locked, its screens are now closed completely; when you unlock, you're back on the same screen you left. The "Upload to Immich?" question for photos shared from another app waits until you've unlocked

## 0.2.10

A security follow-up that closes gaps in 0.2.7's protections, including one opened by moving the You page in 0.2.8.

### Security

- **Read-only mode keeps to Photos again.** Since the You tab moved behind your profile picture, going back from Settings after turning read-only mode on left the You page open, with sign out, accounts, backup and server administration still usable. Read-only mode now closes the You page, Settings, accounts, backup, the server dashboard, the locked folder, shared links and the other screens that change things, and goes back to Photos
- **Shared photos only go to the account you said yes to.** If you confirmed an upload from another app (or tapped Upload, "Back up now" or album sync) and then switched account or signed out before it started, for example while waiting for a connection, it could upload to whichever account was active by then. Each upload now remembers its account and is cancelled if that account isn't the one in use, and copies of shared files are deleted
- **The Quick Settings tile respects the backup account.** When automatic backup is set up for another account, the tile no longer starts a backup to the account that happens to be active (it shows "Set up for another account" instead). The check also works right after the phone starts, before the app has loaded its settings
- **Signing out turns off automatic backup** when it was set up for that account, so it doesn't quietly resume if the account is added again. Every clean-up step on sign out now runs even if an earlier one fails
- **"Remove location when sharing" no longer lets a location through when something goes wrong.** Each shared photo is now checked after the location is removed, including the copy of the position many cameras and editors keep in the photo's XMP data. If the location can't be removed for sure, the original isn't sent: you get Immich's preview of the photo instead (which has no location), and if even that can't be checked, the share stops with a message. Before, a failure was only logged and the photo was sent with its location
- **The locked folder always asks for your PIN** (or fingerprint) when you open it. Before, it opened without one if the server still counted the session as unlocked, for example after the app was closed while the folder was open
- **Another app can no longer pass ImmichCtrl a link to ImmichCtrl's own private files** by writing it in a different form ("content://0@…"). Shared and "Open with" links are now checked against the app that really provides them

## 0.2.9

### Fixed

- The profile picture on the Photos tab is easy to tap again. The timeline's fast-scroll strip along the right edge was covering it and catching most taps; that strip now starts below the title row
- The profile picture now sits in the same place on Photos, Search and Library, the same distance from the edge of the screen

## 0.2.8

### Changed

- The **You** tab is gone from the bar at the bottom. Tap your profile picture at the top right of Photos, Search or Library to open it instead. Everything that was there (your storage, backup, settings, the server dashboard, accounts and sign out) is still on that page, now with a back arrow
- The bottom bar now has three tabs: Photos, Search and Library. On tablets and unfolded foldables the side rail matches
- Search and Library now show your profile picture next to the search bar and the title, like Photos already did. Long-pressing the picture on Photos still turns read-only mode on or off

## 0.2.7

A security and privacy update. Private photos now leave fewer traces on the phone, and nothing is uploaded or sent anywhere without you choosing it.

### Security

- **Sharing to ImmichCtrl asks first.** Photos shared from another app are no longer uploaded straight away: a dialog shows how many items and which account and server they'll go to, and nothing is uploaded until you tap Upload. Another app can no longer quietly make ImmichCtrl upload photos, or pass it links to ImmichCtrl's own private files
- **Automatic backup only goes to the account you turned it on for.** Switching to, or adding, another account or server no longer starts backing up your phone's photos there. If you open Backup on a different account it says so; turn automatic backup off and on again there to move it
- **Your sign-in never follows a redirect to another site.** The access token, API key, cookies and your custom proxy headers are only sent to the exact server address they belong to; if the server (or something in front of it) redirects elsewhere, they're removed first
- **"Save to phone" downloads inside the app.** Originals are now fetched by ImmichCtrl itself and written to Pictures/ImmichCtrl, instead of handing your access token to Android's download manager (which stored it in its own database and could pass it on through redirects). The HTTPS rules and client certificate apply to these downloads too
- **Home network address is checked properly.** The app only switches to the home address when an actual Immich server answers there (not a hotel or café login page that answers everything), and never follows redirects while checking. Saving a plain-HTTP home address now asks you to confirm first, and Networking shows "Not encrypted (HTTP)" when you're connected over HTTP
- **Locked folder:** screenshots, screen recordings and screen casting are blocked while the locked folder or a photo opened from it is on screen, its photos are no longer written to the image cache on storage, and they're dropped from memory when you leave it
- **Fingerprint for the locked folder is now tied to the fingerprint.** The remembered PIN is encrypted with a key the phone's secure hardware only releases right after a strong fingerprint or face check, and that key is wiped if a new fingerprint is added. You'll need to type the PIN once more after updating so it can be saved this way
- **App lock uses strong biometrics.** Unlocking needs a fingerprint, secure face unlock or the phone's screen lock; weaker face unlock that can be fooled by a photo no longer counts. The lock screen also can't be screenshotted or recorded
- **Recent apps shows a blank card** instead of a snapshot of your photos
- **Remove location when sharing** (new setting in Settings, on by default): the GPS position is taken out of JPEG, PNG and WebP photos you send to other apps. Videos and HEIC photos keep theirs
- **Signing out cleans up.** Removing an account deletes its offline albums, its backup record and its remembered locked-folder PIN from the phone, and clears cached thumbnails and previews
- **Custom headers are encrypted on the phone.** Proxy headers (Cloudflare Access secrets and the like) are now stored encrypted with the phone's Keystore, like passwords and API keys; existing ones are converted on the first start. They're also no longer kept in the screen's saved state
- **Casting:** the short-lived key given to the TV is ended as soon as casting stops, and is never reused after switching accounts
- **Copied shared links and text copied from photos** are marked as sensitive, so Android hides them from the clipboard preview and keyboard clipboard history
- **Shared link passwords** are hidden while you type them (tap the eye to show)
- **Notifications on the lock screen** show backup and offline-album progress without file or album names
- **Quick Settings tile** asks you to unlock the phone before starting or stopping a backup from the lock screen
- **OAuth sign-in** ignores redirects that don't match the sign-in in progress, and only ever opens a web address in the browser
- Copies of shared photos are removed from the app's cache if an upload fails for good, and any left behind are cleaned up after a day. File names from other apps and the server are made safe before they're used on the phone

## 0.2.6

- Version numbers are now plain, with no build number on the end, and a new version only comes out when something in the app actually changes. Nothing else in the app has changed.

## 0.2

Everything the official Immich app does, plus duplicate review, offline albums, app lock, a Quick Settings tile and admin alerts.

### New

**Photos on this phone**
- Photos that aren't backed up yet appear in the timeline, with a cloud badge showing what's only on the phone and what's on both (both can be turned off in Settings)
- **On this device** in Library: your phone's albums and how much of each is backed up
- Upload just the photos you select, from the timeline, a phone album or the viewer
- **Free up space**: remove photos from the phone once they're confirmed on the server, optionally only ones older than a set age. They go to the phone's trash first
- Open photos and videos from other apps with ImmichCtrl to view them

**Viewer**
- The viewer's buttons now sit in a floating glass island, like the tab bar
- **Edit photos**: crop, rotate and mirror. Edits are saved on the server and can be undone
- **Copy text from photos** (OCR)
- **Faces**: see who's in a photo and tap a face to change who it is
- **Stacks**: browse a stack, choose its cover photo, remove photos from it or unstack it; stack selected photos from the grid
- **Change date and time, and location**, for one photo or a selection
- Mini map and the photo's owner in the details
- **Cast** to Chromecast and Google TV
- **Slideshow** with adjustable timing, shuffle and loop
- Choose the share size: original, or a smaller file (or ask each time)
- Moving a photo to the locked folder also removes the copy on the phone

**Library**
- **Duplicate review**: see the copies Immich found side by side with their size and resolution, choose which to keep, resolve one group or all of them, or mark a group as not duplicates
- **Offline albums**: keep any album on the phone (photos at preview size, videos at playback quality) and view it without a connection
- Albums can be sorted, searched and shown as a list or grid; album editors can rename albums and change descriptions
- Shared links: set an expiry date, password, download and upload permissions and description, and change them later
- Recently added now sorts by upload date on Immich 3
- People shared with you by other users are marked (Immich 3)
- Memories open full screen, story style
- Map: filter by favourites, include archived photos, limit to the last year or five years, and see how many photos are in view

**Search**
- Filters for people, country, state and city, camera make and model, date range, photos or videos, favourites, archived and photos not in any album

**Backup**
- **Back up everything** on the phone instead of picking albums
- **Album sync**: put backed-up photos in Immich albums named after their phone albums, and reorganise existing backups the same way
- **Quick Settings tile** to start a backup and see its progress
- Warnings when battery optimisation or turned-off notifications could stop backup
- Backup resumes after a lost connection and logs what it did

**Privacy and connection**
- **App lock** with fingerprint, face or screen lock, locking again after a time you choose
- Fingerprint unlock for the locked folder
- **Read-only mode** for children: only the timeline, no changes possible. Long-press your profile picture on Photos to leave it
- **Home network address**: on Wi-Fi the app uses your local server address when it answers, and the public address elsewhere
- **Custom headers** for Cloudflare Access and auth proxies, at sign-in and later
- **Client certificates** (mutual TLS) from Android's certificate store
- **Live updates** over Immich's websocket: changes from other devices appear on their own

**Everything else**
- **Home screen widgets**: today's memories and a random photo
- **Admin alerts** for admin accounts: failed jobs, disk filling up past a threshold you choose, and new Immich releases
- Change or remove your profile picture
- **Logs** screen to copy or share what the app has been doing
- Warning when the server runs an Immich version the app doesn't support

### Fixed (since 0.2.4)
- Duplicate review: "Resolve all" no longer trashes every copy in a group where none was ticked to keep; resolving works on Immich 2.5
- "Delete permanently" on a selection with phone-only photos sends those to the phone's trash instead of deleting them for good
- Moving photos to the locked folder sends the phone copies to the phone's trash rather than deleting them
- Crash in phone albums that contain identical copies of a photo
- Crash when uploading or sharing a very large number of photos at once
- An http:// home network address next to an https:// public one no longer blocks every request
- App lock no longer locks again right after unlocking with the phone's PIN or pattern, and can't trap you if the screen lock is removed
- Opening a photo from the locked folder no longer locks the folder under it
- Read-only mode also blocks editing in the details sheet
- Clearing a star rating works on Immich 2.5
- One item the server can't provide no longer stops an offline album from finishing
- "Save to phone" sends your custom headers, so it works behind Cloudflare Access and similar
- Lower memory use after browsing many albums and searches

### Changed
- Release notes on GitHub now come from this changelog
- Material icons that are mirrored for right-to-left languages use the auto-mirrored versions

## 0.1

First release.

- Timeline grouped by day or month, loading months as you scroll; ThumbHash placeholders; pinch for 2 to 7 photos per row; fast-scroll month bubble
- Drag to select, select a whole day from its header
- Memories ("On this day"), partners' photos in the timeline, pull to refresh
- Viewer with zoom, swipe to close, full-resolution originals, videos and live photos
- Photo details: date, file, size, resolution, camera, location, people, albums and tags; edit description and rating
- Share files or a link, save to the phone, favourite, archive, tag, add to an album, locked folder, trash or delete
- Albums: create, rename, describe, sort, delete or leave; share with other users as editor or viewer; comments and likes
- Favourites, archive, trash, videos, recently added, locked folder with PIN, tags and folders
- People (name, birthday, favourite, hide, merge), places and a clustered map using your server's map style
- Shared links, partner sharing
- Smart search, file name, description and text-in-photo search, explore people and places
- Automatic backup of chosen phone albums, Wi-Fi-only and charging-only options, duplicate check before upload, photo locations kept
- Share photos from any app to upload them
- Sign in with email and password, OAuth or an API key; several servers and accounts
- Storage use, admin tools for storage, users and jobs, change password
- System, dark, light, pure black and Material You themes; glass tab island on phones, side rail on tablets and foldables
