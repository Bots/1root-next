# Catalog generator

`gen_catalog.py` derives `assets/profiles.json` and deduped `assets/syms/` from a
source checkout (data only: profile offsets, symbol tables, build metadata, verification
flags). Run:

```
python3 tools/catalog/gen_catalog.py \
  --reference /path/to/source-checkout \
  --out assets
```

Output:

- `assets/profiles.json`: schema 1 catalog, one entry per exact `uname -r` release,
  with models, family, Android/vendor OS, per-method verification, syms and module maps.
- `assets/syms/`: unique symbol tables keyed by content hash, plus `manifest.json`
  recording SHA-256 and source names.

The source checkout is an oracle only and is not committed. No source code is copied;
the generator reads profile files and the `ProfileOption` metadata table in
`MainActivity.kt`.
