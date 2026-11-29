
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
every target build to exact commits. The same changelog is shared by every target.
GitHub adds a collapsed build list; Modrinth and CurseForge receive only the original
changelog. No branch push creates a release automatically.

The workflow validates all branches first, pins their commits, builds/tests the
whole matrix, and verifies all expected assets. It creates a draft, uploads all
files, and only then publishes one GitHub release. An existing release is never
overwritten; a failed upload leaves a draft to inspect/remove before retrying.
The release tag points to the default-branch commit used by the planner.
Release notes keep the exact commits in a collapsed **Included builds** section,
with short commit links for each supported target.

Modrinth and CurseForge receive separate compatibility-labeled files from that
same complete build matrix after the GitHub release succeeds. Every upload explicitly
sets its environment to **client**, including Forge and NeoForge builds. Their uploads use
the existing repository secrets. If a platform upload fails, re-run only that
failed job; do not start another release or re-run successful publication jobs.
