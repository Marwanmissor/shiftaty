# The azkar text: where it comes from, and every character that was repaired

## Source

- Book: «حصن المسلم من أذكار الكتاب والسنة», author الشيخ سعيد بن علي بن وهف القحطاني.
- File: IslamHouse's own Word file for the book, https://islamhouse.com/ar/books/2522
  (`https://d1.islamhouse.com/data/ar/ih_books/single_01/ar_Hisn_Almuslim.docx`),
  585,521 bytes, sha256 `7509ed8d485bd6f6af1b2edb12f4066f4d12d1959bcafc04697cd319c6ff3e8a`.
- Printed book, same page (`https://d1.islamhouse.com/data/ar/ih_books/single_01/ar_Hisn_Almuslim.pdf`),
  2,269,748 bytes, sha256 begins `c9d40a91517f348b`, 159 pages. It has **no text layer**: every page is a
  scanned image, and `pdftotext` returns 159 bytes for the whole file. It therefore cannot be the
  derivation source. It is the arbiter for a word, and every page cited below was read as an image.
- Permission: IslamHouse's FAQ, https://d1.islamhouse.com/html/faq.htm, answer 2 allows the content to be
  used and republished by any means, unchanged, provided the source is named; answer 12 sends anything
  sold to the rights holder. The app is therefore free, with no ads and no billing. **If selling the app
  is ever proposed, the azkar text comes out until that is settled with the rights holder.**
- Credit shown in the app: «حصن المسلم من أذكار الكتاب والسنة — الشيخ سعيد بن علي بن وهف القحطاني.
  المصدر: موقع دار الإسلام (islamhouse.com)», with the link, under the reader and in the About sheet.

## The derivation

`tools/azkar/derive_azkar.py` reads that exact file, refuses to run if its sha256 is not the one above,
and writes `app/src/main/assets/azkar.txt`: **267 adhkar in 132 chapters**. It keeps every dhikr as
printed, inside the book's own «((...))», with the takhrij the book prints under it, and the repeat count
the book states in words.

The takhrij of an entry is the text of the footnotes its paragraph points at (`w:footnoteReference` in
`word/footnotes.xml`). All 267 entries carry their takhrij; the script fails if one comes out empty.

## Repairs, one class at a time

Every repair below is made by the script, so re-importing the book cannot bring the damage back, and
`AzkarTest` fails if any of it reaches the asset again. Each class was settled against the printed book
rather than against habit.

| # | In the source | In the asset | Where | Why |
|---|---|---|---|---|
| 1 | `()` where a footnote marker sat, and the period after the last one | removed | all 267 | The Word file leaves the empty anchor behind. It is not the book's wording, and it printed as `()` in the reader. |
| 2 | a full stop between the supplication and its footnote marker | removed | all 267 | The book's sentence mark, not part of the dhikr. Keeping it printed `)).` at the end of every card. |
| 3 | `ﭑ ﭒ ﭓ` before a verse | removed | 70, 76, 99 | Presentation-form letters the conversion substituted for the verse's opening. The book prints the verse inside «{ }», which the asset keeps. |
| 4 | `{الـ%ـم%}` | `{الم}` | 110 | The surah's opening letters. The `%` is a lost glyph of the same family as `^`. |
| 5 | `×` | `صلى الله عليه وسلم` | 11 entries, all in the takhrij (104, 111, 121, 164, 184, 205, 217, 250, 253, 262, and 111's second spot) | The honorific, in the words the book itself prints elsewhere. Never in the recited text. |
| 6 | `^` in the recited text | nothing, for 146 | 146 | Printed page ٩٣ (PDF 93) has no word between «الحَسَنَ وَالحُسَينَ» and «أُعِيذُكُمَا». |
| 7 | `^` in the recited text | `رضي الله عنه` | 195, 266 | The mark stands where a companion's honorific was. |
| 8 | `^` in the takhrij | `رضي الله عنه` | 31, 168, 177 | Same mark, same class, right after a companion's name. |
| 9 | `‘` after «ابن باز» | removed | 25, 80, 81, 82, 86, 87, 92, 208 | Printed page ٢٦ (PDF 26) reads «وحسّن إسناده العلامة عبدالعزيز بن باز في تحفة الأخيار ص38» with no honorific after the name, so nothing replaces the mark. |
| 10 | `’` after «عائشة» | `رضي الله عنها` | 165, 196 | Printed page ١٠٤ (PDF 104) reads «من حديث عائشة رضي الله عنها عند مسلم 2/671». |
| 11 | `’` after «فاطمة» | `رضي الله عنها` | 20 | Printed page ٢٤ (PDF 24) reads «وفي سنن ابن ماجه من حديث فاطمة رضي الله عنها». |
| 12 | ` )) ،`, ` (( ` and double spaces | `))،`, single space | 27 entries | Spacing only. The old asset printed a gap before every comma that followed a bracket. |

The script does not guess: any `^`, `‘` or `’` it cannot attribute to one of the rules above stops the
derivation with the text around it, and it refuses to run on a source file whose hash has changed.

## What changed against the asset it replaces

The previous asset (`55210876…`) held 265 entries; this one holds 267. The two it was missing are
**29** and **166**. 27 recited texts and 11 takhrij texts differ, by the classes above. The previous
asset also kept the `ﭑ ﭒ ﭓ` glyphs, and had merged the opening of the following dhikr into entries
19, 114, 133, 160 and 162.

`app/src/main/assets/quran-uthmani.txt` is untouched: sha256
`bf4f57b968d03f4131c070b1e285da9be0e0a108a21c910e872801ca273312c8`.

## What the tests check

`AzkarTest` (7 cases): the asset parses, holds 267 adhkar numbered 1..267, carries no `^`, `%`, `()` or
presentation-form glyph, carries no quote mark standing in for an honorific, names its source and its
takhrij for every entry, and the first dhikr reads as the book prints it.
