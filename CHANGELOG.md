# Changelog

All notable changes to KSword are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/) — while at `0.x`, breaking changes ship in minor releases.

## [0.10.0] — 2026-12-12

### Added

- **`Verse.getName(language)` and `VerseRange.getName(language)`** name a reference with its books in
  a given language, for text that must not follow the reader's own language, such as speech.
  `BibleNames.getLongNameInLocale` sits beside `getPreferredNameInLocale`.
- **`findLocale` accepts `in`, `iw`, `fil` and `no`**, the other codes devices use for Indonesian,
  Hebrew, Filipino and Norwegian. They no longer fall back to unknown.

### Changed

- **`install(bookInitials)` replaces an installed copy itself**, and deletes the old copy only once
  the download has succeeded. An empty download throws instead of being skipped silently.
- **A module with no `Encoding` is read as Windows-1252**, as SWORD and JSword do. Text that is
  valid UTF-8 is still read as UTF-8.
- **DRC is read as OSIS.** Its conf has no `SourceType`, but its text holds OSIS chapter
  milestones. A conf that states a `SourceType` still wins.

### Fixed

- **Verse 0 of a one-chapter book is named by the book alone.** Philemon 1:0 was "Philemon 0" and
  is now "Philemon".
- **A conf value keeps its equals signs.** The key ends at the first `=`, so a URL with a query is
  no longer lost.
- **A converted range runs to the last part of a split end verse.** Synodal Ps.49.1 is KJV Ps.50.0
  and Ps.50.1, and the range took only the first.

### Removed

- **Leftovers from the Java port**: the `serialVersionUID` constants, commented-out Java
  serialization code and "non-Javadoc" comments. The companion objects of `NoSuchVerseException`,
  `NoSuchKeyException` and `BibleBookList` held only that constant and are gone too.

## [0.9.0] — 2026-11-21

### Added

- **`PassageKeyFactory.getKey(v11n, ref, basis, language)`** reads a reference in a given language.
  Book names are looked up in that language and then English, and the current language is not used.
  Use it for a reference written by a module, which is in the module's language, not the reader's.
  `getValidKey`, `VerseRangeFactory.fromString`, `Versification.getBook` and `isBook`, and
  `BibleNames.getBook` take the same optional `language`. Without it they behave as before.

### Fixed

- **`Jud` and `Jdg` are read as Judges, not Jude.** The English alternatives `dt` (Deuteronomy),
  `jdg` and `jud` (Judges), and `qohelet`, `eccles` and `qoh` (Ecclesiastes) were lost in the port
  from JSword.

## [0.8.0] — 2026-11-13

### Added

- **`BibleNames.getBook(find, fuzzy = false)`** matches book names exactly. Use it when the text may
  not be a book name at all; by default it still accepts a name that only partly matches.

### Changed

- **Installing a module deletes the downloaded zip.** It used to stay in the temp folder, where
  neither Android nor iOS cleared it.
- `BookMetaData.compareTo` now orders books as JSword does, `propertyKeys` returns the conf file's
  keys and `reload` does nothing, since the whole conf file is always loaded.
- Built with Kotlin 2.4.21, ktor 3.6.1 and kotlinx-serialization 1.12.0; compileSdk is now 37.

### Removed

- **`BookMetaData.putProperty`.** It never worked, and nothing saves conf files.

## [0.7.0] — 2026-10-30

### Added

- **General books (`RawGenBook`).** Books such as the Westminster Confession, Pilgrim's Progress and
  Calvin's Institutes now open as `SwordGenBook`, with their table of contents as a tree of keys
  (`TreeKey`). `getKey` finds an entry by its path, such as `WCF/Chapter I`.
- **LZSS-compressed modules** (`CompressType=LZSS`) can now be read, for both verse books and
  dictionaries.

### Changed

- **`readToOsis` throws a `BookException` when no verse of a passage can be read.** It used to return
  an empty passage, so a corrupt module showed a blank page. A single unreadable verse is still skipped.

### Fixed

- **OSIS reference lists separated by spaces**, such as `osisRef="John.3.16 John.3.36"`, now parse.
  `PassageKeyFactory.getKey` used to reject them.

## [0.6.0] — 2026-10-20

### Added

- **`BookMetaData.getValues(key)`** — every value of a conf key that repeats, such as
  `GlobalOptionFilter`. `getProperty` returns only one of them. Empty when the key is missing.
- **`OsisXmlConstants.DIV_TYPE_MILESTONE` and `SUBTYPE_PREVERSE`** — the `x-milestone` div and
  `x-preverse` subType osis2mod uses to mark content it moved from before a verse, usually headings.

### Fixed

- **Copied verse-0 entries showed another verse's note as a chapter intro.** Barnes, ISV, TSK and
  other CrossWire modules copy an earlier entry into each book's 1:0, so John 1:0 showed Luke
  23:56. A chapter's verse 0 whose entry repeats an earlier, non-adjacent entry now reads as empty.
  A verse 0 inside a note linked across chapters (Luther) still reads. This replaces the 0.5.1
  chapter-block guard, and navigation and verse merging now agree.

## [0.5.1] — 2026-10-16

### Fixed

- **A chapter-blocked commentary could show another book's note as a chapter intro.** Barnes points
  each book's 1:0 index entry into the previous book's block, so Col 1:0 returned Phil 3:21's note.
  A verse 0 stored in a different block from the chapter's first note is now read as empty.
- **A slow or failing server could hang the catalog refresh.** A server trickling bytes never hit
  the connect or socket timeout. The catalog download now gives up after 30s and keeps the cached
  copy, and an error response (e.g. 503) fails instead of overwriting the cached catalog. Connect
  timeout is now 20s and socket timeout 30s.

## [0.5.0] — 2026-09-25

### Added

- **`KeyUtil.getVerseRange(key)`** — the key as a `VerseRange`. A `Verse` widens to a range of one
  verse, and a `Passage` spans its first verse to its last, gaps included. An empty passage or any
  other key throws `ClassCastException`.

### Fixed

- **`KeyUtil.getPassage` threw for a `Verse` or a `VerseRange`.** The branch that holds a verse key
  in a passage was commented out during the port, so the method rejected the very keys its
  documentation accepts; only a `Passage` got through. It now returns a passage containing the key.

## [0.4.0] — 2026-09-17

### Breaking

- **`RestrictionType.blur` and `toRange` return non-null `VerseRange`.** Both implementations
  always did; drop any `?.`/`!!` on the result. Only overriders of the enum's abstract members
  need a signature change.
- **`AbstractPassage.VerseRangeIterator` is `internal`** (was `protected`). Kotlin has no package
  access and `VerseRange` needs it; no `Passage` in ksword uses it, because only `RangedPassage`
  was ported. `docs/TASKS.md` records why it exists.
- The iterators returned by `Verse.iterator()`, `VerseRange.iterator()` and
  `RangedPassage.iterator()` are plain `Iterator`s. Their `remove()` only ever threw
  `UnsupportedOperationException`.

### Added

- **`Versification.books: List<BibleBook>`** — the books in versification order, including the
  `INTRO_BIBLE`/`INTRO_OT`/`INTRO_NT` pseudo-books. `bookIterator` remains, but callers no longer
  need `asSequence().toList()`.
- **`Versifications.names: List<String>`** — the names of all known versifications, replacing
  `iterator().asSequence().filterNotNull()`.
- **`BookMetaData.sourceType: SourceType`** — the module's `SourceType` conf field parsed once
  into an enum (`OSIS`, `GBF`, `ThML`, `TEI`, `Plaintext`), defaulting to `Plaintext` the way SWORD
  does, instead of each caller comparing the raw string. It has a default body, so implementers
  need no change. The conf key is now `BookMetaData.KEY_SOURCE_TYPE`.
- **`VerseRange.rangeIterator(restrict)`** — the ranges of this range under a restriction.

### Fixed

- **`rangeIterator(CHAPTER)` dropped the first verse of each chapter after the first.**
  `RangedPassage` had its own copy of `VerseRangeIterator` that consumed the verse triggering a
  boundary and then discarded it, so Gen 1:30–2:3 came back as five verses instead of six, losing
  Gen 2:0. `AbstractBackend` reads a passage through that path, so ranged reads spanning a chapter
  boundary lost a verse. It now uses `AbstractPassage`'s iterator, which keeps that verse as the
  next range's start.
- **`RangedPassage.rangeIterator` no longer expands the whole passage.** JSword passes stored
  ranges through and chops only one that crosses a boundary; that splitter is now ported, so a
  ranged passage is no longer taken apart verse by verse and gathered back up.

### Changed

- Dependencies: Kotlin 2.4.20, AGP 9.4.0, ktor 3.5.2, okio 3.18.2, Gradle 9.7.1. ktar stays at
  0.2.0.

## [0.3.0] — 2026-08-31

### Breaking

- **`Key.getOsisRef()`, `getOsisID()`, `getName(base)` and `getRootName()` now return non-null `String`.**
  No implementation ever returned null; drop any `?.`/`?:`/`!!` guards on these results. Nullability on
  `OsisParser.parse*` and `VersificationConverter.convertOrNull` is unchanged.
- **Book-name lookups are non-null**: `Versification` and `BibleNames` `getShortName`/`getLongName`/
  `getPreferredName` take a non-null `BibleBook` and return `String`, matching JSword. The previous
  `containsBook`-guard-then-null (or `""`) shape was a port deviation; call `containsBook` to test
  membership.

### Added

- **Cross-versification mapping.** New `VersificationConverter` converts verses and ranges between
  versifications using CrossWire's mapping tables, pivoting through the KJVA — e.g. KJV `Ps.51.1`
  converts to Synodal `Ps.50.3`. The API is strict: `convertOrNull` returns null when a verse
  genuinely has no counterpart (an NT verse in a Hebrew-only versification), unlike
  `Verse.reversify`, which only reinterprets the same numbers and is now documented as such.
  `convertAll` exposes split verses (a verse whose counterpart is several verses, e.g.
  Psalm-title merges) so callers can choose a landing policy.
  Unlisted chapter intros (verse 0) convert chapter-aware — Synodal `Ps.103.0` converts to
  KJV `Ps.104.0`, not the same-numbered wrong chapter JSword answers (see
  `docs/MAPPING_DATA.md` for the invariant).
  Range conversion maps endpoints only. `preload(v11n)` parses a versification's table off the
  caller's thread; first unpreloaded use parses inline (a few ms). Ported from JSword's
  `VersificationsMapper`/`VersificationToKJVMapper` and verified against it with a differential
  sweep of every ordinal of every versification in both directions (1,233,538 conversions);
  the data files are embedded verbatim — see `docs/MAPPING_DATA.md` for provenance, the
  re-sync procedure, and the deliberate deviations (all of them fixes to upstream defects).
- `Versification.containsVerse(verse)` — true when the versification defines the verse's slot
  (verse-0 chapter headings included, Bible/Testament intro pseudo-books excluded); the sibling
  of `containsBook` for refs from untrusted sources.
- `Versifications.getVersificationOrNull(name)` — null for unknown names, for names from
  untrusted sources (URLs, database rows) where `getVersification`'s throw is unwanted.

### Fixed

- **Five versification tables had drifted from JSword's during the original transcription**:
  Leningrad and MT (27 books each — Hebrew verse numbering had reverted to KJV values), Segond
  (12 books), DarbyFr (6 books), and Synodal (one dropped Psalms entry shifted chapters 119–151
  by one, so e.g. Russian Psalm 151 had 0 verses). All 18 tables are now regenerated from and
  identical to JSword's. **Ordinals change for those five versifications** — anything persisting
  raw ordinals for them was storing misaligned values before this fix.
- `Versification.validate` now rejects books absent from the versification (JSword's
  `bookList.contains` check had been dropped in the port); previously the book introduction of an
  absent book counted as valid and silently decoded to ordinal 0.
- `Versifications.getVersification` and `register` are now thread-safe. Versifications are
  compared by identity (e.g. in `Verse.equals`), so the previous unsynchronized lazy cache could
  hand out two instances of the same versification under concurrent first use.

## [0.2.1] — 2026-08-14

### Fixed

- **Linked commentary verses are merged correctly.** zCom modules store a multi-verse comment once
  and point every covered verse at the same block, so linked verses share an identical
  `(blockNum, verseStart, verseSize)` tuple in the `.bzv` index. That tuple is now read directly
  rather than inferred by comparing decoded text: consecutive verses sharing one are merged into a
  single `KeyText(VerseRange, text)`, and empty verses never merge, so per-verse entries for gaps
  are preserved. `findNextKey`/`findPreviousKey` walk the index with no 40-verse cap and land on
  the first verse of a linked run. Text comparison remains as a fallback for backends with no
  verse index. Verified against KingComments Genesis 1, where the merged keys match the module's
  own `annotateRef` declarations exactly.

### Changed

- Updated ktar to 0.2.0, which fixes a hang when reading a truncated archive and rejects entry
  names that would escape the destination folder when extracting. ktar is an `implementation`
  dependency, so this is not visible on your compile classpath.

## [0.2.0] — 2026-07-30

### Breaking

- **`install(zipFile)` is now `suspend`** (runs on the IO dispatcher), matching the other `install`
  overloads. Call it from a coroutine.
- **The implementation layer is now `internal`.** Affected: the whole backend layer (`Backend`,
  `AbstractBackend`, `*Backend`, `DataEntry`/`DataIndex`, `BlockType`/`BookType`, `SwordUtil`,
  `SwordConstants`), the `state` package, `SwordBook`, the `System*` versification tables and
  `SwordDefault`, the per-language localization objects, `Books.addBook`,
  `SwordBookMetaData.bookType`, `SwordDictionary`'s constructor and `backend`, and the unused
  `common/util` helpers (`FileUtil`, `IoUtil`, `IniSection`, `ItemIterator`, `WebResource`,
  `MissingResourceException`) plus `JSMsg`.

  Still public: `SwordBookPath`, `SwordDictionary`, `SwordBookMetaData` (and `.driver` →
  `SwordBookDriver`), `OsisXmlConstants`, `Log`, `Version`, `Locale`, `SwordInstallerFactory` and
  its installers, `Books.refresh`/`getBook`/`getBooks`, `LocalizedBookNames`. If your usage is
  confined to that list, no change is needed.
- **Typed exceptions replace bare `Exception`.** Failures across `book`, `backend`, `install` and
  `state` now throw `BookException`; enum-name parse failures (`KeyType`, `BlockType`) throw
  `IllegalArgumentException`. `getRawText` wraps underlying failures in `BookException`. Update any
  `catch (e: Exception)` that relied on the old type. `BookException` gains a `(message, cause)`
  constructor for cause chaining.

### Fixed

- **Data race in `OpenFileStateManager`** — states are now reference-counted and lock-guarded, so a
  `FileHandle` is never closed while another reader still holds the state.
- **Unsynchronized access in `Books`** — the book collections and `driver` are guarded by a lock,
  restoring the behaviour lost when `@Synchronized` was removed during the KMP port.
- **Silently swallowed read errors** — the empty catches in the `AbstractBackend` read loops,
  `RawLDBackend.getAllKeys` and `SwordUtil.decode` now log instead of discarding the failure.

### Changed

- **`Verse.DEFAULT` is now John 1:1** (was Genesis 1:1). This changes behaviour at runtime rather
  than at compile time — check anywhere you rely on the default verse.
- `Log` is a real logging facade with levels and an exception argument, replacing the `println` shim.
- Dependencies: Kotlin 2.4.10, AGP 9.3.1, ktor 3.5.1, okio 3.18.1, Gradle 9.6.1, ktar 0.1.1.
- `commonTest` now also runs on `iosSimulatorArm64`.

## [0.1.0] — 2026-07-18

Initial release.

[0.4.0]: https://github.com/mjdenham/ksword-multiplatform/releases/tag/v0.4.0
[0.3.0]: https://github.com/mjdenham/ksword-multiplatform/releases/tag/v0.3.0
[0.2.1]: https://github.com/mjdenham/ksword-multiplatform/releases/tag/v0.2.1
[0.2.0]: https://github.com/mjdenham/ksword-multiplatform/releases/tag/v0.2.0
[0.1.0]: https://github.com/mjdenham/ksword-multiplatform/releases/tag/v0.1.0
