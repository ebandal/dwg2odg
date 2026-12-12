﻿# dwg2odg (LibreOffice DWG Import Extension)

LibreOffice extension that opens DWG drawings in Draw, so they can be viewed, edited and saved as ODF (`.odg`). It reads the drawing with [jDwgParser](https://github.com/ebandal/jDwgParser) (git submodule `jDwgParser`), draws it as SVG (black lines on white) and inserts that into the Draw page. Everything runs inside LibreOffice, offline.

## Requirements
- LibreOffice with Java enabled (Tools > Options > Advanced). Java 8 or later is enough.
- To build: Eclipse with the LOEclipse plugin, or VS Code with the Java Extension Development for LibreOffice extension (see [BUILDING.md](BUILDING.md)).

Nothing else to install or configure: jDwgParser is compiled into the extension.

## Build
dwg2odg is an LOEclipse project (`.unoproject`, `package.properties`). It is built and run from the IDE, the same way on Windows, macOS and Linux:

- **Eclipse** with the LOEclipse plugin: Run As > LibreOffice extension.
- **VS Code** with the Java Extension Development for LibreOffice extension: `Ctrl+Shift+B` builds, `F5` runs and debugs.

Both make `dist/dwg2odg.oxt`, with jDwgParser's source compiled into the extension jar. First time after cloning: `git submodule update --init`. Steps: [BUILDING.md](BUILDING.md).

## Install
```powershell
& "C:\Program Files\LibreOffice\program\unopkg.com" add -f dist\dwg2odg.oxt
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
Unit tests (`src/test/java`, JUnit 5): run them from the IDE (Eclipse: Run As > JUnit Test; VS Code: Testing view). From a terminal, after the IDE has built the project (classes in `bin/` and `bin-test/`; on macOS and Linux use `:` instead of `;`):
```powershell
java -jar tools/test/junit-platform-console-standalone-1.10.2.jar -cp "bin;bin-test" --scan-classpath
```
The smoke and visual scripts in `tools/test` (Windows PowerShell) run jDwgParser's command line on the samples.
DWG samples are not in the repository. Put your own drawings under `src/test/resources/samples/` (ignored by git) and list them in `src/test/resources/samples/manifest.csv`; use only drawings you have the right to use.

## Notes
- Mode (small / medium / large) is chosen by file size alone and shown while the drawing loads.
- Parser issues: report to `jDwgParser` GitHub issues with the drawing, the jDwgParser version line from the log and the message (do not patch parser source here).

## License
Free for personal use and classroom teaching and learning. Any use by or for an organization (companies, government and public institutions, research institutions, nonprofits) needs a paid license, after a free 30-day evaluation. A dwg2odg license includes the right to use jDwgParser through dwg2odg, so no separate jDwgParser purchase is needed for that; a jDwgParser commercial license also covers dwg2odg. Terms: [LICENSE](LICENSE) (dwg2odg License 1.0.0); plain-words summary: [LICENSING.md](LICENSING.md).

The extension contains jDwgParser (packages `io.dwg.*`), which stays under its own license: `jDwgParser/LICENSE` in the `.oxt`, [jDwgParser/LICENSE](jDwgParser/LICENSE) here.

DWG and AutoCAD are trademarks of Autodesk, Inc. LibreOffice is a trademark of The Document Foundation. This project is not affiliated with either.
