# Contrast, measured on every theme id the app can draw

The numbers below come from ContrastReportTest, which walks every id UiKit can resolve (UiKit.themeCount(),
34 ids: the 20 rows the picker shows plus the ids an imported, migrated or previously selected theme can still
be on) and prints the WCAG ratio of each pair the app actually draws. Ratios are computed from the resolved
colours, not from the palette table, so a theme that derives its colours at runtime is measured as drawn.

Body text needs 4.5:1 and so does muted text. A status colour used as a label is text too, so it needs 4.5:1.

## What passes on all 34 ids

| Pair | Lowest ratio |
|---|---|
| text on background | 14.33 |
| text on card | 12.43 |
| muted text on background | 4.57 |
| muted text on card | 5.10 |
| second ink on background | 10.73 |

## What fails, with the id and the ratio

| Pair | Ids under 4.5 | Lowest |
|---|---|---|
| accent as text on background | 13, 21, 22, 32 | 3.25 (13) |
| text written on an accent chip | 13 | 3.60 |
| green as text | 1, 2, 4, 21, 22, 30 | 3.94 (1, 2) |
| amber as text | 1, 2, 4, 6, 7, 8, 10, 13, 14, 15, 16, 17, 18, 19 | 3.07 (7) |

The amber rows are every light theme: the amber that reads well on a dark background is too light on a light
one. The accent and green rows are the mid-tone accents, where a fill colour is being used as ink.

## The full table

THEMES 34
T0 dark txt/bg=16.53 txt/card=15.12 muted/bg=6.16 muted/card=5.63 acc/bg=7.14 onAcc/acc=7.23 accInk/bg=11.33 ink2/bg=12.70 green/bg=7.38 amber/bg=8.47 muted=#8B93A1 bg=#0E1013
T1 light txt/bg=16.17 txt/card=17.79 muted/bg=5.44 muted/card=5.98 acc/bg=5.69 onAcc/acc=6.26 accInk/bg=8.51 ink2/bg=12.25 green/bg=3.94 amber/bg=3.49 muted=#5B6472 bg=#F3F4F6
T2 light txt/bg=16.17 txt/card=17.79 muted/bg=5.44 muted/card=5.98 acc/bg=5.69 onAcc/acc=6.26 accInk/bg=8.51 ink2/bg=12.25 green/bg=3.94 amber/bg=3.49 muted=#5B6472 bg=#F3F4F6
T3 dark txt/bg=14.90 txt/card=12.43 muted/bg=8.35 muted/card=6.97 acc/bg=11.26 onAcc/acc=11.33 accInk/bg=11.40 ink2/bg=12.73 green/bg=9.13 amber/bg=9.66 muted=#A5ACB2 bg=#0E0F11
T4 light txt/bg=17.26 txt/card=18.30 muted/bg=8.79 muted/card=9.32 acc/bg=6.05 onAcc/acc=6.42 accInk/bg=8.83 ink2/bg=14.71 green/bg=4.09 amber/bg=3.62 muted=#40484D bg=#F8F8FA
T5 dark txt/bg=19.41 txt/card=17.84 muted/bg=6.80 muted/card=6.25 acc/bg=7.87 onAcc/acc=7.23 accInk/bg=12.49 ink2/bg=14.72 green/bg=9.99 amber/bg=10.58 muted=#8C93A0 bg=#000000
T6 light txt/bg=14.60 txt/card=15.62 muted/bg=5.08 muted/card=5.44 acc/bg=5.89 onAcc/acc=6.41 accInk/bg=8.31 ink2/bg=10.95 green/bg=5.78 amber/bg=3.65 muted=#5F6B6A bg=#F2F6F7
T7 light txt/bg=14.33 txt/card=16.74 muted/bg=4.57 muted/card=5.34 acc/bg=7.36 onAcc/acc=9.53 accInk/bg=9.58 ink2/bg=10.89 green/bg=4.78 amber/bg=3.07 muted=#67645A bg=#E6E2D7
T8 light txt/bg=14.67 txt/card=16.46 muted/bg=4.57 muted/card=5.12 acc/bg=6.79 onAcc/acc=7.61 accInk/bg=8.90 ink2/bg=10.73 green/bg=4.63 amber/bg=3.36 muted=#676E7C bg=#EFF2F7
T9 dark txt/bg=15.43 txt/card=13.93 muted/bg=7.01 muted/card=6.33 acc/bg=7.21 onAcc/acc=7.54 accInk/bg=10.13 ink2/bg=12.50 green/bg=8.10 amber/bg=8.14 muted=#98A2AE bg=#12161C
T10 light txt/bg=16.00 txt/card=17.02 muted/bg=4.83 muted/card=5.14 acc/bg=5.48 onAcc/acc=6.14 accInk/bg=7.63 ink2/bg=11.80 green/bg=4.62 amber/bg=3.30 muted=#6C6A62 bg=#F3F2ED
T11 dark txt/bg=15.23 txt/card=13.82 muted/bg=7.24 muted/card=6.57 acc/bg=8.27 onAcc/acc=8.93 accInk/bg=10.74 ink2/bg=12.41 green/bg=8.01 amber/bg=7.87 muted=#A8A79C bg=#171A18
T12 dark txt/bg=18.80 txt/card=17.31 muted/bg=5.96 muted/card=5.49 acc/bg=9.02 onAcc/acc=9.14 accInk/bg=11.50 ink2/bg=13.94 green/bg=8.81 amber/bg=9.02 muted=#8A8F9C bg=#0D0E12
T13 light txt/bg=16.31 txt/card=18.08 muted/bg=4.60 muted/card=5.10 acc/bg=3.25 onAcc/acc=3.60 accInk/bg=5.18 ink2/bg=11.89 green/bg=4.67 amber/bg=3.25 muted=#686E7D bg=#F2F3F7
T14 dark txt/bg=14.94 txt/card=12.79 muted/bg=6.80 muted/card=5.82 acc/bg=7.81 onAcc/acc=8.78 accInk/bg=10.88 ink2/bg=12.10 green/bg=9.13 amber/bg=7.84 muted=#98A6A4 bg=#151C24
T15 dark txt/bg=15.43 txt/card=13.87 muted/bg=6.86 muted/card=6.16 acc/bg=7.49 onAcc/acc=7.59 accInk/bg=10.41 ink2/bg=12.37 green/bg=8.55 amber/bg=8.73 muted=#A9A292 bg=#1B1A16
T16 light txt/bg=16.58 txt/card=18.58 muted/bg=4.84 muted/card=5.43 acc/bg=5.78 onAcc/acc=6.48 accInk/bg=8.10 ink2/bg=12.31 green/bg=4.69 amber/bg=3.54 muted=#6B6A64 bg=#F3F2ED
T17 dark txt/bg=16.58 txt/card=15.31 muted/bg=6.56 muted/card=6.06 acc/bg=7.67 onAcc/acc=7.64 accInk/bg=10.71 ink2/bg=12.98 green/bg=9.12 amber/bg=8.34 muted=#9A9A93 bg=#131313
T18 light txt/bg=14.38 txt/card=15.35 muted/bg=4.61 muted/card=4.92 acc/bg=4.52 onAcc/acc=5.16 accInk/bg=6.56 ink2/bg=10.52 green/bg=4.54 amber/bg=5.17 muted=#726B61 bg=#F4EFEB
T19 dark txt/bg=14.35 txt/card=13.10 muted/bg=6.08 muted/card=5.55 acc/bg=7.85 onAcc/acc=7.20 accInk/bg=10.06 ink2/bg=11.40 green/bg=8.06 amber/bg=7.37 muted=#A69C90 bg=#221F1A
T20 dark txt/bg=17.60 txt/card=16.21 muted/bg=6.15 muted/card=5.67 acc/bg=7.99 onAcc/acc=7.88 accInk/bg=11.54 ink2/bg=13.42 green/bg=8.87 amber/bg=8.10 muted=#9A93AE bg=#181423
T21 light txt/bg=14.89 txt/card=17.48 muted/bg=4.57 muted/card=5.37 acc/bg=3.93 onAcc/acc=4.90 accInk/bg=3.93 ink2/bg=11.18 green/bg=4.16 amber/bg=4.74 muted=#686570 bg=#E8E4F5
T22 light txt/bg=13.69 txt/card=16.14 muted/bg=4.63 muted/card=5.46 acc/bg=4.35 onAcc/acc=5.13 accInk/bg=4.35 ink2/bg=10.20 green/bg=4.46 amber/bg=3.37 muted=#5D6B79 bg=#E8EDF1
T23 dark txt/bg=17.94 txt/card=16.14 muted/bg=6.90 muted/card=6.21 acc/bg=6.63 onAcc/acc=6.97 accInk/bg=9.39 ink2/bg=13.88 green/bg=8.01 amber/bg=8.05 muted=#8FA3B5 bg=#081827
T24 light txt/bg=21.00 txt/card=21.00 muted/bg=8.86 muted/card=8.86 acc/bg=6.32 onAcc/acc=6.32 accInk/bg=6.32 ink2/bg=18.10 green/bg=6.63 amber/bg=6.80 muted=#4A4A4A bg=#FFFFFF
T25 dark txt/bg=21.00 txt/card=21.00 muted/bg=12.55 muted/card=12.55 acc/bg=7.80 onAcc/acc=7.80 accInk/bg=10.99 ink2/bg=18.26 green/bg=11.20 amber/bg=12.13 muted=#C8C8C8 bg=#000000
T26 light txt/bg=16.98 txt/card=18.50 muted/bg=5.04 muted/card=5.49 acc/bg=5.69 onAcc/acc=6.31 accInk/bg=5.69 ink2/bg=12.69 green/bg=4.68 amber/bg=3.58 muted=#6E675C bg=#F6F3EC
T27 dark txt/bg=16.47 txt/card=15.42 muted/bg=6.08 muted/card=5.69 acc/bg=9.79 onAcc/acc=9.50 accInk/bg=12.85 ink2/bg=12.69 green/bg=9.19 amber/bg=8.39 muted=#9A9285 bg=#14120E
T28 light txt/bg=15.37 txt/card=16.69 muted/bg=4.77 muted/card=5.18 acc/bg=5.22 onAcc/acc=5.67 accInk/bg=5.22 ink2/bg=11.18 green/bg=5.22 amber/bg=3.66 muted=#63706A bg=#F5F6F1
T29 dark txt/bg=16.67 txt/card=15.47 muted/bg=6.72 muted/card=6.24 acc/bg=8.11 onAcc/acc=8.29 accInk/bg=10.91 ink2/bg=13.11 green/bg=8.11 amber/bg=8.29 muted=#8FA096 bg=#0F1512
T30 light txt/bg=13.64 txt/card=15.54 muted/bg=4.62 muted/card=5.26 acc/bg=4.68 onAcc/acc=5.41 accInk/bg=4.68 ink2/bg=10.13 green/bg=4.48 amber/bg=3.43 muted=#78685B bg=#F6EDE4
T31 dark txt/bg=16.32 txt/card=15.21 muted/bg=5.83 muted/card=5.44 acc/bg=7.09 onAcc/acc=6.99 accInk/bg=10.36 ink2/bg=12.48 green/bg=9.12 amber/bg=8.33 muted=#A08D7C bg=#171210
T32 light txt/bg=15.55 txt/card=18.88 muted/bg=5.51 muted/card=6.69 acc/bg=4.26 onAcc/acc=5.17 accInk/bg=4.26 ink2/bg=12.14 green/bg=4.67 amber/bg=3.27 muted=#5C5C5C bg=#E9E9E9
T33 dark txt/bg=18.86 txt/card=17.65 muted/bg=8.28 muted/card=7.75 acc/bg=6.43 onAcc/acc=6.56 accInk/bg=8.79 ink2/bg=15.05 green/bg=8.63 amber/bg=8.83 muted=#A8A8A8 bg=#0B0B0B
