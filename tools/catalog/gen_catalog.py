#!/usr/bin/env python3
"""Generate assets/profiles.json and deduped assets/syms/ from S26 reference v2.2 data.

Derived data only: profile offsets/syms, build metadata and verification flags are
reused from the S26 reference MIT-licensed repository; no S26 reference code is copied.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
from pathlib import Path

PROFILE_RE = re.compile(
    r'ProfileOption\(\s*"([^"]+)",\s*"([^"]*)",\s*"([^"]*)",\s*"([^"]*)",\s*"([^"]*)",\s*'
    r'(true|false|null)(?:,\s*(true|false))?(?:,\s*"([^"]*)")?\s*\)'
)
P_RE = re.compile(
    r'P\(\s*"([^"]+)",\s*"([^"]*)",\s*(null|"[^"]*"),\s*(null|"[^"]*"),\s*'
    r'(true|false|null),\s*(true|false|null)\s*\)'
)
TAG_RE2 = re.compile(r'-ab(?:ogki)?([A-Za-z0-9]+?)(?:-4k)?$')


def parse_profile(path: Path) -> dict[str, str]:
    out: dict[str, str] = {}
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            k, v = line.split("=", 1)
            out[k.strip()] = v.strip()
    return out


def extract_options(main_kt: Path) -> tuple[list[dict], list[dict]]:
    lines = main_kt.read_text(encoding="utf-8").splitlines()
    start = next(i for i, line in enumerate(lines) if '"99491" -> listOf(' in line)
    else_line = next(i for i in range(start, len(lines)) if 'else -> listOf(' in lines[i])
    blocks: list[list[dict]] = [[], []]
    for idx, line in enumerate(lines[start:]):
        m = PROFILE_RE.search(line)
        if not m:
            continue
        key, family, model, android, kernel, verified, is_new, note = m.groups()
        if key == "auto":
            continue
        blocks[0 if start + idx < else_line else 1].append(
            {
                "key": key,
                "family": family,
                "model": model,
                "android": android,
                "kernel": kernel,
                "verified": None if verified == "null" else verified == "true",
                "is_new": is_new == "true",
                "note": note,
            }
        )
    return blocks[0], blocks[1]


def extract_p_list(main_kt: Path) -> list[dict]:
    out: list[dict] = []
    for line in main_kt.read_text(encoding="utf-8").splitlines():
        m = P_RE.search(line)
        if not m:
            continue
        key, label, ver_hint, model_hint, v98260, v99491 = m.groups()
        out.append(
            {
                "key": key,
                "label": label,
                "ver_hint": None if ver_hint == "null" else json.loads(ver_hint),
                "model_hint": None if model_hint == "null" else json.loads(model_hint),
                "verified_98260": None if v98260 == "null" else v98260 == "true",
                "verified_99491": None if v99491 == "null" else v99491 == "true",
            }
        )
    return out


def normalize_note(note: str | None) -> str | None:
    if not note:
        return None
    return (
        note.replace("⚠ ", "[!] ")
        .replace("·", "*")
        .replace("→", "->")
        .replace("✅", "[OK]")
        .replace("❌", "[!!]")
    )


def split_models(raw: str) -> list[str]:
    tokens: list[str] = []
    for part in raw.split("/"):
        part = re.sub(r"\([^)]*\)", "", part).strip()
        if part:
            tokens.append(part)
    return tokens


def label_models(label: str) -> list[str]:
    return split_models(re.sub(r"\s*\([^)]*\)", "", label))


def label_family(label: str) -> str | None:
    m = re.search(r"\(([^)]+)\)", label)
    return m.group(1) if m else None


def android_from_release(release: str) -> str | None:
    m = re.search(r"android(\d+)", release)
    return f"Android {m.group(1)}" if m else None


def release_tag(release: str) -> str | None:
    m = TAG_RE2.search(release)
    return m.group(1) if m else None


def canonical_syms_name(path: Path) -> str:
    name = path.name
    if name == "99491_ko-syms.txt":
        return "legacy-99491.ko-syms.txt"
    if name.startswith("ko-syms-"):
        return name.removeprefix("ko-syms-")
    return name


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--reference", default="/home/bots/.hermes/cache/scratch/s26-reference")
    ap.add_argument("--out", default="assets")
    args = ap.parse_args()

    reference = Path(args.reference)
    out = Path(args.out)
    assets = reference / "app" / "assets"
    main_kt = reference / "app" / "src" / "main" / "java" / "com" / "one" / "root" / "MainActivity.kt"
    if not main_kt.exists():
        raise SystemExit(f"missing {main_kt}")

    options_99491, options_98260 = extract_options(main_kt)
    p_list = extract_p_list(main_kt)

    profiles_99491: dict[str, dict] = {}
    for path in sorted((assets / "99491-profiles").glob("*.profile")):
        pid = path.name.removesuffix(".profile")
        profiles_99491[pid] = {"id": pid, "kv": parse_profile(path), "path": path}

    # Syms dedup: collect every candidate, group by sha256, choose canonical name.
    syms_dir = out / "syms"
    syms_dir.mkdir(parents=True, exist_ok=True)
    syms_candidates: list[Path] = []
    for path in sorted((assets / "99491-profiles").glob("*.ko-syms.txt")):
        syms_candidates.append(path)
    for path in sorted(assets.glob("ko-syms-*.txt")):
        syms_candidates.append(path)
    legacy = assets / "99491_ko-syms.txt"
    if legacy.exists():
        syms_candidates.append(legacy)

    by_hash: dict[str, list[Path]] = {}
    for path in syms_candidates:
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        by_hash.setdefault(digest, []).append(path)

    canonical: dict[str, str] = {}
    manifest: list[dict] = []
    for digest, paths in sorted(by_hash.items()):
        preferred = next((p for p in paths if p.parent.name == "99491-profiles"), None)
        chosen = preferred or paths[0]
        name = canonical_syms_name(chosen)
        if name in canonical.values():
            name = f"{digest[:8]}-{name}"
        canonical[digest] = name
        shutil.copyfile(chosen, syms_dir / name)
        manifest.append(
            {
                "file": f"syms/{name}",
                "sha256": digest,
                "bytes": chosen.stat().st_size,
                "sources": sorted({str(p.relative_to(assets)) for p in paths}),
            }
        )
    (syms_dir / "manifest.json").write_text(
        json.dumps({"schema": 1, "files": manifest}, indent=2) + "\n", encoding="utf-8"
    )

    def syms_for(digest: str) -> str:
        return f"syms/{canonical[digest]}"

    def digest_of(path: Path) -> str | None:
        if not path.exists():
            return None
        return hashlib.sha256(path.read_bytes()).hexdigest()

    entries: list[dict] = []

    def new_entry(release: str, eid: str) -> dict:
        entry = {
            "id": eid,
            "release": release,
            "version": None,
            "models": [],
            "family": None,
            "android": None,
            "oneui": None,
            "beta": None,
            "verified": False,
            "verifiedMethods": [],
            "methods": [],
            "syms": {},
            "module": {},
            "note": None,
            "tablet": False,
        }
        entries.append(entry)
        return entry

    def add_method(entry: dict, method: str) -> None:
        if method not in entry["methods"]:
            entry["methods"].append(method)

    def add_verified(entry: dict, method: str) -> None:
        if method not in entry["verifiedMethods"]:
            entry["verifiedMethods"].append(method)

    def find_entry(release: str, models: list[str], hint: str | None = None) -> dict | None:
        cands = [e for e in entries if e["release"] == release]
        if not cands:
            return None
        if len(cands) == 1:
            return cands[0]
        # Prefer model overlap; then hint substring against id/models.
        for e in cands:
            if any(m in models or m in e["models"] for m in models):
                return e
        if hint:
            for e in cands:
                if hint.lower() in e["id"].lower() or any(hint.lower() in x.lower() for x in e["models"]):
                    return e
        return None

    # 1. Build 98260 entries from the P table (authoritative 98260 profile list).
    for p in p_list:
        release = p["key"]
        models = label_models(p["label"])
        eid = release_tag(release) or (models[0] if models else release)
        entry = new_entry(release, eid)
        entry["version"] = p["ver_hint"]
        entry["models"] = models
        entry["family"] = label_family(p["label"])
        entry["android"] = android_from_release(release)
        add_method(entry, "98260")
        if p["verified_98260"]:
            add_verified(entry, "98260")
        if p["verified_99491"]:
            add_verified(entry, "99491")
        entry["module"]["98260"] = "manager"

    # 2. Merge 99491 profile files into matching entries (or create 99491-only entries).
    for pid, data in profiles_99491.items():
        kv = data["kv"]
        release = kv.get("release", "")
        if not release:
            continue
        # Find a matching 98260 entry by model hint from pid.
        target = None
        cands = [e for e in entries if e["release"] == release]
        if len(cands) == 1:
            target = cands[0]
        elif cands:
            for e in cands:
                if any(m.lower() in pid.lower() for m in e["models"]):
                    target = e
                    break
            if target is None:
                # fallback: compare pid prefix to model hint from P list.
                for p in p_list:
                    if p["key"] == release and p["model_hint"] and p["model_hint"].lower() in pid.lower():
                        target = next((e for e in cands if e["id"] == (release_tag(release) or label_models(p["label"])[0])), None)
                        break
        if target is None:
            opt = next(
                (o for o in options_99491 if o["key"] == release and any(m.lower() in pid.lower() for m in split_models(o["model"]))),
                None,
            )
            eid = pid
            target = new_entry(release, eid)
            if opt:
                target["models"] = split_models(opt["model"])
                target["family"] = opt["family"]
                target["android"] = opt["android"]
                target["note"] = normalize_note(opt["note"])
        else:
            target["id"] = pid
        target["android"] = target["android"] or kv.get("android")
        target["oneui"] = kv.get("oneui") or None
        target["beta"] = kv.get("beta") or None
        add_method(target, "99491")
        if kv.get("tested") == "1":
            add_verified(target, "99491")
        syms_path = data["path"].with_suffix(".ko-syms.txt")
        digest = digest_of(syms_path)
        if digest:
            target["syms"]["99491"] = syms_for(digest)
        target["module"]["99491"] = (
            "99491_ksu_module_6.1.bin"
            if release.startswith("6.1.")
            else "99491_ksu_module.bin"
        )

    # 3. Apply ProfileOption metadata (99491 and 98260 lists) by release + model.
    for opt in options_99491:
        key = opt["key"]
        models = split_models(opt["model"])
        entry = find_entry(key, models)
        if entry is None:
            eid = release_tag(key) or (models[0] if models else key)
            entry = new_entry(key, eid)
            entry["models"] = models
        entry["family"] = opt["family"] or entry["family"]
        entry["android"] = opt["android"] or entry["android"]
        entry["note"] = entry["note"] or normalize_note(opt["note"])
        add_method(entry, "99491")
        if opt["verified"]:
            add_verified(entry, "99491")
        entry["module"].setdefault("99491", "99491_ksu_module_6.1.bin" if key.startswith("6.1.") else "99491_ksu_module.bin")

    for opt in options_98260:
        key = opt["key"]
        models = split_models(opt["model"])
        entry = find_entry(key, models)
        if entry is None:
            eid = release_tag(key) or (models[0] if models else key)
            entry = new_entry(key, eid)
            entry["models"] = models
        entry["family"] = entry["family"] or opt["family"]
        entry["android"] = entry["android"] or opt["android"]
        if not entry["models"]:
            entry["models"] = models
        entry["note"] = entry["note"] or normalize_note(opt["note"])
        add_method(entry, "98260")
        if opt["verified"]:
            add_verified(entry, "98260")
        entry["module"].setdefault("98260", "manager")

    # 4. Ensure 98260 syms and fallback 99491 syms.
    legacy_digest = digest_of(assets / "99491_ko-syms.txt")
    for entry in entries:
        if "98260" in entry["methods"] and "98260" not in entry["syms"]:
            digest = digest_of(assets / f"ko-syms-{entry['release']}.txt")
            if digest:
                entry["syms"]["98260"] = syms_for(digest)
        if "99491" in entry["methods"] and "99491" not in entry["syms"] and legacy_digest:
            entry["syms"]["99491"] = syms_for(legacy_digest)

    # 5. Finalize, dedupe by (release, id), sort.
    order = {"98260": 0, "99491": 1}
    seen: set[tuple[str, str]] = set()
    profiles: list[dict] = []
    for entry in entries:
        key = (entry["release"], entry["id"])
        if key in seen:
            # merge duplicate into earlier profile
            prev = next(p for p in profiles if (p["release"], p["id"]) == key)
            for m in entry["methods"]:
                if m not in prev["methods"]:
                    prev["methods"].append(m)
            for m in entry["verifiedMethods"]:
                if m not in prev["verifiedMethods"]:
                    prev["verifiedMethods"].append(m)
            prev["syms"].update(entry["syms"])
            prev["module"].update(entry["module"])
            continue
        seen.add(key)
        entry["verified"] = bool(entry["verifiedMethods"])
        entry["verifiedMethods"] = sorted(entry["verifiedMethods"], key=lambda m: order.get(m, 99))
        entry["methods"] = sorted(entry["methods"], key=lambda m: order.get(m, 99))
        entry["tablet"] = "Tab" in (entry["family"] or "")
        profiles.append(entry)

    profiles.sort(key=lambda p: (p["release"], p["id"]))
    catalog = {"schema": 1, "profiles": profiles}
    (out / "profiles.json").write_text(json.dumps(catalog, indent=2) + "\n", encoding="utf-8")
    print(f"profiles: {len(profiles)}")
    print(f"syms unique: {len(canonical)}")
    print(
        "methods: 98260={} 99491={}".format(
            sum(1 for p in profiles if "98260" in p["methods"]),
            sum(1 for p in profiles if "99491" in p["methods"]),
        )
    )
    print(f"verified: {sum(1 for p in profiles if p['verified'])}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
