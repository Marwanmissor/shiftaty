# The azkar text: where it comes from, and every character that was repaired

## Source

- Book: «حصن المسلم من أذكار الكتاب والسنة», author الشيخ سعيد بن علي بن وهف القحطاني.
- File: IslamHouse's own Word file for the book, https://islamhouse.com/ar/books/2522
  (`https://d1.islamhouse.com/data/ar/ih_books/single_01/ar_Hisn_Almuslim.docx`),
  585,521 bytes, sha256 `7509ed8d485bd6f6af1b2edb12f4066f4d12d1959bcafc04697cd319c6ff3e8a`.
  The PDF on the same page is a scan with no text layer, so the DOCX is the only usable source.
- Permission: IslamHouse's FAQ, https://d1.islamhouse.com/html/faq.htm, answer 2 allows the content to be
  used and republished by any means, unchanged, provided the source is named; answer 12 sends anything
  sold to the rights holder. The app is therefore free, with no ads and no billing. **If selling the app
  is ever proposed, the azkar text comes out until that is settled with the rights holder.**
- Credit shown in the app: «حصن المسلم من أذكار الكتاب والسنة — الشيخ سعيد بن علي بن وهف القحطاني.
  المصدر: موقع دار الإسلام (islamhouse.com)», with the link, under the reader and in the About sheet.

## What the conversion does, and what it does not do

`build_azkar.py` splits the book into chapters and adhkar and writes `app/src/main/assets/azkar.txt`.
It keeps every dhikr exactly as printed, inside the book's own «((...))», with the takhrij the book prints
under it. Two kinds of change are made, and only these two:

1. The empty «()» the Word file leaves where its footnote markers sat is removed, together with the
   period that followed the last one. That is not the book's wording.
2. Eighteen characters that the conversion lost are written out as the words they stand for. They are
   listed below, one by one, with the chapter and dhikr number, so every one can be checked against the
   printed book.

The generator in this repo performs both repairs, so re-importing the book cannot bring the lost glyphs
back. `AzkarTest` fails if any of them reaches the asset again.

## The eighteen repairs

`×` is where the book prints the Prophet's honorific; `^` is where it prints a companion's; `%` is inside
the muqatta'at of surah 32, where the book prints «الم».

| Chapter | Dhikr | Before | After |
| --- | --- | --- | --- |
| 16 | 31 | ^ | رضي الله عنه |
| 28 | 104 | × | صلى الله عليه وسلم |
| 28 | 110 | {الـ%ـم%} | {الم} |
| 28 | 111 | × | صلى الله عليه وسلم |
| 34 | 121 | × | صلى الله عليه وسلم |
| 48 | 146 | ^ | رضي الله عنهما |
| 59 | 164 | × | صلى الله عليه وسلم |
| 62 | 168 | ^ | رضي الله عنه |
| 68 | 177 | ^ | رضي الله عنه |
| 73 | 184 | × | صلى الله عليه وسلم |
| 84 | 195 | ^ | رضي الله عنه |
| 94 | 205 | × | صلى الله عليه وسلم |
| 94 | 205 | × (الثاني في السطر نفسه) | صلى الله عليه وسلم |
| 105 | 217 | × | صلى الله عليه وسلم |
| 129 | 250 | × | صلى الله عليه وسلم |
| 129 | 253 | × | صلى الله عليه وسلم |
| 130 | 262 | × | صلى الله عليه وسلم |
| 131 | 266 | ^ | رضي الله عنه |

Counts: eleven `×`, six `^`, one `%` token — eighteen characters in nineteen spots (dhikr 205 of chapter 94
carries two of them on the same line).

## The Quran text is not touched by any of this

The Quran asset (`app/src/main/assets/quran-uthmani.txt`) comes from Tanzil's plain-text export and is
byte-identical to the file fetched from tanzil.net: sha256
`bf4f57b968d03f4131c070b1e285da9be0e0a108a21c910e872801ca273312c8`, pinned by `QuranTest`. No glyph
mapping, no normalisation and no cleaning of any kind is applied to it. The repairs above live in
`build_azkar.py` alone, which reads the IslamHouse DOCX and nothing else.
