import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

from release import main, prepare, verify_assets


class ReleaseTest(unittest.TestCase):
    def test_prepare_keeps_platform_changelogs_free_of_the_github_build_list(self):
        plan = {"include": [
            {"branch": "forge-1.20.1", "sha": "a" * 40},
            {"branch": "neoforge-26.1.2", "sha": "b" * 40},
        ]}
        changelog = "- Config edits now apply automatically.\n- Fixed group actions.\n"
        original_directory = Path.cwd()
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            (directory / ".github").mkdir()
            (directory / ".github/release-targets.json").write_text("[]")
            (directory / "releases").mkdir()
            (directory / "releases/1.3.1.md").write_text(changelog)
            try:
                os.chdir(directory)
                with patch("sys.argv", ["release.py", "prepare", "--version", "1.3.1"]), \
                     patch("release.prepare", return_value=plan), \
                     patch.dict(os.environ, {"GITHUB_OUTPUT": str(directory / "outputs"),
                                             "GITHUB_REPOSITORY": "owner/project"}):
                    main()
            finally:
                os.chdir(original_directory)
            self.assertEqual((directory / "platform-changelog.md").read_text(), changelog)
            self.assertEqual((directory / "releases/1.3.1.md").read_text(), changelog)
            notes = (directory / "release-notes.md").read_text()
            self.assertTrue(notes.startswith(changelog.rstrip()))
            self.assertIn("<summary>Included builds (2)</summary>", notes)
            self.assertNotIn("<details open", notes)
            self.assertNotIn("## Included builds", notes)
            for target in plan["include"]:
                self.assertIn(f'https://github.com/owner/project/commit/{target["sha"]}', notes)
                self.assertIn(f'[`{target["sha"][:7]}`]', notes)
            self.assertEqual(json.loads((directory / "release-plan.json").read_text()), plan)

    def test_every_neoforge_game_version_has_a_fabric_build(self):
        targets = json.loads((Path(__file__).parents[1] / 'release-targets.json').read_text())
        games = lambda loader: {game for target in targets if target['loader'] == loader for game in target['minecraft']}
        self.assertTrue(games('neoforge').issubset(games('fabric')),
                        f"Missing Fabric targets: {games('neoforge') - games('fabric')}")

    def test_plan_reads_real_git_branch_snapshots(self):
        targets = json.loads((Path(__file__).parents[1] / 'release-targets.json').read_text())
        with tempfile.TemporaryDirectory() as tmp:
            def real_git(*args):
                return subprocess.check_output(['git', '-C', tmp, *args], text=True).strip()
            real_git('init', '-q')
            for target in targets:
                (Path(tmp) / 'gradle.properties').write_text(
                    f'mod_version=1.3.0\nminecraft_version={target["minecraft"][0]}\n')
                real_git('add', 'gradle.properties')
                real_git('-c', 'user.name=Release test', '-c', 'user.email=test@example.invalid',
                         'commit', '-qm', 'Fixture', '--allow-empty')
                real_git('branch', target['branch'])
            with patch('release.git', side_effect=real_git):
                plan = prepare('1.3.0', targets, ref_prefix='refs/heads/')
            self.assertEqual(len(plan['include']), len(targets))
            for entry in plan['include']:
                self.assertEqual(entry['sha'], real_git('rev-parse', entry['branch']))

    def test_all_targets_are_pinned_and_validated(self):
        targets = json.loads((Path(__file__).parents[1] / 'release-targets.json').read_text())
        def fake_git(*args):
            if args[0] == 'rev-parse':
                return 'a' * 40
            target = targets[fake_git.calls]
            fake_git.calls += 1
            return f'mod_version=1.3.0\nminecraft_version={target["minecraft"][0]}\n'
        fake_git.calls = 0
        with patch('release.git', side_effect=fake_git):
            plan = prepare('1.3.0', targets)
        self.assertEqual(len(plan['include']), len(targets))
        self.assertTrue(all(t['sha'] == 'a' * 40 for t in plan['include']))
        names = [t['basename'] for t in plan['include']]
        self.assertEqual(len(names), len(set(names)))

    def test_mixed_versions_block_release(self):
        target = {'branch': 'neoforge-26.2', 'loader': 'neoforge', 'minecraft': ['26.2']}
        with patch('release.git', side_effect=['a' * 40, 'mod_version=1.2.3\nminecraft_version=26.2']):
            with self.assertRaisesRegex(ValueError, 'mod_version'):
                prepare('1.3.0', [target])

    def test_missing_branch_blocks_release(self):
        with patch('release.git', side_effect=subprocess.CalledProcessError(1, 'git')):
            with self.assertRaises(subprocess.CalledProcessError):
                prepare('1.3.0', [{'branch': 'missing'}])

    def test_missing_wrong_or_empty_assets_block_release(self):
        plan = {'include': [{'basename': 'viewboard-neoforge-26.2-1.3.0'}]}
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            with self.assertRaisesRegex(ValueError, 'Incomplete'):
                verify_assets(plan, directory)
            for suffix in ('.jar', '-sources.jar'):
                (directory / (plan['include'][0]['basename'] + suffix)).write_bytes(b'jar')
            verify_assets(plan, directory)
            wrong = directory / 'wrong-version.jar'
            wrong.write_bytes(b'jar')
            with self.assertRaisesRegex(ValueError, 'unexpected'):
                verify_assets(plan, directory)
            wrong.unlink()
            next(directory.glob('*.jar')).write_bytes(b'')
            with self.assertRaisesRegex(ValueError, 'Empty'):
                verify_assets(plan, directory)

    def test_invalid_or_duplicate_targets_block_release(self):
        with self.assertRaises(ValueError):
            prepare('1.3.0; invalid', [])
        with self.assertRaises(ValueError):
            prepare('1.3.0', [{'branch': 'same'}, {'branch': 'same'}])


if __name__ == '__main__':
    unittest.main()
