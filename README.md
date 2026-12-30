# dwg2odg (LibreOffice DWG Import Extension)

Open AutoCAD DWG drawings in LibreOffice Draw — view them, edit them, save them as ODF (`.odg`) or export them to PDF. Everything runs inside LibreOffice, offline.

![A DWG floor plan opened in LibreOffice Draw with dwg2odg](images/screenshot-floor-plan.png)

![A DWG steel shed with an overhead crane opened in LibreOffice Draw with dwg2odg](images/screenshot-crane.png)

<sub>Screenshots: LibreOffice Draw right after opening the DWG, nothing edited. Drawings from [blocks.draftsperson.net](https://blocks.draftsperson.net/) ([sources](images/SOURCES.md)).</sub>

dwg2odg reads the drawing with [jDwgParser](https://github.com/ebandal/jDwgParser), draws it as SVG and inserts that into the Draw page. jDwgParser is built into the extension: nothing else to install.

## Install
You need LibreOffice with Java turned on: Tools > Options > LibreOffice > Advanced > **Use a Java runtime environment** (Java 8 or later).

1. Download `dwg2odg.oxt` from [Releases](https://github.com/ebandal/dwg2odg/releases/latest).
2. In LibreOffice, open **Tools > Extensions** (Extension Manager) and click **Add**.
3. Choose the downloaded `dwg2odg.oxt`. If LibreOffice asks who to install it for, choose **Only for me**.
4. Read the license, scroll to the end and click **Accept**.
5. Click **Restart Now** (or close and start LibreOffice again).
6. Open a DWG with **File > Open**, or drag it onto LibreOffice. It opens in Draw.

To update, add the newer `dwg2odg.oxt` the same way; it replaces the old one. To remove, select dwg2odg in Tools > Extensions and click **Remove**.

## Pictures and fonts of a drawing
A DWG keeps only the names of its image files and shape fonts (`.shx`). Put those files in the same folder as the DWG, and dwg2odg uses them. Without them an image is shown as a frame with its file name, and texts are in another font.

## Settings (optional)
`%USERPROFILE%\.dwg2odg\dwg2odg.properties` (the log `import_0.log` is in the same folder):
```properties
# limit for converting one file, in seconds (default 300)
timeout.seconds=300
# memory jDwgParser may use for one file, in MB (default 0: half of LibreOffice's Java heap)
max.memory.mb=0
```
A file that goes past a limit is not opened, and a message says why; LibreOffice keeps running. For very large drawings, give LibreOffice's Java more memory (Tools > Options > Advanced > Parameters, e.g. `-Xmx2g`).

## Build
dwg2odg is an LOEclipse project (`.unoproject`, `package.properties`). It is built and run from the IDE, the same way on Windows, macOS and Linux:

- **Eclipse** with the LOEclipse plugin: Run As > LibreOffice extension.
- **VS Code** with the Java Extension Development for LibreOffice extension: `Ctrl+Shift+B` builds, `F5` runs and debugs.

Both make `dist/dwg2odg.oxt`, with jDwgParser's source compiled into the extension jar. First time after cloning: `git submodule update --init`. Steps: [BUILDING.md](BUILDING.md).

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
