"""Prepare an immutable, complete release plan; verify every expected asset."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess


def git(*args):
    return subprocess.check_output(["git", *args], text=True).strip()


def prepare(version, targets, ref_prefix="refs/remotes/origin/"):
    if not re.fullmatch(r"\d+\.\d+\.\d+", version):
        raise ValueError("Use a mod version such as 1.3.0")
    if not targets or len({t["branch"] for t in targets}) != len(targets):
        raise ValueError("Release targets must be nonempty and unique")
    plan = []
    for target in targets:
        sha = git("rev-parse", "--verify", ref_prefix + target["branch"] + "^{commit}")
        props = dict(line.split("=", 1) for line in git("show", sha + ":gradle.properties").splitlines() if "=" in line)
        if props.get("mod_version") != version:
            raise ValueError(f'{target["branch"]}: expected mod_version={version}, got {props.get("mod_version")}')
        if props.get("minecraft_version") != target["minecraft"][0]:
            raise ValueError(f'{target["branch"]}: Minecraft version differs from release target')
        plan.append({**target, "sha": sha, "games": "\n".join(target["minecraft"]),
                     "basename": f'viewboard-{target["loader"]}-{target["minecraft"][0]}-{version}'})
    return {"include": plan}


def verify_assets(plan, directory):
    expected = {t["basename"] + suffix for t in plan["include"] for suffix in (".jar", "-sources.jar")}
    actual = {p.name for p in directory.glob("*.jar")}
    if actual != expected:
        raise ValueError(f"Incomplete release: missing={sorted(expected-actual)}, unexpected={sorted(actual-expected)}")
    if any(p.stat().st_size == 0 for p in directory.glob("*.jar")):
        raise ValueError("Empty release asset")


def release_notes(changelog, plan, repository):
    builds = plan["include"]
    entries = "\n".join(
        f'- `{target["branch"]}` · [`{target["sha"][:7]}`](https://github.com/{repository}/commit/{target["sha"]})'
        for target in builds
    )
    return (changelog.rstrip() + f"\n\n<details>\n<summary>Included builds ({len(builds)})</summary>\n\n"
            + entries + "\n\n</details>\n")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=["prepare", "verify"])
    parser.add_argument("--version")
    parser.add_argument("--directory", type=Path, default=Path("artifacts"))
    args = parser.parse_args()
    if args.command == "prepare":
        plan = prepare(args.version, json.loads(Path(".github/release-targets.json").read_text()))
        Path("release-plan.json").write_text(json.dumps(plan, indent=2) + "\n")
        changelog = Path(f"releases/{args.version}.md").read_text()
        notes = release_notes(changelog, plan, os.environ.get("GITHUB_REPOSITORY", "MXUMX/Viewboard"))
        Path("release-notes.md").write_text(notes)
        Path("platform-changelog.md").write_text(changelog)
        with open(os.environ["GITHUB_OUTPUT"], "a") as output:
            output.write("matrix=" + json.dumps(plan, separators=(",", ":")) + "\n")
    else:
        verify_assets(json.loads(Path("release-plan.json").read_text()), args.directory)


if __name__ == "__main__":
    main()
