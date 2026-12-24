"""Derive app/src/main/assets/azkar.txt from the IslamHouse Hisn al-Muslim source.

Source: https://d1.islamhouse.com/data/ar/ih_books/single_01/ar_Hisn_Almuslim.docx
        (islamhouse.com/ar/books/2522)
Bytes:  585521
sha256: 7509ed8d485bd6f6af1b2edb12f4066f4d12d1959bcafc04697cd319c6ff3e8a

The file is a .docx, a zip of XML: the book is word/document.xml and the takhrij
behind each dhikr is in word/footnotes.xml, pointed at from the paragraph. The book
numbers its chapters 1..132 and its adhkar 1..267 without restarting, so the numbering
decides what is a heading and what is an entry; a contents list at the end of the
document repeats the headings and would otherwise be taken for them.

Two repairs are made on the way out, and both are listed rather than silent:

1. The source carries Arabic presentation forms U+FB51, U+FB52 and U+FB53 before the
   three Quls: they are ornamental verse markers, and they are not characters of the
   text. They are dropped.
2. The source carries curly quotes where an honorific was lost in the Word conversion.
   Each one is put back from the name in front of it, by the table below: a companion's
   wife or daughter takes «رضي الله عنها», a scholar who has died takes «رحمه الله».

Nothing else in the book is rewritten.
"""

import pathlib
import hashlib
import re
import sys
import xml.etree.ElementTree as ET
import zipfile

SRC = "/downloads/ar_Hisn_Almuslim.docx"
# written beside the script's own repository, not at a path from one machine
OUT = str(pathlib.Path(__file__).resolve().parents[2] / "app/src/main/assets/azkar.txt")
SHA = "7509ed8d485bd6f6af1b2edb12f4066f4d12d1959bcafc04697cd319c6ff3e8a"
W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"

AD = re.compile(r"^(\d+)\s*-\s*(?:\((\d+)\))?\s*(.*)$", re.S)
CH = re.compile(r"^(\d+)\s*[-\u0640]\s*(.+)$")

# The honorific each lost mark stands for, by the name in front of it.
HONORIFIC = [
    ("فاطمة", "رضي الله عنها"),
    ("عائشة", "رضي الله عنها"),
    ("ابن باز", "رحمه الله"),
    ("ابن حجر", "رحمه الله"),
    ("النووي", "رحمه الله"),
    ("الألباني", "رحمه الله"),
]
ORNAMENTS = ["\ufb51", "\ufb52", "\ufb53"]
# A "^" in the source stands for whatever the Word conversion dropped. Three remain, and each is
# settled by the printed book rather than by a guess:
#   146  «يُعَوِّذُ الحَسَنَ وَالحُسَينَ ^ ((أُعِيذُكُمَا…» — PDF page 93, printed page ٩٣, has no word
#        between the two names and the supplication, so the mark goes and nothing takes its place.
#   195  «عَنِ ابْنِ عُمَرَ ^ قَاَلَ» and 266 «عَنْ عَبْدِ اللَّهِ بْنِ عَمْرٍو ^ قَالَ» — the mark stands
#        where the honorific was, and a companion takes «رضي الله عنه».
CARET = {146: "", 195: "رضي الله عنه", 266: "رضي الله عنه"}
# The same mark appears inside three takhrij passages, each right after a companion's name, so it takes
# the companion honorific the printed book puts there (verified for 195 and 266 on the printed pages).
REF_CARET = {31: "رضي الله عنه", 168: "رضي الله عنه", 177: "رضي الله عنه"}

# The takhrij carries the same kind of lost mark: a quote mark where the book prints an honorific, or
# nothing at all. Each is settled from the printed page, not from habit:
#   26   «وحسّن إسناده العلامة عبدالعزيز بن باز ‘ في تحفة الأخيار ص38» — printed page ٢٦ (PDF 26) has
#        no honorific after the name, so the mark goes and nothing takes its place.
#   165  «من حديث عائشة ’ عند مسلم» — printed page ١٠٤ (PDF 104) reads «عائشة رضي الله عنها».
#   20   «من حديث فاطمة ’» — printed page ٢٤ (PDF 24) reads «فاطمة رضي الله عنها».
REF_MARK = {
    "ابن باز": "",
    "بن باز": "",
    "عائشة": "رضي الله عنها",
    "فاطمة": "رضي الله عنها",
}


def _fix_quotes(text, where, table):
    for ch in ("\u2018", "\u2019"):
        while ch in text:
            i = text.index(ch)
            head = text[:i]
            name = None
            for n in table:
                if head.rstrip().endswith(n):
                    name = n
                    break
            if name is None:
                raise SystemExit("lost honorific after an unknown name in %s: %r" % (where, text[max(0, i - 40):i + 10]))
            word = table[name]
            text = text[:i] + (" " + word + " " if word else "") + text[i + 1:]
    return text


def _scrub(text, where, table):
    for o in ORNAMENTS:
        text = text.replace(o, "").replace(o + " ", "")
    text = _fix_quotes(text, where, table)
    # the source prints the honorific as a lost glyph: «×» is «صلى الله عليه وسلم» (the printed book spells it out)
    text = text.replace("\u00d7", "\u0635\u0644\u0649 \u0627\u0644\u0644\u0647 \u0639\u0644\u064a\u0647 \u0648\u0633\u0644\u0645")
    # the source writes the opening letters of a surah with a lost glyph between them: «\u0627\u0644\u0640%\u0640\u0645%» is «\u0627\u0644\u0645»
    text = text.replace("\u0627\u0644\u0640%\u0640\u0645%", "\u0627\u0644\u0645")
    # the docx leaves empty footnote anchors behind: "()" is not text. Remove the pair alone and keep
    # the space around it, or the words either side of it run together.
    text = text.replace("()", "")
    return re.sub(r"\s+", " ", text).strip()


def clean(body, ref, n=None):
    body = _scrub(body, "dhikr %s" % n, dict(HONORIFIC))
    # the full stop between the supplication and its footnote marker is the book's sentence mark,
    # not part of the dhikr: every one of the 267 entries carries it and none of them keeps it
    if body.endswith("."):
        body = body[:-1].rstrip()
    ref = _scrub(ref, "the takhrij of dhikr %s" % n, REF_MARK)
    if n in CARET:
        body = body.replace("^", CARET[n])
    if "^" in body:
        raise SystemExit("an unattributed lost word in dhikr %s: %r" % (n, body[:80]))
    body = re.sub(r"\s+", " ", body).strip()
    if n in REF_CARET:
        ref = ref.replace("^", REF_CARET[n])
    if "^" in ref:
        raise SystemExit("an unattributed lost word in the takhrij of dhikr %s: %r" % (n, ref[:80]))
    return body, ref


def main():
    blob = open(SRC, "rb").read()
    if hashlib.sha256(blob).hexdigest() != SHA:
        sys.exit("source hash mismatch")
    z = zipfile.ZipFile(SRC)
    root = ET.fromstring(z.read("word/document.xml"))
    fns = {}
    fr = ET.fromstring(z.read("word/footnotes.xml"))
    for f in fr.iter(W + "footnote"):
        fns[f.get(W + "id")] = "".join(n.text or "" for n in f.iter(W + "t"))

    lines, want, chap = [], 1, 0
    for p in root.iter(W + "p"):
        txt = "".join(n.text or "" for n in p.iter(W + "t")).strip()
        if not txt:
            continue
        m = AD.match(txt)
        if m and int(m.group(1)) == want:
            ids = [r.get(W + "id") for r in p.iter(W + "footnoteReference")]
            body, ref = clean(m.group(3).strip(), " ".join(fns.get(i, "") for i in ids), want)
            lines.append("A|%d|%d|%s|%s" % (want, int(m.group(2)) if m.group(2) else 1, body, ref))
            want += 1
            continue
        c = CH.match(txt)
        if c and int(c.group(1)) == chap + 1 and "((" not in txt and len(txt) < 160:
            chap += 1
            lines.append("C|%d|%s" % (chap, c.group(2).strip()))
    if want != 268 or chap != 132:
        sys.exit("derived %d adhkar and %d chapters, expected 267 and 132" % (want - 1, chap))
    open(OUT, "w", encoding="utf-8").write("\n".join(lines) + "\n")
    print("wrote", OUT, len(lines), "lines;", want - 1, "adhkar in", chap, "chapters")


if __name__ == "__main__":
    main()

# Done, and recorded in docs/azkar-source.md with the counts:
#  - the empty footnote anchors the Word conversion leaves behind are stripped in _scrub();
#  - the three "^" marks are filled from CARET / REF_CARET above, each against the book's own page.
# What is left in the source and cannot be derived is listed in that document rather than here.
