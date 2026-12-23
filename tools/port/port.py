#!/usr/bin/env python3
"""Port tooling for WeBack: derive a 99491 profile, extract a KMI module,
union ko-syms tables, validate, and apply to the catalog.

Subcommands:
  derive         derive a 99491 profile + ko-syms table from a vmlinux ELF
  extract-module extract libksud.so / a KMI module from a manager APK
  union-syms     merge ko-syms tables with a consistent header
  validate       check a profile and its ko-syms table
  apply          copy profile + syms into assets/ and append to profiles.json
"""
from __future__ import annotations

import argparse
import json
import re
import shutil
import struct
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets"
PROFILES_DIR = ASSETS / "99491-profiles"
SYMS_DIR = ASSETS / "syms"

# Layout constants per kernel family.  A --layout JSON overrides these.
LAYOUT_612 = {
    "input_dev_req": 1592,
    "input_dev_alloc": 2048,
    "cred_req": 184,
    "cred_alloc": 192,
    "signal_struct_size": 1120,
    "dev_evbit": 0x28,
    "dev_swbit": 0xC8,
    "dev_swstate": 0x1C0,
    "dev_num": 0x5E0,
    "dev_max": 0x5E4,
    "dev_vals": 0x5E8,
    "cred_uid": 0x8,
    "cred_euid": 0x18,
    "cred_fsuid": 0x20,
    "cred_cap_inh": 0x30,
    "cred_cap_prm": 0x38,
    "cred_cap_eff": 0x40,
    "cred_cap_bset": 0x48,
    "cred_cap_amb": 0x50,
}
LAYOUT_61 = {
    "input_dev_req": 1608,
    "input_dev_alloc": 2048,
    "cred_req": 176,
    "cred_alloc": 192,
    "signal_struct_size": 1128,
    "dev_evbit": 0x28,
    "dev_swbit": 0xC8,
    "dev_swstate": 0x1D0,
    "dev_num": 0x5F0,
    "dev_max": 0x5F4,
    "dev_vals": 0x5F8,
    "cred_uid": 0x4,
    "cred_euid": 0x14,
    "cred_fsuid": 0x1C,
    "cred_cap_inh": 0x28,
    "cred_cap_prm": 0x30,
    "cred_cap_eff": 0x38,
    "cred_cap_bset": 0x40,
    "cred_cap_amb": 0x48,
}

REQUIRED_PROFILE_KEYS = (
    "release",
    "site_slide_input",
    "site_cred",
    "site_paranoid",
    "addr_selinux_state",
    "addr_kptr_restrict",
    "addr_kdp_enable",
    "addr_creds_hash",
    "input_dev_req",
    "input_dev_alloc",
    "cred_req",
    "cred_alloc",
    "signal_struct_size",
    "dev_evbit",
    "dev_swbit",
    "dev_swstate",
    "dev_num",
    "dev_max",
    "dev_vals",
    "cred_uid",
    "cred_euid",
    "cred_fsuid",
    "cred_cap_inh",
    "cred_cap_prm",
    "cred_cap_eff",
    "cred_cap_bset",
    "cred_cap_amb",
    "tested",
)

ALLOC_TARGETS = (
    "kmem_cache_alloc_noprof",
    "kmem_cache_alloc_node_noprof",
    "kmem_cache_alloc",
    "kmem_cache_alloc_node",
)


def elf_symbols(data: bytes) -> dict[str, int]:
    """Return name -> value for ELF64 symbols in .symtab (or .dynsym)."""
    if len(data) < 64 or data[:4] != b"\x7fELF" or data[4] != 2:
        raise ValueError("not an ELF64 image")
    shoff = struct.unpack_from("<Q", data, 0x28)[0]
    shentsize = struct.unpack_from("<H", data, 0x3A)[0]
    shnum = struct.unpack_from("<H", data, 0x3C)[0]
    shstrndx = struct.unpack_from("<H", data, 0x3E)[0]
    if shentsize < 64 or shnum == 0 or shstrndx >= shnum:
        raise ValueError("bad ELF section table")
    shdrs = []
    for i in range(shnum):
        off = shoff + i * shentsize
        if off + 64 > len(data):
            raise ValueError("truncated ELF section table")
        shdrs.append(struct.unpack_from("<IIQQQQIIQQ", data, off))
    shstr = data[shdrs[shstrndx][4]: shdrs[shstrndx][4] + shdrs[shstrndx][5]]
    names = []
    for sh in shdrs:
        n = sh[0]
        end = shstr.find(b"\0", n)
        names.append(shstr[n:end].decode("ascii", "replace"))

    sym_idx = next((i for i, n in enumerate(names) if n == ".symtab"), None)
    if sym_idx is None:
        sym_idx = next((i for i, n in enumerate(names) if n == ".dynsym"), None)
    if sym_idx is None:
        raise ValueError("no .symtab/.dynsym")
    sym = shdrs[sym_idx]
    str_idx = sym[6]
    if str_idx >= shnum:
        raise ValueError("bad symtab link")
    strtab = data[shdrs[str_idx][4]: shdrs[str_idx][4] + shdrs[str_idx][5]]
    out: dict[str, int] = {}
    count = sym[5] // 24
    for i in range(1, count):
        off = sym[4] + i * 24
        name_off = struct.unpack_from("<I", data, off)[0]
        shndx = struct.unpack_from("<H", data, off + 6)[0]
        value = struct.unpack_from("<Q", data, off + 8)[0]
        if shndx == 0:
            continue
        end = strtab.find(b"\0", name_off)
        name = strtab[name_off:end].decode("ascii", "replace")
        if name:
            out[name] = value
    return out


def parse_kallsyms(path: Path) -> dict[str, int]:
    out: dict[str, int] = {}
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        parts = line.split()
        if len(parts) >= 3:
            try:
                addr = int(parts[0], 16)
            except ValueError:
                continue
            out[parts[2]] = addr
    return out


def objdump_path() -> str:
    for cand in (
        "/home/bots/Android/Sdk/ndk/28.2.13676358/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-objdump",
        "/usr/bin/llvm-objdump",
        "llvm-objdump",
    ):
        if Path(cand).exists() or cand == "llvm-objdump":
            return cand
    return "llvm-objdump"


def disassemble_calls(vmlinux: Path) -> list[tuple[int, str]]:
    """Return (address, target) for every BL in the image."""
    result = subprocess.run(
        [objdump_path(), "-d", "--no-show-raw-insn", str(vmlinux)],
        capture_output=True,
        text=True,
    )
    if result.returncode != 0:
        raise RuntimeError(f"objdump failed: {result.stderr.strip()}")
    calls: list[tuple[int, str]] = []
    line_re = re.compile(r"^\s*([0-9a-f]+):\s+bl\s+(.+)$")
    for line in result.stdout.splitlines():
        m = line_re.match(line)
        if not m:
            continue
        operand = m.group(2).strip()
        if "<" in operand and ">" in operand:
            target = operand.split("<", 1)[1].split(">", 1)[0]
        else:
            target = operand.split()[0]
        calls.append((int(m.group(1), 16), target))
    return calls


def find_call_site(calls: list[tuple[int, str]], func: str, symbols: dict[str, int],
                   targets: tuple[str, ...]) -> int:
    start = symbols.get(func)
    if start is None:
        raise ValueError(f"symbol {func} missing")
    end = start + 0x4000
    for addr, target in calls:
        if start <= addr < end and target in targets:
            return addr + 4
    raise ValueError(f"no BL to {targets} inside {func}")


def layout_for(release: str, override: Path | None) -> dict[str, int]:
    if override:
        return json.loads(override.read_text())
    return dict(LAYOUT_61 if release.startswith("6.1.") else LAYOUT_612)


def derive(args: argparse.Namespace) -> int:
    vmlinux = Path(args.vmlinux)
    data = vmlinux.read_bytes()
    symbols = elf_symbols(data)
    if args.kallsyms:
        symbols.update(parse_kallsyms(Path(args.kallsyms)))
    calls = disassemble_calls(vmlinux)

    timer = find_call_site(calls, "do_timer_create", symbols, ALLOC_TARGETS)
    task = find_call_site(calls, "copy_process", symbols, ALLOC_TARGETS)
    cred = find_call_site(calls, "prepare_creds", symbols, ALLOC_TARGETS)

    def sym(name: str) -> int:
        if name not in symbols:
            raise ValueError(f"symbol {name} missing")
        return symbols[name]

    layout = layout_for(args.release, Path(args.layout) if args.layout else None)
    profile = {
        "release": args.release,
        "site_slide_input": timer,
        "site_cred": cred,
        "site_paranoid": args.paranoid_site or 0,
        "addr_selinux_state": sym("selinux_state"),
        "addr_kptr_restrict": sym("kptr_restrict"),
        "addr_kdp_enable": sym("kdp_enable"),
        "addr_creds_hash": sym("creds_fast_hash") if "creds_fast_hash" in symbols else sym("creds_hash"),
        "tested": 0,
        "android": args.android,
        "oneui": args.oneui,
        "beta": args.beta,
    }
    profile.update(layout)

    out_dir = Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    pid = args.id or args.model.replace("SM-", "")
    prof_path = out_dir / f"{pid}.profile"
    hex_keys = ("site_", "addr_", "dev_", "cred_uid", "cred_euid", "cred_fsuid", "cred_cap_")
    lines = []
    for k, v in profile.items():
        if v is None:
            continue
        if isinstance(v, int) and k.startswith(hex_keys):
            lines.append(f"{k}=0x{v:x}")
        else:
            lines.append(f"{k}={v}")
    prof_path.write_text("\n".join(lines) + "\n", encoding="utf-8")

    syms_path = out_dir / f"{pid}.ko-syms.txt"
    syms_lines = [
        "# format: 1",
        f"# kernel_release: {args.release}",
        f"# symbol_count: {len(symbols)}",
    ]
    for name in sorted(symbols):
        syms_lines.append(f"{name} 0x{symbols[name]:x}")
    syms_path.write_text("\n".join(syms_lines) + "\n", encoding="utf-8")
    print(f"[OK] wrote {prof_path} and {syms_path}")
    return 0


def extract_module(args: argparse.Namespace) -> int:
    apk = Path(args.apk)
    import zipfile

    with zipfile.ZipFile(apk) as zf:
        names = zf.namelist()
        if args.name:
            matches = [n for n in names if n.endswith(args.name)]
        else:
            matches = [n for n in names if n.endswith("libksud.so") or n.endswith(".ko")]
        if not matches:
            print("[!!] no matching entry in APK", file=sys.stderr)
            return 1
        if len(matches) > 1 and not args.name:
            print("[!!] multiple candidates; pass --name:", file=sys.stderr)
            for m in matches:
                print("  " + m, file=sys.stderr)
            return 1
        entry = matches[0]
        out = Path(args.out)
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(zf.read(entry))
        print(f"[OK] extracted {entry} -> {out}")
    return 0


def read_syms(path: Path) -> tuple[str, dict[str, int]]:
    release = ""
    symbols: dict[str, int] = {}
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if line.startswith("# kernel_release:"):
            release = line.split(":", 1)[1].strip()
        elif line.startswith("#") or not line.strip():
            continue
        else:
            parts = line.split()
            if len(parts) == 2:
                symbols[parts[0]] = int(parts[1], 16)
    return release, symbols


def union_syms(args: argparse.Namespace) -> int:
    merged: dict[str, int] = {}
    release = ""
    for path in args.inputs:
        rel, syms = read_syms(Path(path))
        if not rel:
            print(f"[!!] {path}: missing kernel_release header", file=sys.stderr)
            return 1
        if release and rel != release:
            print(f"[!!] {path}: release {rel} != {release}", file=sys.stderr)
            return 1
        release = rel
        for name, addr in syms.items():
            if name in merged and merged[name] != addr:
                print(f"[!!] conflict for {name}: {merged[name]:#x} vs {addr:#x}", file=sys.stderr)
                return 1
            merged[name] = addr
    lines = [
        "# format: 1",
        f"# kernel_release: {release}",
        f"# symbol_count: {len(merged)}",
    ]
    for name in sorted(merged):
        lines.append(f"{name} 0x{merged[name]:x}")
    Path(args.out).write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"[OK] wrote {args.out} with {len(merged)} symbols")
    return 0


def validate(args: argparse.Namespace) -> int:
    prof = Path(args.profile)
    kv: dict[str, str] = {}
    for line in prof.read_text(encoding="utf-8", errors="replace").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            k, v = line.split("=", 1)
            kv[k.strip()] = v.strip()
    errors: list[str] = []
    for key in REQUIRED_PROFILE_KEYS:
        if key not in kv:
            errors.append(f"missing key {key}")
    release = kv.get("release", "")
    if args.syms:
        rel, syms = read_syms(Path(args.syms))
        if rel != release:
            errors.append(f"syms release {rel!r} != profile release {release!r}")
        header_count = None
        for line in Path(args.syms).read_text(encoding="utf-8", errors="replace").splitlines():
            if line.startswith("# symbol_count:"):
                header_count = int(line.split(":", 1)[1].strip())
        if header_count is not None and header_count != len(syms):
            errors.append(f"symbol_count {header_count} != {len(syms)}")
    if errors:
        for err in errors:
            print(f"[!!] {err}")
        return 1
    print(f"[OK] {prof} valid")
    return 0


def apply(args: argparse.Namespace) -> int:
    prof = Path(args.profile)
    syms = Path(args.syms)
    pid = args.id or prof.stem
    PROFILES_DIR.mkdir(parents=True, exist_ok=True)
    SYMS_DIR.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(prof, PROFILES_DIR / f"{pid}.profile")
    shutil.copyfile(syms, PROFILES_DIR / f"{pid}.ko-syms.txt")
    shutil.copyfile(syms, SYMS_DIR / f"{pid}.ko-syms.txt")

    catalog_path = ASSETS / "profiles.json"
    catalog = json.loads(catalog_path.read_text())
    kv = {}
    for line in prof.read_text(encoding="utf-8", errors="replace").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            k, v = line.split("=", 1)
            kv[k.strip()] = v.strip()
    release = kv.get("release", "")
    entry = {
        "id": pid,
        "release": release,
        "version": None,
        "models": [args.model] if args.model else [],
        "family": args.family,
        "android": f"Android {kv.get('android')}" if kv.get("android") else None,
        "oneui": kv.get("oneui") or None,
        "beta": kv.get("beta") or None,
        "verified": kv.get("tested") == "1",
        "verifiedMethods": ["99491"] if kv.get("tested") == "1" else [],
        "methods": ["99491"],
        "syms": {"99491": f"syms/{pid}.ko-syms.txt"},
        "module": {"99491": "99491_ksu_module_6.1.bin" if release.startswith("6.1.") else "99491_ksu_module.bin"},
        "note": None,
        "tablet": False,
    }
    profiles = catalog.setdefault("profiles", [])
    profiles = [p for p in profiles if not (p.get("id") == pid and p.get("release") == release)]
    profiles.append(entry)
    profiles.sort(key=lambda p: (p.get("release", ""), p.get("id", "")))
    catalog["profiles"] = profiles
    catalog_path.write_text(json.dumps(catalog, indent=2) + "\n", encoding="utf-8")
    print(f"[OK] applied {pid} ({release}) to assets/ and profiles.json")
    return 0


def main() -> int:
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest="cmd", required=True)

    d = sub.add_parser("derive")
    d.add_argument("--vmlinux", required=True)
    d.add_argument("--release", required=True)
    d.add_argument("--model", required=True)
    d.add_argument("--id", default=None)
    d.add_argument("--out-dir", default=".")
    d.add_argument("--kallsyms", default=None)
    d.add_argument("--layout", default=None)
    d.add_argument("--paranoid-site", type=lambda s: int(s, 0), default=0)
    d.add_argument("--android", default=None)
    d.add_argument("--oneui", default=None)
    d.add_argument("--beta", default=None)
    d.set_defaults(func=derive)

    e = sub.add_parser("extract-module")
    e.add_argument("--apk", required=True)
    e.add_argument("--out", required=True)
    e.add_argument("--name", default=None)
    e.set_defaults(func=extract_module)

    u = sub.add_parser("union-syms")
    u.add_argument("--out", required=True)
    u.add_argument("inputs", nargs="+")
    u.set_defaults(func=union_syms)

    v = sub.add_parser("validate")
    v.add_argument("--profile", required=True)
    v.add_argument("--syms", default=None)
    v.set_defaults(func=validate)

    a = sub.add_parser("apply")
    a.add_argument("--profile", required=True)
    a.add_argument("--syms", required=True)
    a.add_argument("--id", default=None)
    a.add_argument("--model", default=None)
    a.add_argument("--family", default=None)
    a.set_defaults(func=apply)

    args = ap.parse_args()
    return args.func(args)


if __name__ == "__main__":
    raise SystemExit(main())
