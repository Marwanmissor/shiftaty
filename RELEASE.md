# Release checklist

Every build that reaches a phone passes all of this on the commit it was built from, and the report names the counts.

1. **Scenario suite green** - `ScenarioTest`. Whole months built through the same store the app writes, with every
   expected figure typed into the test by hand from the counting model: a shift is worth its own hours, those hours
   are units over that hospital's chosen unit, a target is compared in units, leave counts its hours and not as work,
   an absence keeps its hours scheduled and adds nothing worked, and no unit-bearing number adds two hospitals.
   Nothing is read back from the code under test. A feature that touches counting ships with a scenario for it.
2. **Arithmetic tests green** - the whole non-render suite, `TargetTest`, `UnitCountTest`, `PeriodCalcTest`,
   `StatsAgreementTest`, the export tests and the rest.
3. **Render pass green** - every method in `ShotTest`, run in batches of about six: a full run in one JVM runs out of
   memory. Each batch's results are counted, and the report gives the batches, the methods and the failures.
4. **Version bumped** in `app/build.gradle`, and versionName and versionCode read back off the built APK
   (`aapt2 dump badging`), never off the source.
5. **Signed release build** with the keystore from Drive, then the keystore and `keystore.properties` deleted.
6. **APK verified** with `apksigner verify --print-certs`: package, signer and the certificate SHA-256 go in the report.
7. **Source archive** of the same commit: the working tree zipped with no `.git`, no build directories, no keystore,
   no `keystore.properties` and no `local.properties`; a README inside naming the version, the commit, the
   versionCode, the unit and target model and the build command. File name, byte size and SHA-256 go in the report.
8. **Both reviews back** on the tree before it reaches him.
