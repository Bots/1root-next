# Catalog generator

`gen_catalog.py` derives `assets/profiles.json` and deduped `assets/syms/` from an
S26 reference app (`jonrazta89/1Root-S26`) v2.2 checkout (data only: profile offsets, symbol
tables, build metadata, verification flags). Run:

```
python3 tools/catalog/gen_catalog.py \
  --reference /path/to/S26-reference-v2.2 \
  --out assets
```

Output:

- `assets/profiles.json`: schema 1 catalog, one entry per exact `uname -r` release,
  with models, family, Android/OneUI, per-method verification, syms and module maps.
- `assets/syms/`: unique symbol tables keyed by content hash, plus `manifest.json`
  recording SHA-256 and original source names.

The S26 reference checkout is an oracle only and is not committed. No S26 reference
code is copied; the generator reads profile files and the `ProfileOption` metadata
table in `MainActivity.kt`.
