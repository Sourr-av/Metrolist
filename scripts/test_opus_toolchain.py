"""Check the production Opus task's SDK installer protocol without downloading native tools."""

import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
WINDOWS = os.name == 'nt'


class OpusToolchainInstallerTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix='opus toolchain ')
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.sdk = self.root / 'Android SDK'
        self.capture = self.sdk / 'received-args.txt'
        source = (ROOT / 'opusDecoder/build.gradle.kts').read_text()
        task = '@CacheableTask\n' + source.split('@CacheableTask\n', 1)[1].split('\nval buildOpusJni =', 1)[0]
        catalog = (ROOT / 'gradle/libs.versions.toml').read_text()
        self.ndk = re.search(r'^androidNdk = "([^"]+)"', catalog, re.MULTILINE).group(1)
        self.cmake = re.search(r'val opusCmakeVersion = "([^"]+)"', source).group(1)
        (self.root / 'settings.gradle.kts').write_text('rootProject.name = "opus-installer-test"\n')
        (self.root / 'build.gradle.kts').write_text(
            'import org.gradle.process.ExecOperations\nimport javax.inject.Inject\n' + task + f'''
tasks.register<BuildOpusJni>("probeToolchain") {{
    ndkVersion.set("{self.ndk}")
    cmakeVersion.set("{self.cmake}")
    abis.set(listOf("arm64-v8a"))
    minSdk.set(24)
    jniDirectory.set(layout.projectDirectory.dir("jni"))
    jniSources.from(layout.projectDirectory.file("jni/fixture.c"))
    sdkDirectory.set(layout.projectDirectory.dir("Android SDK"))
    workDirectory.set(layout.buildDirectory.dir("native-work"))
    outputDirectory.set(layout.buildDirectory.dir("native-output"))
}}
'''
        )
        (self.root / 'jni').mkdir()
        (self.root / 'jni/fixture.c').write_text('/* Installer protocol fixture; never compiled. */\n')
        self.bin = self.sdk / 'cmdline-tools/latest/bin'
        self.bin.mkdir(parents=True)
        self.installer_exit = 0
        self.write_installer()

    def write_installer(self):
        if WINDOWS:
            # Use the same %~1/shift parser as recent sdkmanager.bat versions. It
            # splits an unquoted ndk;<version>, even when its caller used an argv list.
            script = self.bin / 'sdkmanager.bat'
            script.write_text(
                '@echo off\nsetlocal\n:read_args\n'
                'if "%~1"=="" goto finished\n'
                f'>>"{self.capture}" echo(%~1\n'
                'shift\ngoto read_args\n:finished\n'
                f'exit /b {self.installer_exit}\n'
            )
        else:
            script = self.bin / 'sdkmanager'
            script.write_text(
                '#!/bin/sh\nprintf \'%s\\n\' "$@" > "' + str(self.capture) + '"\n'
                f'exit {self.installer_exit}\n'
            )
            script.chmod(0o755)

    def build(self):
        wrapper = 'gradlew.bat' if WINDOWS else 'gradlew'
        result = subprocess.run(
            [os.environ.get('GRADLE', str(ROOT / wrapper)), '-p', str(self.root),
             'probeToolchain', '--no-configuration-cache', '--no-build-cache', '--console=plain'],
            cwd=ROOT, capture_output=True, text=True,
        )
        self.assertTrue(self.capture.is_file(), result.stdout + result.stderr)
        return result

    def assert_arguments(self):
        arguments = self.capture.read_text().splitlines()
        self.assertTrue(arguments[0].startswith('--sdk_root='), arguments)
        # Gradle resolves Windows 8.3 temp paths to long names; compare locations,
        # while retaining exact comparisons for the semicolon-containing IDs.
        self.assertEqual(Path(arguments[0].split('=', 1)[1]).resolve(), self.sdk.resolve())
        self.assertEqual(arguments[1:], [
            '--install', f'ndk;{self.ndk}', f'cmake;{self.cmake}',
        ])

    def test_missing_tools_keep_each_package_intact_and_reject_false_success(self):
        result = self.build()
        self.assert_arguments()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('Android SDK toolchain installation did not produce the required files',
                      result.stdout + result.stderr)

    def test_incomplete_directories_still_run_the_installer(self):
        (self.sdk / f'ndk/{self.ndk}').mkdir(parents=True)
        (self.sdk / f'cmake/{self.cmake}/bin').mkdir(parents=True)
        result = self.build()
        self.assert_arguments()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('Android SDK toolchain installation did not produce the required files',
                      result.stdout + result.stderr)

    def test_installer_nonzero_exit_is_not_ignored(self):
        self.installer_exit = 37
        self.write_installer()
        result = self.build()
        self.assert_arguments()
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('37', result.stdout + result.stderr)
        self.assertNotIn('Android SDK toolchain installation did not produce the required files',
                         result.stdout + result.stderr)


if __name__ == '__main__':
    suite = unittest.defaultTestLoader.loadTestsFromTestCase(OpusToolchainInstallerTest)
    result = unittest.TextTestRunner(verbosity=2).run(suite)
    if os.environ.get('GITHUB_ACTIONS') == 'true':
        for _, message in result.errors + result.failures:
            escaped = message.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')
            print(f'::error::{escaped}')
    sys.exit(0 if result.wasSuccessful() else 1)
