"""Tests for scripts/verify_assets.py: manifest coverage, dedupe, APK budget."""
import json
import shutil
import struct
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "scripts" / "verify_assets.py"
ASSETS = ROOT / "assets"


def run_verify(*args):
    return subprocess.run(
        [sys.executable, str(SCRIPT), *args],
        capture_output=True,
        text=True,
    )


def make_apk(dest: Path, assets: Path, manifest: dict) -> None:
    with zipfile.ZipFile(dest, "w", zipfile.ZIP_DEFLATED) as zf:
        for entry in manifest["files"]:
            rel = entry["path"]
            zf.write(assets / rel, f"assets/{rel}")
        zf.write(assets / "manifest.json", "assets/manifest.json")


def unstripped_elf() -> bytes:
    """Minimal ELF64 with a .symtab section name."""
    shstr = b"\0.symtab\0.shstrtab\0"
    shoff = 64 + len(shstr)
    shdr = (
        b"\0" * 64
        + struct.pack("<IIQQQQIIQQ", 1, 2, 0, 0, 0, 0, 0, 0, 1, 24)
        + struct.pack("<IIQQQQIIQQ", 9, 3, 0, 0, 64, len(shstr), 0, 0, 1, 0)
    )
    ident = b"\x7fELF" + bytes([2, 1, 1, 0]) + b"\0" * 8
    ehdr = struct.pack(
        "<16sHHIQQQIHHHHHH", ident, 1, 183, 1, 0, 0, shoff, 0, 64, 0, 0, 64, 3, 2
    )
    return ehdr + shstr + shdr


class VerifyAssetsTest(unittest.TestCase):
    def test_repo_assets_pass(self):
        result = run_verify("--assets", str(ASSETS))
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("[OK] assets verified", result.stdout)

    def test_synthetic_apk_passes(self):
        manifest = json.loads((ASSETS / "manifest.json").read_text())
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "app.apk"
            make_apk(apk, ASSETS, manifest)
            result = run_verify("--assets", str(ASSETS), "--apk", str(apk))
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("[OK] APK verified", result.stdout)

    def test_apk_size_budget_fails(self):
        manifest = json.loads((ASSETS / "manifest.json").read_text())
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "app.apk"
            make_apk(apk, ASSETS, manifest)
            result = run_verify(
                "--assets", str(ASSETS), "--apk", str(apk), "--max-apk-bytes", "1000"
            )
            self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
            self.assertIn("exceeds budget", result.stdout)

    def test_apk_missing_required_asset_fails(self):
        manifest = json.loads((ASSETS / "manifest.json").read_text())
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "app.apk"
            with zipfile.ZipFile(apk, "w", zipfile.ZIP_DEFLATED) as zf:
                for entry in manifest["files"]:
                    rel = entry["path"]
                    if rel == "run.sh":
                        continue
                    zf.write(ASSETS / rel, f"assets/{rel}")
                zf.write(ASSETS / "manifest.json", "assets/manifest.json")
            result = run_verify("--assets", str(ASSETS), "--apk", str(apk))
            self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
            self.assertIn("missing required asset: assets/run.sh", result.stdout)

    def test_apk_unstripped_binary_fails(self):
        manifest = json.loads((ASSETS / "manifest.json").read_text())
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "app.apk"
            with zipfile.ZipFile(apk, "w", zipfile.ZIP_DEFLATED) as zf:
                for entry in manifest["files"]:
                    rel = entry["path"]
                    if rel == "magicroot":
                        zf.writestr("assets/magicroot", unstripped_elf())
                    else:
                        zf.write(ASSETS / rel, f"assets/{rel}")
                zf.write(ASSETS / "manifest.json", "assets/manifest.json")
            result = run_verify("--assets", str(ASSETS), "--apk", str(apk))
            self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
            self.assertIn("native binary not stripped: assets/magicroot", result.stdout)

    def test_stale_manifest_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            assets = Path(tmp) / "assets"
            shutil.copytree(ASSETS, assets)
            (assets / "extra.txt").write_text("extra")
            result = run_verify("--assets", str(assets))
            self.assertEqual(result.returncode, 1, result.stdout + result.stderr)
            self.assertIn("not covered by manifest", result.stdout)


if __name__ == "__main__":
    unittest.main()
