# ViewBoard

[<img src="https://img.shields.io/modrinth/dt/xf9PORQx?logo=modrinth&style=for-the-badge" alt="Modrinth Downloads" />](https://modrinth.com/mod/viewboard)

[<img src="https://img.shields.io/curseforge/dt/1485396?logo=curseforge&style=for-the-badge" alt="CurseForge Downloads" />](https://www.curseforge.com/minecraft/mc-mods/viewboard)

ViewBoard is a client-side Minecraft mod for Fabric, NeoForge, and Forge that adds a keyboard map and keybind-management tools to Minecraft's controls menu. It helps show which keys are used, conflicting, ignored, grouped, or still free.

Keyboard View adapts to the scaled GUI viewport. Toolbar buttons wrap into rows,
compact windows use a shorter header, and tall keyboards scroll inside their panel
while keeping complete key labels. Use the mouse wheel over the keyboard to see more keys.

## Supported builds

Fabric and NeoForge builds cover Minecraft **1.20.1, 1.21.1, 1.21.2, 1.21.3,
1.21.5, 1.21.11, 26.1.2, 26.2, and 26.3**. Forge also supports 1.20.1.
Use the file matching both your Minecraft version and mod loader. Each mod release
includes every supported target; see `.github/release-targets.json` for the full list.

## Requirements

- Fabric (Fabric Loader and Fabric API), NeoForge, or Forge, matching your Minecraft version
- A supported Minecraft version for the branch or release you are using
- The Java version required by that Minecraft/loader target

## Feature List

### Core Keyboard View

- Adds a `Keyboard View` button to Minecraft's Controls / Key Binds screen.
- Shows a visual keyboard map with used, conflicting, and unused keys.
- Supports multiple keyboard layouts: `QWERTY`, `AZERTY`, and `QWERTZ`.
- Shows mouse buttons and custom keys assigned through Minecraft's keybind settings.
- Adds bound keys missing from the selected layout as centered extra rows below the mouse buttons, including extra mouse buttons and scan-code bindings. Unbound keys do not create extra tiles.
- Keeps Minecraft's localized key names when available, with readable international-key or numeric fallbacks for blank/untranslated names.
- Provides hover tooltips that list the keybinds using each key.
- Uses compact, vertically centered Group/Ignore controls with full-size letters.
- Switches keybind tooltips immediately between visible rows, bridging only tiny gaps without capturing popup hover.

### Keybind Rules and Conflict Management

- Adds an ignore system for intentional keybind conflicts.
- Suppresses ignored conflicts in ViewBoard's keyboard view.
- Integrates with the vanilla Controls / Key Binds screen so ignored conflicts do not show as warnings there.
- Adds a Keybind Rules screen with search and filters for active or ignored bindings.

### Keybind Groups

- Adds keybind groups for bindings that should intentionally share one trigger.
- Lets grouped keybinds use a shared key while preserving their original binding for restoration.
- Supports modifier keys on group triggers, using each loader's supported modifiers.
- Provides a group editor for creating, renaming, assigning, removing, and deleting groups.
- Excludes same-group bindings from effective conflict summaries.

### Controls Screen Layout

- Adds a saved Controls / Key Binds list-width option.
- Width modes are `Default`, `Large`, and `Very Large`.
- The wider modes help long keybind names and modded controls fit without overlapping ViewBoard's row tools.

### Compatibility

- Supports Controlling's replacement keybind screen, including ViewBoard ignore/group conflict rules, conflict filtering, and keybind tooltips.
- Avoids FancyMenu widget-discovery slowdowns by rendering per-row ViewBoard tools without registering hundreds of extra screen widgets.
- Works alongside KeyBind Bundles by skipping its non-key bundle control row while treating real bundle keybind rows like normal keybinds.

## Usage

1. Open Minecraft's `Controls` / `Key Binds` screen.
2. Use `Keyboard View` to open the keyboard map.
3. Hover keys in the keyboard view to inspect usage, conflicts, ignored bindings, and grouped bindings.
4. Use `Manage Rules` to search bindings, toggle ignored conflicts, or jump into group editing.
5. Use the row `G` control to edit groups for a keybind.
6. Use the row `I` control to toggle whether a keybind's conflict should be ignored.
7. Use the width button on the keybind screen to cycle between `Default`, `Large`, and `Very Large`.

## Build

Use the Gradle wrapper from the project root:

```bash
./gradlew clean build
```

Built jars are written to:

```text
build/libs/
```

The build produces both the mod jar and a matching `-sources` jar. The generated filenames follow this pattern:

```text
viewboard-<loader>-<minecraft-version>-<mod-version>.jar
viewboard-<loader>-<minecraft-version>-<mod-version>-sources.jar
```

## Project Layout

- `src/main/java` contains the mod source code
- `src/main/resources` contains metadata and assets
- `build.gradle` and `gradle.properties` define each branch's Minecraft/loader build

## Mod ID

The mod ID is `viewboard`.

## License

This project is licensed under the MIT License. See `LICENSE` for details.

## Simple Mode and feature overrides

Edit and save `config/viewboard-client.json` while Minecraft is running. Valid edits
apply automatically within about one second, including open ViewBoard menus.
Incomplete or invalid JSON keeps the last working settings and is not overwritten
by autosaves. Reloading waits until active key capture or group naming finishes.
The following defaults preserve the full mod experience:

```json
{
  "simpleMode": false,
  "compactTooltips": false,
  "showControlsRowButtons": true,
  "features": {
    "ignoreFeature": "default",
    "keybindGroupsFeature": "default",
    "controlsListWidthFeature": "default"
  }
}
```

`compactTooltips` applies to both controls and Keyboard View hover popups. The default,
`false`, starts each keybind on its own row. Set it to `true` for a comma-separated list.
Long entries wrap only when they exceed the available tooltip width. Both pages show
`[Mod] Keybind` with the same group details. The popup title identifies the base
key, so shortcut suffixes show only additional keys, for example `(+ SHIFT)` or
`(+ CMD)`. In controls, the title also includes the hovered binding's modifier;
Keyboard View keeps a physical-key title. The binding lists share the same formatting.
Ignored bindings appear in a separate
`Ignored:` section at the end, shown only when ignored bindings use the key.
Compact mode joins names within each section while keeping the section heading
on its own line. Names retain normal text styling: ignoring a binding excludes
its conflicts from checks and does not disable the keybind.
Tall popups scroll with the mouse wheel while hovering the key or keybind button.
The popup is passive: it never captures hover or stops following the cursor. Its
bounds use the current scaled GUI viewport; popups hide if that viewport cannot
fit a readable title and body. After rebinding, leave and re-enter the key button
to show its popup again.

Short `_...` hints appear beside settings. Feature overrides live in the final `features` section. Older flat configs migrate automatically.
Set `simpleMode` to `true` for Keyboard View only, including its layout selector,
key usage, conflict display, and tooltips. Each feature can override the preset:

| Feature value | Simple Mode off | Simple Mode on |
| --- | --- | --- |
| `"default"` | Enabled | Disabled |
| `"enabled"` | Enabled | Enabled |
| `"disabled"` | Disabled | Disabled |

For example, `"simpleMode": true` and `"features": {"ignoreFeature": "enabled"}` keep Keyboard View
and ignore tools, while groups and width adjustments remain disabled. Missing,
null, or unrecognized feature values follow the preset.

Disabled features hide their controls and stop changing behavior in both vanilla
and supported replacement controls screens. Saved ignored bindings, groups, and
width choices are retained. Disabling groups restores original bindings only when
they still match the group trigger. Re-enabling groups remembers key changes made
while disabled before applying shared triggers again. The per-member `suspended`
field is maintained automatically; leave it unchanged when editing the config.

On NeoForge versions with release-based key capture, ViewBoard clears idle capture
buffers between binding sessions. This also handles replacement controls screens
that finish a shortcut on key-down, preventing stale held-key flags from blocking
the next modifier-only binding. Native modifier selection and gameplay rules remain
those of the loader.


## Releasing a mod version

Branch pushes and pull requests only build and test; they never publish.
All supported targets are listed in `.github/release-targets.json`.
A release is one mod version (for example `v1.3.0`) containing every target's
loader/Minecraft-specific JAR and sources JAR.

Before releasing, commit the same `mod_version` in every target branch and push
all target branches under the canonical names in the manifest. Local `codex/`
branches must be pushed to their corresponding canonical target names.

Maintain the full README, `releases/<version>.md`, `.github/release-targets.json`,
`.github/scripts/`, and `.github/workflows/release.yml` **only on the repository's
default branch** (currently `neoforge-26.1.2`). Other target branches contain a README
link here and their own build/test workflow, build files, source, and license.
Project documentation and release tooling do not need to be copied between targets.
Release-tool tests run in CI wherever the tooling is present; every branch still
builds and tests its own mod.

Run **Release all supported builds** from the default branch with the mod version.
The release planner checks out the default branch and pins the release tooling and
every target build to exact commits. Release notes are shared by every target and
publishing platform. No branch push creates a release automatically.

The workflow validates all branches first, pins their commits, builds/tests the
whole matrix, and verifies all expected assets. It creates a draft, uploads all
files, and only then publishes one GitHub release. An existing release is never
overwritten; a failed upload leaves a draft to inspect/remove before retrying.
The release tag points to the default-branch commit used by the planner.
Release notes include the exact commits used for each supported target.

Modrinth and CurseForge receive separate compatibility-labeled files from that
same complete build matrix after the GitHub release succeeds. Their uploads use
the existing repository secrets. If a platform upload fails, re-run only that
failed job; do not start another release or re-run successful publication jobs.


## Minecraft 26.3 input migration

Minecraft 26.3 uses Minecraft's SDL keyboard and mouse identifiers. Saved ViewBoard
keys are written using Minecraft key names so keyboard numbers and the right/middle
mouse-button ordering cannot be confused with older GLFW identifiers. Existing
`KEYSYM` and `MOUSE` config entries are read through a legacy identity conversion.
Old platform-specific `SCANCODE` values cannot be mapped reliably; those unusual
bindings need to be reassigned on 26.3. SDL exposes F1 through F24, so the
former GLFW-only F25 tile is omitted. Other bound keys still appear as extra tiles.


## Section controls and conflict defaults

The vanilla `minecraft:debug` section is ignored for conflict checks by default.
This applies when upgrading an older config too. Ignoring affects conflict display,
not whether the shortcuts work. An individual binding can override its section,
and both individual overrides and section choices survive restarts.

The G/I buttons on a section header apply to every binding in that section,
including entries outside the currently visible rows or search results. G opens
the group picker, where **Add all** moves the section into the chosen group;
**Remove all** restores its original bindings. Bulk edits save once.

Set `"showControlsRowButtons": false` in `config/viewboard-client.json` to hide
Group/Ignore buttons beside both keybinds and section headers.
The default is `true`. This visibility setting preserves Ignore and Group behavior
and access through Keyboard View's management screens. The existing feature
overrides can still disable Ignore or Groups entirely.
