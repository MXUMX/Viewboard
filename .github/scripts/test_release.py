import json
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

from release import prepare, verify_assets


class ReleaseTest(unittest.TestCase):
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
