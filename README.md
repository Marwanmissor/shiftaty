<div dir="rtl">

# شيفتاتي

**رستر واحد لكل مستشفياتك: مستشفيين، مستهدف لكل واحد، وكل ساعة محسوبة لوحدها.**

أبلكيشن أندرويد لرستر الشيفتات، معمول لممرض بيشتغل في أكتر من مكان، وشغال أوفلاين بالكامل من غير صلاحية إنترنت.

`أندرويد 5.0+` · `Java` · `صفر مكتبات` · `مفيش صلاحية إنترنت`

---

## ليه عملت التطبيق

أنا ممرض في مصر وبشتغل في مستشفيين. جربت أبلكيشنات الرستر الجاهزة، وكلها بتفترض إنك بتشتغل في مكان واحد: مستشفى واحد، مستهدف واحد، لون واحد في التقويم. فكنت بفتح أبلكيشنين وأنا بعمل الرستر، أو برسم الشهر على ورق، وبقعد أحسب الساعات بإيدي كل ما حد يسألني "فاضل لك كام شيفت؟".

شيفتاتي اتعمل للحالة دي بالظبط. مش نسخة تانية من أبلكيشن رستر: هو مبني من الأول على إن الشهر ممكن يكون مقسوم بين مستشفيين، وكل واحد له مستهدفه وساعاته.

## الميزة الأساسية: مستشفيين في رستر واحد

مش محتاج تشغّل أبلكيشن لكل مستشفى، ولا تفتكر مين قال إيه. كل يوم في التقويم بيتلوّن بلون المستشفى اللي فيه، والمستهدف بيتقسم على المستشفيين لوحده:

- **مستهدف لكل مستشفى**: مثلاً 17 شيفت في المستشفى الأول و15 في التاني، والتطبيق بيحسب كل واحد لوحده ويجمعهم.
- **كل مستشفى بلونه**: التقويم بيوريك الشهر كله في نظرة واحدة، وتعرف إنت فين إمتى.
- **تفصيل في الإحصائيات**: كام شيفت وكام ساعة عملت في كل مستشفى، جنب الإجمالي.
- **مستشفياتك بمسمياتك**: تكتب اسم المستشفى بالعربي وتختار لونه، والاسم الإنجليزي بيتولّد لوحده (أسماء الأعلام بتتكتب صوتيًا، والكلمات المشهورة بتترجم)، وتقدر تعدّله.
- **زيادة على اتنين**: لو جالك مستشفى تالت، ضيفه بنفس الطريقة.

## صور من التطبيق

| شاشة اليوم | التقويم | حاسبة الشيفتات |
|:---:|:---:|:---:|
| <img src="docs/day-ar.png" width="240" alt="شاشة اليوم"> | <img src="docs/calendar-ar.png" width="240" alt="التقويم"> | <img src="docs/calculator-ar.png" width="240" alt="حاسبة الشيفتات"> |
| حلقة التقدم والمستهدف لكل مستشفى، عدّاد الشيفت الجاي، وأسبوعك الجاي | الشهر كله بألوان المستشفيين، والرغبات جنبه | إجازة ولا تبديل، وتعرف هتوصل للمستهدف ولا لأ |

| الإعدادات | الثيم الأسود AMOLED |
|:---:|:---:|
| <img src="docs/settings-ar.png" width="240" alt="الإعدادات"> | <img src="docs/amoled-ar.png" width="240" alt="الثيم الأسود AMOLED"> |
| المستشفيات وألوانها، ومواعيد وساعات كل نوع شيفت | أسود حقيقي على شاشة OLED، وحركة الخلفية بتقف عشان البطارية |

## المميزات

### الرستر

- تبويبين جنب بعض: **الرغبات** (اللي طلبته) و**الرستر الفعلي** (اللي نزل عليك)، وتقدر تقارن بينهم وتعرف اللي جالك واللي طلبته ومالقيتوش.
- ضيف شيفت بدوسة على اليوم، أو دوسة مطولة لتحديد أيام كتير وتعبئتهم مرة واحدة.
- تكرار شيفت كل عدد أيام لحد آخر الدورة.
- نسخ أسبوع كامل على الأسابيع اللي بعده، أو نسخ الدورة اللي فاتت كلها.
- تراجع (Undo) عن آخر تغيير.
- سجل تبديلات مع الزمايل: مين مدين لمين وبدّل إيه.
- اليوم اللي مفيش فيه شيفت بيتحسب "أوف" لوحده، فمش لازم تعلّم كل يوم فاضي.

### المستهدف والتقدم

- المستهدف بيتكتب **بالشيفتات**، والتطبيق بيحوّلها ساعات حسب "الشيفت المستهدف" اللي تختاره: 12 أو 18 أو 24 ساعة. الحقلين مربوطين في الاتجاهين: تكتب 10 شيفتات يطلع 120 ساعة، وتكتب 120 ساعة يطلع 10 شيفتات.
- حلقة تقدم في شاشة اليوم: النسبة، الساعات اللي اتعملت من الإجمالي، وفاضل كام شيفت وكام ساعة.
- تفصيل لكل مستشفى تحت الحلقة.
- مقارنة بالدورة اللي فاتت: الساعات والشيفتات زادت ولا قلت، ومتوسط الشيفتات في الدورة.
- تقدر تخلي العرض كله بالشيفتات بدل الساعات بضغطة من الإعدادات.

### الحضور والغياب

- لكل شيفت حالة حضور: **حضر بدري، اتأخر، اتخصم لي، إجازة، غياب**.
- الحالات بتتجمع: تقدر تحط "حضر بدري" و"اتخصم لي" على نفس الشيفت، لأن الاتنين حصلوا.
- سبب الخصم بيتكتب ويتطبع في تقرير الدورة.
- تقرير الدورة فيه ملخص الحضور، التأخيرات، الخصومات وأسبابها، وكل شيفتات الشهر.

### التذكيرات والتحذيرات

- تنبيه **12 ساعة قبل** كل شيفت، وتنبيه تاني **ساعة قبلها** لو حبيت.
- عداد تنازلي للشيفت الجاي في شاشة اليوم.
- تنبيه بكرا الساعة 8 مساءً لو عندك شيفت تاني يوم.
- تحذير **تعارض**: شيفتين بيتقاطعوا في نفس اليوم.
- تحذير **راحة**: أقل من 11 ساعة راحة بين شيفتين.
- تحذير **إرهاق**: 4 ليالي ورا بعض.
- **حد ساعات أسبوعي** تختاره، والتطبيق ينبهك لما تعديه.
- تذكير بميعاد تقديم رغبات الشهر الجاي.
- الشيفتات اللي إجازة أو غياب مش بتدخل في أي تحذير من دول، لأنها مش شغل أصلًا.

### الإجازات والتبديل

- رصيد إجازات سنوي، وكم يوم استخدمت وكم فاضل.
- حاسبة الشيفتات: تكتب عدد أيام الإجازة والشيفتات المبدلة، وتشوف هتوصل للمستهدف ولا فاضل كام شيفت. يوم الإجازة بيحسب 12 ساعة، والتبديل مش بيغيّر الساعات فمش بيحرّك المستهدف.

### التصدير والمشاركة

- **PDF**: ورقة A4 عرضية للطباعة، كل مستشفى في سطر والأيام فوق، وده اللي تعلّقه في الأوضة أو توديه للإدارة.
- **صورة PNG** للرستر.
- **صورة ستوري** جاهزة للمشاركة.
- **نص جاهز** للواتساب لو حد سألك على الشهر.

### البيانات والنسخ الاحتياطي

- كل حاجة على تليفونك، في قاعدة بيانات محلية. مفيش حساب، ومفيش سيرفر.
- نسخة احتياطية بضغطة، واسترجاع بيتحقق من الملف الأول: الرستر بيتستبدل في خطوة واحدة، وملف بايظ مش بيغيّر حاجة.
- **نسخة تلقائية كل أسبوع** في فولدر تختاره أنت، على Drive أو على التليفون.

### الشكل واللغة

- عربي وإنجليزي. الواجهة بتتبع لغة التليفون، وفي اختيار يدوي من الإعدادات.
- ثيمات مطفية فاتحة وداكنة، حسب النظام، مونيت بياخد ألوانه من خلفية التليفون، وأسود AMOLED حقيقي.
- ويدجت على الشاشة الرئيسية بشيفت النهاردة وبكرا.
- الحركة خفيفة، وبتقف لوحدها في وضع توفير البطارية.

## إزاي الحساب بيمشي

### ساعات كل نوع شيفت

كل نوع شيفت له ساعات محسوبة، وتقدر تعدّل ساعة البداية وعدد الساعات لأي نوع من الإعدادات:

| الشيفت | المعنى | الساعات |
|:---|:---|:---:|
| داي | 8ص إلى 8م | 12 |
| نايت / C | 8م إلى 8ص | 12 |
| X | يوم كامل | 24 |
| A | 8ص إلى 2م | 6 |
| B | 2م إلى 8م | 6 |
| AC | صباحي + ليلي | 18 |
| BC | صباحي + ليلي | 18 |

### المستهدف

المستهدف بيتخزن **بالساعات**. اللي بتكتبه شيفتات، والتطبيق بيضربه في عدد الساعات اللي تختاره للشيفت المستهدف (12 أو 18 أو 24)، والقيمة الناتجة هي اللي بتتقارن بيها.

مثال: مستشفى 1 مستهدفه 17 شيفت × 12 ساعة = 204 ساعة، ومستشفى 2 مستهدفه 15 شيفت × 12 = 180 ساعة، والإجمالي 384 ساعة في الشهر.

### إيه اللي بيتحسب شغل

- **الساعات اللي اتعملت** بتتحسب لحد النهاردة بس. **المخطط** بيحسب الدورة كلها، فتقدر تشوف الشهر كامل من أوله.
- **الإجازة** (سواء يوم نوعه إجازة أو شيفت متعلّم عليه إجازة): 12 ساعة بتتحسب في الشهر وبتتحسب يوم إجازة، بس مش ساعات شغل في المستشفى، ومش بتظهر في تفصيل المستشفيين.
- **الغياب**: الشيفت بيفضل في المخطط (لأنه كان نازل عليك فعلًا)، ومش بيضيف أي ساعة شغل.
- الشيفتات اللي إجازة أو غياب مش بتدخل في تحذيرات الراحة والإرهاق، ولا في حد الساعات الأسبوعي، ولا في عداد الشيفت الجاي، ولا في تذكيرات الشيفت.

### الدورة

- بداية الدورة تختارها من الإعدادات (1 يعني أول الشهر)، والمقارنة بتتم مع الدورة اللي قبلها بنفس الطول.
- الأرقام كلها للدورة اللي إنت فيها، ومفيش أرقام متجمّعة من شهور قديمة بتلخبط الحساب.

## للمطورين

- **Java**، موديول واحد، حوالي 6,500 سطر في 27 كلاس. مفيش أي مكتبة في التطبيق نفسه: الواجهة كلها متبنية بالكود، ومفيش layouts غير ويدجت الهوم سكرين.
- `minSdk 21` (أندرويد 5.0)، `targetSdk 34`، `compileSdk 34`، AGP 8.2.2.
- **مفيش صلاحية إنترنت في المانيفست خالص.** الصلاحيات الموجودة: إشعارات، وإعادة التشغيل بعد الريستارت. مفيش أي بيانات بتطلع من التليفون، لأن التطبيق أصلًا مش قادر يفتح اتصال.
- **التخزين**: SQLite، مع ترحيل تلقائي من التخزين القديم من غير ما حد يخسر رستره.
- **التذكيرات**: `AlarmManager` + receiver بيصحى بعد ريستارت التليفون.
- **النسخ الاحتياطي**: ملف JSON بيتكتب في فولدر بتختاره بنظام SAF، فمش محتاج صلاحية تخزين.
- **اختبارات**: اختبارات وحدة للمنطق بس (الدورة، الرستر، الأوقات، الحضور، الإرهاق، المستهدف، أسماء المستشفيات)، من غير أندرويد، + اختبارات Robolectric بتصوّر الشاشات الحقيقية على الكمبيوتر.
- **الترجمة**: كل النصوص في `res/values` و`res/values-ar`، واللغة بتتغيّر من جوه التطبيق من غير ريستارت.

## التحميل

التطبيق **مش موجود على Google Play ولا على أي متجر**، والكود هنا هو التطبيق كله.

1. افتح الفولدر في Android Studio (AGP 8.2.2)، وهو بيولّد الـ Gradle wrapper لوحده.
2. `Build > Build APK`، وسطّب الـ APK على التليفون.
3. أندرويد بيطلع رسالة "المطوّر غير موثّق" لأي أبلكيشن بيتسطّب من برة المتجر. دي حاجة عادية وبتختفي لو الأبلكيشن اتنشر على Play.

</div>

---

# Shiftaty

**One roster for every hospital you work at: two employers, a target for each, and every hour counted separately.**

An Android shift roster for people who work at more than one place, built offline with no internet permission at all.

`Android 5.0+` · `Java` · `zero libraries` · `no INTERNET permission`

## Why it exists

I'm a nurse in Egypt and I work at two hospitals. Every roster app I tried assumes one employer: one hospital, one target, one colour on the calendar. So I kept two apps open while planning the month, or drew the roster on paper, and recalculated my hours by hand every time someone asked how many shifts I had left.

Shiftaty is built for that case from the first line. It isn't another skin on a single-employer roster: the month itself is allowed to be split between hospitals, each with its own target and its own hours.

## The headline feature: two hospitals in one roster

- **A target per hospital.** 17 shifts at one and 15 at the other, tracked separately and added together.
- **A colour per hospital.** The whole month reads at a glance, so you know where you are on which day.
- **A per-hospital breakdown** in the stats, next to the total.
- **Your own hospital names.** Type the Arabic name, pick a colour, and the English name is derived for you (common words translated, proper names transliterated), and stays editable.
- **More than two is fine.** Add a third the same way.

## Screenshots

| Day | Calendar | Shift calculator |
|:---:|:---:|:---:|
| <img src="docs/day-ar.png" width="240" alt="Day screen"> | <img src="docs/calendar-ar.png" width="240" alt="Calendar"> | <img src="docs/calculator-ar.png" width="240" alt="Shift calculator"> |
| Progress ring and target per hospital, the next-shift countdown, and next week at a glance | The month coloured by hospital, with wishes alongside | Leave days and swaps, and what's left to target |

| Settings | AMOLED black theme |
|:---:|:---:|
| <img src="docs/settings-ar.png" width="240" alt="Settings"> | <img src="docs/amoled-ar.png" width="240" alt="AMOLED black theme"> |
| Hospitals and their colours, start time and hours per shift type | True-black surfaces on OLED, with the animated background switched off |

## Features

### The roster

- **Wishes** and **actual roster** side by side, so you can compare what you asked for with what you were given.
- Add a shift with one tap, or long-press to select many days and fill them at once.
- Repeat a shift every N days until the end of the cycle.
- Copy a week forward, or copy last cycle's roster day by day.
- Undo the last change.
- A swap log with colleagues: who owes whom, and what was swapped.
- Empty days count as off on their own, so you never mark a day off.

### Target and progress

- The target is entered **in shifts**, converted to hours by the hours-per-target-shift you choose: 12, 18 or 24. The two fields are linked both ways: 10 shifts becomes 120 hours, and 120 hours becomes 10 shifts.
- A progress ring on the day screen: percentage, hours worked out of the total, and how many shifts and hours are left.
- A per-hospital breakdown under the ring.
- A comparison against the previous cycle: more or fewer hours and shifts, and the average shifts per cycle.
- Switch the whole display between shifts and hours with one tap.

### Attendance

- Per-shift attendance: **arrived early, late, deducted, leave, absence**.
- States combine, so "arrived early" and "deducted" can both be true for one shift.
- A deduction reason is recorded and printed in the cycle report.
- The cycle report carries attendance totals, late arrivals, deductions with reasons, and every shift in the month.

### Reminders and warnings

- A reminder **12 hours before** each shift, and an optional second one **an hour before**.
- A countdown to the next shift on the day screen.
- A "you have a shift tomorrow" reminder at 8 PM.
- A **conflict** warning when two shifts overlap.
- A **rest** warning when there are less than 11 hours between two shifts.
- A **fatigue** warning after 4 nights in a row.
- A **weekly hour limit** you set, with an alert when you pass it.
- A reminder for the wishes deadline next month.
- Shifts marked leave or absence never trigger any of these, because they aren't work.

### Leave and swaps

- A yearly leave balance, with days used and days left.
- A shift calculator: enter leave days and swapped shifts, and see whether you reach the target and what's left. A leave day counts 12 hours, and a swap keeps the same hours, so it doesn't move the target.

### Export and share

- **PDF**: an A4 landscape sheet for printing, one row per hospital and days across the top, the sheet you pin up at home or hand to admin.
- **PNG** of the roster.
- A **story image** ready to share.
- **Share as text** for WhatsApp when someone asks about your month.

### Data and backup

- Everything stays on your phone in a local database. No account, no server.
- One-tap backup, and a restore that validates the file first: the roster is replaced in a single transaction, so a damaged file changes nothing.
- **An automatic weekly backup** into a folder you pick, on Drive or on the phone.

### Look and language

- Arabic and English. The UI follows the phone language, with a manual switch in settings.
- Matte light and dark themes, follow-system, Monet colours from the wallpaper, and a true-black AMOLED theme.
- A home-screen widget with today's and tomorrow's shift.
- Motion that stops on its own in battery saver.

## How the math works

### Hours per shift type

Each type has counted hours, and the start hour and hours of any type are editable in settings:

| Shift | Meaning | Hours |
|:---|:---|:---:|
| Day | 8am to 8pm | 12 |
| Night / C | 8pm to 8am | 12 |
| X | full day | 24 |
| A | 8am to 2pm | 6 |
| B | 2pm to 8pm | 6 |
| AC | morning then night | 18 |
| BC | morning then night | 18 |

### The target

Targets are stored **in hours**. You enter shifts, the app multiplies by the hours per target shift (12, 18 or 24), and that result is what progress is measured against.

Example: hospital 1 at 17 shifts × 12 hours = 204 hours, hospital 2 at 15 × 12 = 180 hours, 384 hours in total for the cycle.

### What counts as work

- **Worked hours** are counted up to today only. **Planned** covers the whole cycle, so the month is legible from day one.
- **Leave** (a leave day, or a shift marked leave) counts 12 hours toward the cycle and counts as a leave day, but never as hours worked in a hospital, and it stays out of the per-hospital breakdown.
- **Absence** keeps the shift in planned, because it was rostered, and adds no worked hours.
- Shifts marked leave or absence are excluded from rest and fatigue warnings, the weekly hour limit, the next-shift countdown and shift reminders.

### The cycle

- The cycle start day is yours to set (1 means the first of the month), and comparisons run against the previous cycle of the same length.
- All numbers belong to the cycle you're in, with no rolling totals from older months muddying the count.

## For developers

- **Java**, one module, about 6,500 lines across 27 classes. The app itself has no third-party libraries: the UI is built in code, and there are no layout XML files except the widget's.
- `minSdk 21` (Android 5.0), `targetSdk 34`, `compileSdk 34`, AGP 8.2.2.
- **No INTERNET permission in the manifest at all.** The permissions present are notifications and boot-completed. No data leaves the phone, because the app cannot open a connection.
- **Storage**: SQLite, with an automatic migration from the older preferences storage so nobody loses a roster.
- **Reminders**: `AlarmManager` plus a receiver that reschedules after a reboot.
- **Backup**: JSON written into a folder the user picks through SAF, so no storage permission is needed.
- **Tests**: pure-logic unit tests (cycle, roster store, shift times, attendance, fatigue, targets, hospital names) that need no Android, plus Robolectric screenshot tests that render the real screens off-device.
- **Localisation**: all strings in `res/values` and `res/values-ar`, with an in-app language override and no restart.

## Download

The app is **not on Google Play or any other store**. The code here is the whole app.

1. Open the folder in Android Studio (AGP 8.2.2); it generates the Gradle wrapper for you.
2. `Build > Build APK`, then install the APK on the phone.
3. Android shows "developer identity not verified" for any app installed outside a store. That's normal, and it goes away only through a store listing.
