# 0104. Her answer ends with his code

- Status: Accepted
- Date: 2026-12-26
- Amends: [0102](0102-her-calendar-on-his-phone-read-only.md)

## Context

His code can be used for five minutes, and then his phone no longer looks for her answer. Hers did not know that. An
answer that could not be sent, as when the connection dropped or she left the page, waited with no limit and could be
sent hours later. Her phone then said that her calendar was sent, with no dot for a day, though his could never open
it. If she was changing phones, the first phone lost the calendar and the second never had it.

## Decision

The owner asked on 26 December 2026 for this fault to be shown by a test, and it was. How to put it right was settled
while building.

- **No answer after five minutes.** Her phone does not send an answer later than `CODE_SHOWN` after she scanned the
  code. It forgets that sharing's key, and goes on sharing with the first phone if there was one
  (`SharingWork.answerTaken`, `PairingTest.herAnswerIsNotLeftOnceHisCodeIsOver`). Until then the open Sharing page
  tries every few seconds, for two minutes.
- **An answer that got through counts.** When only the relay's word that it came was lost, her phone finds its answer
  there later, or his receipt, and sharing goes on (`PairingTest.anAnswerThatGotThroughCountsThoughTheCodeIsOver`).
  When it finds neither, his phone may still have the calendar, so it leaves the note that sharing ended, and his
  phone removes it at its next check (`PairingTest.aCalendarThatNobodyHeardCameIsTakenOffHisPhone`).
- **She is told until she has read it.** The Sharing page says that the other phone did not get her calendar, and to
  show a new code there (`SharingLine.NOT_RECEIVED`). The line and its dot stay until she taps OK, shares again, stops,
  or shows another phone's calendar on this one. She is told the same when a later sync finds that someone else
  answered the code, or when the page closed as it was found, which nothing said before.

## Consequences

- A connection that comes back after five minutes no longer finishes the pairing. She scans a new code.
- Her phone counts from when she scanned, so for up to five minutes more it can still send an answer that his phone no
  longer looks for. Then the dot says after a day that no receipt came, and a phone she shared with before has already
  lost the calendar, as ADR 0102 ends it once the relay has her answer. A new code puts it right. Keeping the first
  phone until the second answers was tried, and left out: it can leave her calendar on a phone she means to end.
- While she has no connection, the page still says that changes are waiting to be sent, even once the code is over, as
  her phone cannot yet know whether an earlier try got through.
- If her clock is turned back in those five minutes, her phone gives up early and says so.
