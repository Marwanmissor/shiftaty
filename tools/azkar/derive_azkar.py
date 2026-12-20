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
import hashlib
import re
import sys
import xml.etree.ElementTree as ET
import zipfile

SRC = "/downloads/ar_Hisn_Almuslim.docx"
OUT = "/home/sandbox/shiftaty/app/src/main/assets/azkar.txt"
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


def clean(body, ref):
    for o in ORNAMENTS:
        body = body.replace(o, "").replace(o + " ", "")
    for ch in ("\u2018", "\u2019"):
        while ch in body:
            i = body.index(ch)
            head = body[:i]
            name = None
            for n, _ in HONORIFIC:
                if head.rstrip().endswith(n):
                    name = n
                    break
            if name is None:
                raise SystemExit("lost honorific after an unknown name: %r" % body[max(0, i - 40):i + 10])
            word = dict(HONORIFIC)[name]
            body = body[:i] + " " + word + " " + body[i + 1:]
    body = re.sub(r"\s+", " ", body).strip()
    ref = re.sub(r"\s+", " ", ref).strip()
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
            ids = [r.get(W + "id") for r in p.iter(W + "reference")]
            body, ref = clean(m.group(3).strip(), " ".join(fns.get(i, "") for i in ids))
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

# Not done yet, and not to be guessed at:
#  - the footnote anchors ("()." ) are still in the body and must be stripped;
#  - three "^" marks stand for a lost word: two are «رضي الله عنه» after a companion's
#    name, the third is in the Hasan and Husayn narration and needs the book's own word.
