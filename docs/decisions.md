# Decisions

His decisions, in the order he made them. Each one is dated the day he gave it, and the code follows the entry, not
the other way round. When an entry here and a comment in the code disagree, this file is right and the code is the
thing that is wrong.

---

## 23 December 2026

Answers to the external review of the counting and the screens. Numbers one and three change what the app shows; two
and five confirm what it already does; four takes a promise out of the README.

1. **Two tracks at one hospital count apart, not together.** The hospital's figure and its target are split per track:
   10 of 10 and 6 of 6, never 16 of 16. This changes what the screen shows for anyone who keeps a second track at the
   same place, and he knows it.

2. **Fractions stay as they are.** 4.8 stays 4.8 and the shortfall stays «ناقص ٠.٣». The display does not move to
   4¾ and ¼.

3. **A shift that has not started yet is not counted.** Today's upcoming shift does not appear in the weekly bars or
   in the streak until it begins, the same rule the rings and the attendance figure already follow.

4. **The weekly-limit promise comes out.** It is not being built, so it is gone from the README rather than
   implemented. Nothing else in the app promises it.

5. **Android 5 stays the oldest supported version.** minSdk does not move.
