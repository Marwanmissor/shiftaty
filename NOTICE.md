# Third-party content in Shiftaty

The app's own code is all rights reserved (see the last section). Nothing in this repository grants any right
over the three things below: each one is used under its owner's terms, restated here in that owner's words.

Two consequences, stated plainly because a repository without a licence file can still be read as granting more
than it does:

- **Nothing here grants a right over the Quran text, the azkar text or the fonts.** They cannot be sold, changed
  or relicensed. The Quran text may not be changed at all, and every copy has to name Tanzil and link to
  tanzil.net.
- **The app stays free.** The azkar text is used on IslamHouse's condition that it is not sold, so a paid version of
  this app - or one carrying ads or billing over this text - is not covered by anything in this repository. That
  condition is the text owner's, not a preference of the app's author, and no licence file here can relax it.

The app ships three kinds of content that are not its own code. Each one is used under the terms its owner
states, and each one is credited inside the app as well as here.

## The Quran text

- File: `app/src/main/assets/quran-uthmani.txt`, the Uthmani text as Tanzil publishes it, byte for byte
  (sha256 `bf4f57b968d03f4131c070b1e285da9be0e0a108a21c910e872801ca273312c8`), with Tanzil's own metadata
  `quran-data.xml`.
- Source: Tanzil Project, https://tanzil.net — terms at https://tanzil.net/download/.
- Terms, verbatim: "Permission is granted to copy and distribute verbatim copies of the Quran text provided
  here, but changing the text is not allowed. The text can be used in any website or application, provided
  that its source (Tanzil Project) is clearly indicated, and a link is made to tanzil.net."
- What the app does: it shows the text unchanged, names Tanzil under the reader on every screen, and links
  to tanzil.net from the reader and from the About sheet. No normalisation, trimming or reordering is
  applied to the file, and `QuranTest` pins its sha256.

## The azkar text

- File: `app/src/main/assets/azkar.txt`, built from IslamHouse's own Word file for «حصن المسلم من أذكار
  الكتاب والسنة» by الشيخ سعيد بن علي بن وهف القحطاني (https://islamhouse.com/ar/books/2522).
- Source and terms: IslamHouse, https://d1.islamhouse.com/html/faq.htm — answer 2 allows the content to be
  used and republished by any means, unchanged, provided the source is indicated; answer 12 refers anything
  sold to the rights holder.
- What the app does: it shows every dhikr exactly as the book prints it, inside the book's own «((...))»,
  with the takhrij the book gives under it. The credit names the author and IslamHouse, with a link, under
  the reader and in the About sheet. `docs/azkar-source.md` records the source file and every character the
  conversion repaired, one by one.
- **The app is free: no ads, no billing, no purchases. If selling it is ever proposed, the azkar text comes
  out of the app until that is settled with the rights holder.**

## The fonts

Both ship in `app/src/main/assets/fonts` and are used for the interface and for the Quran and azkar text.

- IBM Plex Sans Arabic — Copyright © 2017 IBM Corp. with Reserved Font Name "Plex", licensed under the SIL
  Open Font License, Version 1.1 (https://openfontlicense.org).
- Scheherazade New — Copyright (c) 1994-2026, SIL Global (https://www.sil.org/), with Reserved Font Names
  "Scheherazade" and "SIL", licensed under the SIL Open Font License, Version 1.1.

The SIL Open Font License allows the fonts to be bundled and redistributed with an application, including a
commercial one, as long as they are not sold on their own and the copyright notice travels with them. This
file is that notice.

## The app's own code

The app's own source code is **all rights reserved**. It is not licensed for reuse: no one may copy,
modify, redistribute or publish it, in whole or in part, without the author's written permission. This is
deliberate, not an oversight, and the absence of a licence file is the decision rather than a gap.

The third-party texts and fonts above keep their own terms, and those terms are unaffected by this one.
