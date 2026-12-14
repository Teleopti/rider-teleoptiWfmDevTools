# rider-teleoptiWfmDevTools

Rider plugin that adds a menu and toolbar buttons defined by a `.com.teleopti.wfm.developer.tools.json`
file in the repository root (next to the `.sln`/`.slnx`).

## Install / get updates

In Rider: **Settings | Plugins | ⚙ | Manage Plugin Repositories…**, add

```
https://raw.githubusercontent.com/Teleopti/rider-teleoptiWfmDevTools/master/updatePlugins.xml
```

then search for *Teleopti Wfm Developer Tools* in the **Marketplace** tab. Rider checks this URL for updates
like it does for the JetBrains Marketplace, and installs the newest version compatible with your Rider.

## Releasing

Every push to `master` is built by GitHub Actions (`.github/workflows/build.yml`), which:

1. picks the version: the latest tag with the patch bumped (`0.10.0` → `0.10.1`), or `pluginVersion` in
   `gradle.properties` if that is higher,
2. creates the tag and a GitHub release with `teleoptiWfmDevTools.zip`,
3. adds the release to `updatePlugins.xml` and commits it back to `master`.

To jump to a new minor/major version, raise `pluginVersion` in `gradle.properties` (or run the workflow
manually from the Actions tab and pick `minor`/`major`).

Pull requests are built but not released: the zip is attached to the workflow run as an artifact, so it
can be installed from disk and tested first. If a bad version gets out, remove its entry from
`updatePlugins.xml` and Rider stops offering it (anyone who already installed it has to reinstall an older one).

## Building locally

Requires a JDK 21 or newer (Rider's bundled `jbr` works):

```
./gradlew buildPlugin
```

The zip ends up in `build/distributions/`. By default Gradle downloads Rider (`platformVersion` in
`gradle.properties`) to compile against. To use your installed Rider instead, put this in
`~/.gradle/gradle.properties`:

```
platformLocalPath=C:/Users/<you>/AppData/Local/Programs/Rider
```

Raising the minimum supported Rider: change `pluginSinceBuild` in `gradle.properties`.
