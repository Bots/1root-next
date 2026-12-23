import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "scripts" / "gen_manifest.py"


class GenManifestTest(unittest.TestCase):
    def test_repo_manifest_is_current(self):
        result = subprocess.run(
            [sys.executable, str(SCRIPT), "--assets", str(ROOT / "assets"), "--check"],
            capture_output=True,
            text=True,
        )
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_generate_and_check(self):
        with tempfile.TemporaryDirectory() as tmp:
            assets = Path(tmp) / "assets"
            assets.mkdir()
            (assets / "a.txt").write_text("hello")
            out = assets / "manifest.json"
            subprocess.run(
                [sys.executable, str(SCRIPT), "--assets", str(assets), "--out", str(out)],
                check=True,
            )
            data = json.loads(out.read_text())
            self.assertEqual(data["schema"], 1)
            self.assertEqual(len(data["files"]), 1)
            self.assertEqual(data["files"][0]["path"], "a.txt")
            subprocess.run(
                [sys.executable, str(SCRIPT), "--assets", str(assets), "--out", str(out), "--check"],
                check=True,
            )


if __name__ == "__main__":
    unittest.main()
