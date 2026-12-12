# Building and running dwg2odg

dwg2odg is an LOEclipse project. Its build is described by project files, not by a script, so it is built the same way on Windows, macOS and Linux, from either IDE:

| File | What it says |
|---|---|
| `.project`, `.classpath` | Java project; sources in `src/main/java` (classes in `bin/`), tests in `src/test/java` (`bin-test/`); jDwgParser's packages `jDwgParser/src/io` are linked into `src/main/java/io`; `build` is an empty virtual folder that LOEclipse requires (it holds classes generated from IDL, and dwg2odg has none) |
| `.unoproject` | LOEclipse settings: source folder, registration class `ebandal.dwg2odg.uno.RegistrationHandler` |
| `package.properties` | files packed into the `.oxt` besides the jar: `description.xml`, `description/`, `registry/*.xcu`, licenses |
| `description.xml` | the extension's identifier, **version** and names |

The IDE compiles the sources into `bin/`; the plugin (Eclipse) or extension (VS Code) packs those classes into `dwg2odg.jar` and makes `dist/dwg2odg.oxt`. jDwgParser is compiled into the same jar.

Choose the IDE you like; both make the same `.oxt`.

## Before the first build
1. Get jDwgParser's source (git submodule):
   ```sh
   git submodule update --init
   ```
2. Install LibreOffice. A JDK 11 or later for the IDE; the code is compiled for Java 8.

## Eclipse
Needs Eclipse IDE for Java Developers and the **LOEclipse** plugin (LibreOffice extension development, from the Eclipse Marketplace).

1. In Window > Preferences > LibreOffice Plugin, add your LibreOffice installation and its SDK.
   The project expects them under the names `LibreOffice 25.2` and `25.2.5.2`. If yours have other names, pick yours in the project's Properties > LibreOffice Properties (this changes `.unoproject` and `.classpath`; do not commit that change).
2. File > Import > General > **Existing Projects into Workspace**, root folder `dwg2odg`. Do not import `jDwgParser` as a project of its own: it is built as part of dwg2odg.
3. Run: right-click the project > **Run As > LibreOffice extension**. Eclipse builds the project, makes `dist/dwg2odg.oxt`, installs it into a separate LibreOffice profile (`.ooo-debug`) and starts LibreOffice.
   Debug: **Debug As > LibreOffice extension**; breakpoints work as soon as LibreOffice uses the extension (when a DWG is opened).
   If it fails without a message, look in Window > Show View > Error Log.

   **First run on a new machine**: LibreOffice starts, but dwg2odg is not in Tools > Extensions. LOEclipse installs with `unopkg add -f` and cannot answer the license question that dwg2odg's `description.xml` asks, so the first install fails. Install it once by hand in that LibreOffice: Tools > Extensions > Add, choose `dist/dwg2odg.oxt`, accept the license, close LibreOffice. From then on, Run As replaces it without asking (the license has `suppress-on-update="true"`). If even that fails, close LibreOffice, delete `dist/.ooo-debug` (the development profile) and try again.
4. To make only the `.oxt`: File > Export > LibreOffice > **LibreOffice package**.

## VS Code
Needs the **Extension Pack for Java** (Red Hat Java, Debugger for Java, Test Runner for Java) and the **Java Extension Development for LibreOffice** extension, 0.4.0 or later (`.vsix` from [vscode-java-for-libreoffice](https://github.com/ebandal/vscode-java-for-libreoffice)). That extension gives the Java language server LibreOffice's UNO classes and builds the `.oxt` the way LOEclipse does.

1. Open the `dwg2odg` folder. The Java language server must run in Standard mode (the Java icon in the status bar).
   LibreOffice is found in its usual install location; if it is elsewhere, set `libreoffice.home` in the settings and add `-Dlibreoffice.home=<folder>` to `java.jdt.ls.vmargs`.
2. Command Palette (`Ctrl+Shift+P`) > **LibreOffice: 실행·디버그 설정(.vscode) 만들기** (create run/debug settings). Pick **LOEclipse 프로젝트 빌드** as the build and keep `dist/dwg2odg.oxt`. This writes `.vscode/tasks.json` and `.vscode/launch.json` (local, ignored by git).
3. Use:
   - **Build**: `Ctrl+Shift+B` ("oxt 빌드"), or Command Palette > **LibreOffice: oxt 빌드 (LOEclipse 프로젝트)**. The Java language server compiles the project, then the extension makes `dist/dwg2odg.oxt`.
   - **Run**: Terminal > Run Task > "LibreOffice 실행": build, install into the separate profile `dist/.lo-dev`, start LibreOffice.
   - **Debug**: `F5` ("LibreOffice 디버그"): build, install, start LibreOffice. The Java debugger attaches by itself when LibreOffice starts its JVM (when a DWG is first opened); breakpoints work from the first call.

## Version
The version is in `description.xml` (`<version value="…"/>`); change it by hand before building a release. A dwg2odg release follows each jDwgParser release: update the submodule, set the version, build.
```sh
git submodule update --remote jDwgParser
```

## Install the built extension
Into your own LibreOffice: Tools > Extensions > Add, and choose `dist/dwg2odg.oxt`; or from a terminal:
```sh
unopkg add -f dist/dwg2odg.oxt      # unopkg is in LibreOffice's program folder
```
Restart LibreOffice afterwards.
