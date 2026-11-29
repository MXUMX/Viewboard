# ViewBoard

[<img src="https://img.shields.io/modrinth/dt/xf9PORQx?logo=modrinth&style=for-the-badge" alt="Modrinth Downloads" />](https://modrinth.com/mod/viewboard)

[<img src="https://img.shields.io/curseforge/dt/1485396?logo=curseforge&style=for-the-badge" alt="CurseForge Downloads" />](https://www.curseforge.com/minecraft/mc-mods/viewboard)

ViewBoard is a client-side Minecraft mod for Fabric, NeoForge, and Forge that adds a keyboard map and keybind-management tools to Minecraft's controls menu. It helps show which keys are used, conflicting, ignored, grouped, or still free.

Most pages and elements will adapt to the window size, and if elements don't fit they will become scrollable to accommodate. 

## Supported versions

| Minecraft Version | Neoforge | Fabric | Forge |
|---:|:---:|:---:|:---:|
|1.20.1|✅|✅|✅|
|1.21.1|✅|✅||
|1.21.2|✅|✅||
|1.21.3|✅|✅||
|1.21.5|✅|✅||
|1.21.11|✅|✅||
|26.1.2|✅|✅||
|26.2|✅|✅||
|26.3|✅|✅||

<small><sub>See `.github/release-targets.json` for more details</sub></small>

## Feature List

### Keyboard View

- Adds a `Keyboard View` button to Minecraft's Controls / Key Binds screen.
- Shows a visual keyboard map that displays *used*, *conflicting*, and *unused*  keys.
- Supports multiple keyboard layouts: `QWERTY`, `AZERTY`, and `QWERTZ`.
- Displays mouse buttons' keybinds
- Support for displaying custom keys used in keybinds with GLFW detected hardware-specific scancodes
- Provides hover tooltips that list the keybinds (conflicting or not) using each key.

### Keybind Rules and Conflict Management (Ignoring Keybinds)

- Adds an ignore system to hide the annoying red "conflict" brackets on intentional keybind conflicts.
- Adds a Keybind Rules screen with search and filters for active or ignored bindings.

### Keybind Groups

- Adds keybind groups for bindings that should intentionally share one trigger.
- Lets grouped keybinds use a shared key while preserving their original binding for restoration at a later time.
- Supports modifier keys on group triggers, using each loader's supported modifiers.
- Provides a group editor for creating, renaming, assigning, removing, and deleting groups.
- Automatically ignores same-group bindings from conflicting keybinds detection.

### Keybinds settings page QOLs

- Allow resizing Key Binds list's width.
- Width choices: `Default`, `Large`, `Very Large`.
- The wider modes help long keybind names and modded controls fit without overlapping. 
- Automatically ignores the minecraft:debug F3 keybinds category from conflict checks. 

### Compatibility

- Supports Controlling's modified keybind screen, including ViewBoard ignore/group conflict rules, conflict filtering, and keybind tooltips.
- Avoids FancyMenu widget-discovery slowdowns. 
- Supports KeyBind Bundles's bundled keybinds. 

## Usage

In Minecraft's `Controls` / `Key Binds` screen:  
- Use `Keyboard View` to open the keyboard map.
- Hover over keys in the keyboard view to inspect usage, conflicts, ignored bindings, and grouped bindings.
- Use `Manage Rules` to search bindings, toggle ignored conflicts, or edit keybind groups.
- Use `G` button to edit groups for a keybind.
- Use `I` button to toggle whether a keybind's should be ignored by conflict detection.
- Use the top right width button to cycle between `Default`, `Large`, and `Very Large`.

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

## License

This project is licensed under the MIT License. See `LICENSE` for details.

## Config File Structure


Defaults:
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
When the mod is loaded, saving valid changes to config/viewboard-client.json applies them automatically within about one second.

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

## Minecraft 26.3 input migration notes

Minecraft 26.3 uses Minecraft's SDL keyboard and mouse identifiers. Saved ViewBoard
keys are written using Minecraft key names so keyboard numbers and the right/middle
mouse-button ordering cannot be confused with older GLFW identifiers.
- Existing `KEYSYM` and `MOUSE` config entries are read through a legacy identity conversion.
- Old platform-specific `SCANCODE` values cannot be mapped reliably; those unusual
bindings need to be reassigned on 26.3. SDL exposes F1 through F24, so the
former GLFW-only F25 tile is omitted. Other bound keys still appear as extra tiles.