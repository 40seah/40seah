# Sharing her calendar with her husband's phone

How 40seah shows a wife's calendar on her husband's phone, and why it works that way. On screen it is "Share with
partner". What is sent, and what the server keeps, is told in [PRIVACY.md](../../PRIVACY.md). The keys and the files are
in [FILE-FORMATS.md](../FILE-FORMATS.md), and how to run a server is in [relay/README.md](../../relay/README.md). The
Zmanim app has no sharing.

## One phone writes, the other shows

- **It is her calendar, and she shares it.** Every text says it that way. His phone shows it and changes nothing.
- **Two phones that both write were planned and turned down.** They would need her city as it is now, answers to whose
  rules win, and windows for cases that hardly ever happen. It has to stay possible later, so one property, `canEdit`,
  decides who may write, and each entry goes with its clock value. No other code is written ahead for it.
- **The whole calendar goes each time, as one file that takes the place of the last.** No change has to be put in order
  or merged, and the next file makes good one that was missed. Each file has a number that goes up, so an older one is
  never taken. A file that is cut, older or unreadable changes nothing on his phone.
- **She is given nothing to pick.** He sees every entry with its notes, her rules, her rav's answers and the bedikos she
  ticked. The page says so before she agrees.
- **Deleted entries, earlier versions, where she is now and her phone's own settings are never sent.**
- **An entry goes with the place it was saved with,** which can be an approximate position. The middle of the city in
  its place could move a sunset by a minute or two, and an entry near it to another day.

## Pairing

- **They pair in person.** His phone shows a code, she reads what he will see and agrees, and her phone scans it. There
  are no accounts, and no numbers to type: the code is only ever on his screen.
- **The camera is asked for only then, and keeps no picture.** Her phone needs one. If she refuses it, the page says how
  to allow it. A photo of a code is not taken instead, since she should scan only a phone in front of her.
- **A code is good for five minutes and one answer.** Her phone sends no answer more than five minutes after she scanned
  it: his no longer looks, and hers would say that the calendar was sent when he can never open it.
- **If his phone did not get the calendar, she is told until she taps OK,** also when the page had closed by then.
- **One phone at a time.** Sharing with a different phone ends the first, once the server has her answer to the new
  code.
- **His own calendar gives way to hers.** If he has entries, the page says so first and offers to save a copy.
- **On a new phone, Welcome offers "Get the calendar from another phone".** It asks for no minhag and no reminders, as
  those come with hers or are off.
- **The key is kept only sealed by the phone's own key store,** so a copy of the database does not open what is on the
  server. It does not come along to a new phone, and she shares again from there.

## Keeping up

- **Her phone sends a minute after her last change, and as she leaves the app.** A few changes made together go out
  once. With no change it still sends once a week, so that the file does not run out on the server, and it asks once a
  day whether the file is still there.
- **His phone asks when the app is opened, and about every four hours.** He can choose how often only with a server of
  their own. No push is sent, and the phones do not sync over Wi-Fi: both apps would have to be open in the same place.
  An iPhone asks in the background only when iOS allows.
- **"Both phones match" means that they compared.** His phone sends back a sealed receipt with a checksum of what it
  really holds. It is over the text as it came, so an older app that does not know a new field still matches. If it
  differs, her phone sends once more, and then says to set sharing up again.
- **Two versions can work out different answers from the same entries.** So each file and receipt has
  `Engine.RULES_NUMBER`, and when the two differ, both phones say which one to update and not that they match. A change
  to what the engine answers has to raise the number.
- **One icon on Today, only while sharing and until its end is settled, with a red dot when this phone has a problem.**
  The Sharing page says which, and when it last tried. Nothing else on Today speaks of syncing, and it sends no
  notification.
- **The dot waits a day for what usually puts itself right:** a file that is missing on the server, or a receipt that
  has not come. The dot tells of a problem with syncing, and cannot tell that she has not entered something yet.

## His phone

- **He has her screens,** and not a set made for him. A tap that would change something opens one window, "For now,
  entries are made on her phone". Every tap that writes asks `mayEdit` first, and the store refuses the rest.
- **Backup, export, import and Recently deleted are not offered there.** The copy is hers to make.
- **The calendar's times are for her city,** the one of her latest entry up to now. A mikvah she entered ahead tells her
  city as of when she saved it. If she travels and enters nothing, his times stay on the old city. His own city is only
  for his Zmanim tab, and for the calendar until she has an entry.
- **His reminders are the onah, mikvah night and the status before Shabbos,** all off until he turns them on. A hefsek
  and the bedikos are hers to do.
- **They keep Shabbos and Yom Tov by her city.** When he is elsewhere, one can ring on his own Shabbos. The owner
  accepted this, as keeping both would be a lot of code for a rare case.
- **Once it shows her calendar, his phone is asked none of setup's questions,** and the tour there has no page on
  recording and never opens by itself.

## Stopping

- **Either of them can stop, and her calendar is then removed from his phone,** from the bytes of the file too. The
  phone is as new, but it keeps his lock, his city and what he chose to hide. Her own calendar stays as it is, whoever
  stops.
- **A sealed note takes the file's place on the server.** It is made at pairing, so a phone that lost its key can still
  stop. Its form never changes, so an old version of the app still understands it.
- **The note goes into a new box:** the file is deleted first, and then the note is written, so that it is the newest
  there and is kept longest. An hour or more later the phone looks whether it is there, and if not writes it again. The
  phone keeps trying on 30 days.
- **If no note comes, his phone removes the calendar by itself** after 30 days on which it found no recent file. Only a
  check that the server answered counts as a day, as a phone with no connection has learned nothing. A file he already
  has that is over 31 days old counts as none, since the server deletes each after about 30. If her phone was only
  broken or off for that long, she shares again.
- **Once he has tapped Stop he can remove it at once,** without waiting for the server. Her phone may then not be told.

## The server

- **It holds sealed files and nothing that opens them.** Only the two phones have the key. The rules for its code, and
  what it promises the phones, are in [relay/AGENTS.md](../../relay/AGENTS.md).
- **It can be down, or lose a file before its time.** The calendars on both phones stay as they are, and each phone puts
  back what it sent. That is also how it can move to another host.
- **Anyone can run their own,** from the code in `relay/`. The app tries an address before saving it, and it cannot
  change while they share. The code on his screen carries it, and pairing stops if she set another one on her phone. For
  our own server the code leaves it out, so that an app update can move it.
- **Installed apps go on asking as they do today,** so how a phone asks for a file cannot change without breaking them.
- **An internet filter has to allow the server's address,** `STANDARD_RELAY`.

## Where it is in the code

| What | Code | Tests |
|---|---|---|
| Pairing | `PairPhones.kt`, `ShareCode`, `PairingPages.kt` | `PairingTest`, `ShareCodeTest`, `PairingScreenshotTest` |
| Keys and sealed files | `ShareKeys`, `SealedFile`, `KeyLock` | `ShareKeysTest`, `SealedFileTest`, `WipedKeysTest` |
| Her phone sends, his asks | `HerSync.kt`, `HisSync.kt` | `SharingTest`, `SharingHistoriesTest` |
| When, and in the background | `SyncModel`, `SyncJob`, `IosSync` | `SyncTimingTest` |
| What the page and the dot say | `SharingStatus`, `SharingPage` | `SharingStatusTest`, `SharingScreenshotTest` |
| His phone changes nothing | `LocalStore.canEdit`, `ModelCore.mayEdit` | `ShowingTest`, `SharedCalendarTest` |
| Stopping, and nothing left | `Sharing.stop`, `removeCalendar` | `StoppingTest`, `RemovedForGoodTest` |
| The rules number | `Engine.RULES_NUMBER` | `RulesNumberTest` |
| The server | `relay/src` | `relay/test`, `HttpRelayTest`, `RealRelayTest` |
