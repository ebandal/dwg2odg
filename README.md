﻿# dwg2odg (LibreOffice DWG Import Extension)

LibreOffice extension that opens DWG drawings in Draw, so they can be viewed, edited and saved as ODF (`.odg`). It reads the drawing with [jDwgParser](https://github.com/ebandal/jDwgParser) (git submodule `lib/jDwgParser`), draws it as SVG (black lines on white) and inserts that into the Draw page. Everything runs inside LibreOffice, offline.

## Requirements
- LibreOffice with Java enabled (Tools > Options > Advanced). Java 8 or later is enough.
- To build: a JDK 11 or later (the sources are compiled with `--release 8`).

Nothing else to install or configure: jDwgParser is compiled into the extension.

## Build
```powershell
git submodule update --init                 # first time: get jDwgParser's source
powershell -ExecutionPolicy Bypass -File tools/build-oxt.ps1
```
Output: `target/dist/dwg2odg.oxt`. The build compiles the extension and jDwgParser's source together into one jar.

To take a newer jDwgParser, update the submodule and build again:
```powershell
git submodule update --remote lib/jDwgParser
powershell -ExecutionPolicy Bypass -File tools/build-oxt.ps1
```

The LibreOffice UNO jars are taken from the LibreOffice installation (`Program Files` or `Program Files (x86)`); if LibreOffice is installed elsewhere, copy its `program\classes\*.jar` into `lib\lo` (not committed; MPL-2.0).

## Install
```powershell
& "C:\Program Files\LibreOffice\program\unopkg.com" add -f target\dist\dwg2odg.oxt
```
Restart LibreOffice afterwards.

## Settings (optional)
`%USERPROFILE%\.dwg2odg\dwg2odg.properties` (the log `import_0.log` is in the same folder):
```properties
# limit for converting one file, in seconds (default 300)
timeout.seconds=300
# memory jDwgParser may use for one file, in MB (default 0: half of LibreOffice's Java heap)
max.memory.mb=0
```
A file that goes past a limit is not opened, and a message says why; LibreOffice keeps running. For very large drawings, give LibreOffice's Java more memory (Tools > Options > Advanced > Parameters, e.g. `-Xmx2g`).

## Test
```powershell
# L0 unit tests (after the build; needs the junit standalone jar in tools/test)
javac -encoding UTF-8 -cp "target/classes;tools/test/junit-platform-console-standalone-1.10.2.jar" -d target/test-classes (Get-ChildItem src/test/java -Recurse -Filter *.java).FullName
java -jar tools/test/junit-platform-console-standalone-1.10.2.jar -cp "target/classes;target/test-classes" --scan-classpath

# Smoke: DWG -> SVG with jDwgParser's command line (and ODG if soffice is installed);
# build its jar first: lib\jDwgParser\mvnw.cmd package -DskipTests
powershell -ExecutionPolicy Bypass -File tools/test/run-smoke.ps1 -Java "C:\...\java.exe" -JdwgParserJar "lib\jDwgParser\target\jdwgparser-<version>.jar"
```
DWG samples are not in the repository. Put your own drawings under `src/test/resources/samples/` (ignored by git) and list them in `src/test/resources/samples/manifest.csv`; use only drawings you have the right to use.

## Notes
- Mode (small / medium / large) is chosen by file size alone and shown while the drawing loads.
- Parser issues: report to `jDwgParser` GitHub issues with the drawing, the jDwgParser version line from the log and the message (do not patch parser source here).

## License
Free for personal use and classroom teaching and learning. Any use by or for an organization (companies, government and public institutions, research institutions, nonprofits) needs a paid license, after a free 30-day evaluation. A dwg2odg license includes the right to use jDwgParser through dwg2odg, so no separate jDwgParser purchase is needed for that; a jDwgParser commercial license also covers dwg2odg. Terms: [LICENSE](LICENSE) (dwg2odg License 1.0.0); plain-words summary: [LICENSING.md](LICENSING.md).

The extension contains jDwgParser (packages `io.dwg.*`), which stays under its own license: `jDwgParser/LICENSE` in the `.oxt`, [lib/jDwgParser/LICENSE](lib/jDwgParser/LICENSE) here.

DWG and AutoCAD are trademarks of Autodesk, Inc. LibreOffice is a trademark of The Document Foundation. This project is not affiliated with either.
