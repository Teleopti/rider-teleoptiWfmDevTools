# rider-teleoptiWfmDevTools

A Rider plugin (works in any JetBrains IDE) that adds a menu and toolbar buttons defined by a config file in
the repository you work in. One click runs a script or program: no questions, no options, it just does
what it should.

## Install / get updates

In Rider: **Settings | Plugins | ⚙ | Manage Plugin Repositories…**, add

```
https://raw.githubusercontent.com/Teleopti/rider-teleoptiWfmDevTools/master/updatePlugins.xml
```

then search for *Teleopti Wfm Developer Tools* in the **Marketplace** tab. Rider installs the newest version
compatible with your Rider.

Rider checks this URL for updates once a day and then shows a notification. The Plugins dialog doesn't check
it by itself; to look for an update right away, use **Settings | Appearance & Behavior | System Settings |
Updates | Check Now**.

## Config

Put a `.com.teleopti.wfm.developer.tools.yaml` file in the repository root. The plugin finds it from the
folder of the open project/solution, looking upwards. `.yml` and `.json` also work; YAML wins if there are
several. The menu is hidden in projects without one. Changes to the file are picked up within a second.

```yaml
title: WFM                     # the main menu's name (default: Teleopti)

menu:
  - text: Super Flow
    description: Stuff and cats!
    icon: SuperFlow.svg
    script: |
      @ECHO OFF
      CALL yarn
      yarn run levelUpStart

  - text: Restore databases
    icon: AllIcons.Providers.SqlServer
    shell: pwsh
    script: |
      Write-Host "Restoring in $env:REPO_ROOT"
      ./scripts/restore.ps1 -Fast

  - text: Build frontend
    run: yarn run build:all    # a one-line script
    runIn: ide

  - text: Console here         # neither run nor script: opens a console
    directory: Teleopti.Ccc.Web

toolbar:
  - text: Build
    icon: AllIcons.Actions.Compile
    run: [dotnet, build, CruiseControl.slnx]   # a program and its arguments
    runIn: background
```

In Rider the YAML file gets completion (Ctrl+Space), descriptions and error highlighting, unknown settings
included, while you edit it. Mistakes that get past the editor are shown as a notification with the line
number, and the menu offers to open the file.

### Settings per item

| Setting | |
|---|---|
| `text` | Required. Menu text, or the toolbar button's tooltip. |
| `script` | Script for the shell. Use `\|` for several lines. |
| `run` | A program: `[command, arg, ...]`. As plain text: a one-line script. Without `run` and `script`, a console opens. |
| `directory` | Working directory, relative to the repo root. Default: the repo root. |
| `icon` | See below. |
| `description` | Status bar text and tooltip. Default: the command. |
| `shell` | `cmd` (default on Windows), `powershell` (Windows PowerShell 5), `pwsh` (PowerShell 7), `bash` (Git Bash on PATH). |
| `runIn` | `window` (default): a separate console window. `terminal`: Windows Terminal. `ide`: the Run tool window, with Stop and Rerun. `background`: no window, a notification when done (with the end of the output if it failed). |
| `keepOpen` | Keep the console window/terminal open when the command is done. Default: `true`. A cmd script can still close it with `EXIT`. |
| `id` | Action id, e.g. to give it a keyboard shortcut in **Settings | Keymap**, or to find it with **Find Action**. Default: made from the text. |

`shell`, `runIn` and `keepOpen` can also be set at the top of the file, as defaults for all items.

Scripts get the environment variable `REPO_ROOT` (in cmd: `%REPO_ROOT%`, PowerShell: `$env:REPO_ROOT`,
bash: `$REPO_ROOT`). Script files are written to the system temp folder.

`runIn: window` opens whatever Windows uses for console programs: with Windows Terminal as the default
terminal (**Windows Terminal | Settings | Startup | Default terminal application**, usually so in Windows
11) that's a Windows Terminal window, otherwise the classic console window.

### Icons

- A built-in IDE icon: `AllIcons.Actions.Execute`, `AllIcons.Actions.Compile`, ... Browse them at
  https://intellij-icons.jetbrains.design and use the Java name shown there.
- An svg or png file in the `.com.teleopti.wfm.developer.tools` folder in the repo, or a path relative to the
  repo root. 16×16 fits menus and toolbars. Icon files are read when the config file is loaded: after
  changing only an image, make any change to the config file (or reopen the project) to see it.
- The original WFM icons bundled with the plugin (`SuperFlow.png`, `BatFlow-Menu.png`, ...), until v1.0.

### The original JSON format

The original `.com.teleopti.wfm.developer.tools.json` with `TeleoptiMenu` and `NavigationToolBar` still works
as before (cmd in a new window) until v1.0, but gets no completion or checking in the editor. Moving to YAML
is a matter of renaming the keys; see the example above.

## Ideas for later

Not built, on purpose: the plugin's strength is that it doesn't ask questions. Noted in case they're needed:

- Variables like `${file}` (current editor file), `${selection}`, `${branch}`, and asking for a value before
  running (`${input:Database name}`).
- `confirm: Really drop the databases?` for dangerous actions.
- Submenus, separators, keyboard shortcuts set in the config.
- A personal, git-ignored `.local.yaml` that adds to or overrides the shared menu.
- v1.0: a new name (RepoMenu? RepoFlow?), new config file/folder names, and removing the old JSON format,
  the old file/folder names and the bundled icons.

## Development

Requires a JDK 21 or newer to start Gradle (Rider's bundled `jbr` works); Gradle downloads the JDK 25 it
compiles with.

| | |
|---|---|
| `./gradlew test` | Unit tests. |
| `./gradlew runIde` | Starts Rider with the plugin (run config *Rider with plugin*). |
| `./gradlew buildPlugin` | The zip, in `build/distributions/`. |
| `./gradlew verifyPlugin` | JetBrains' Plugin Verifier against the local Rider. |

Locally, the plugin is compiled against the installed Rider (`%LOCALAPPDATA%/Programs/Rider`, or `riderPath=...`
in `~/.gradle/gradle.properties`). On CI, where there's no Rider, IntelliJ IDEA (`platformVersion` in
`gradle.properties`) is downloaded instead: same platform, much smaller.

Raising the minimum supported Rider: change `pluginSinceBuild` in `gradle.properties`.

## Releasing

Every push to `master` is built and tested by GitHub Actions (`.github/workflows/build.yml`), which:

1. picks the version: the latest tag with the patch bumped (`0.10.0` → `0.10.1`), or `pluginVersion` in
   `gradle.properties` if that is higher,
2. creates the tag and a GitHub release with `teleoptiWfmDevTools.zip`,
3. adds the release to `updatePlugins.xml` and commits it back to `master`.

To jump to a new minor/major version, raise `pluginVersion` in `gradle.properties` (or run the workflow
manually from the Actions tab and pick `minor`/`major`).

Pull requests are built but not released: the zip is attached to the workflow run as an artifact, so it
can be installed from disk and tested first. If a bad version gets out, remove its entry from
`updatePlugins.xml` and Rider stops offering it (anyone who already installed it has to reinstall an older one).
