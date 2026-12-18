#!/usr/bin/env python3
"""
Layer 2: Data Validation Pipeline for Ironman Money Making Helper.
Validates all 11 declarative JSON catalog files against structural, numeric,
cross-reference, anti-double-counting, and SHA-256 manifest integrity rules.
"""

import hashlib
import json
import os
import sys
from pathlib import Path

REQUIRED_FILES = [
    "methods.json",
    "items.json",
    "shops.json",
    "requirements.json",
    "drop-tables.json",
    "revenants.json",
    "sailing.json",
    "wilderness.json",
    "sources.json",
    "protected-items.json",
    "manifest.json",
]

VALID_CATEGORIES = {
    "EARLY_GAME", "MID_GAME", "LATE_GAME", "ENDGAME",
    "SKILLING", "PVM", "REVENANTS", "WILDERNESS", "SAILING",
    "THIEVING", "SLAYER", "HIGH_ALCHEMY", "SHOPS", "PASSIVE",
    "LOW_INTENSITY", "ONE_TIME",
}

VALID_RISKS = {"SAFE", "LOW", "MEDIUM", "HIGH", "EXTREME_WILDERNESS"}
VALID_INTENSITIES = {"AFK", "LOW", "MEDIUM", "HIGH", "VERY_HIGH"}
VALID_CONFIDENCES = {"HIGH", "MEDIUM", "LOW", "EXPERIMENTAL"}
ALLOWED_SOURCE_DOMAINS = ("https://oldschool.runescape.wiki/", "https://prices.runescape.wiki/")


def sha256_file(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def validate_catalog(catalog_dir: Path, check_manifest_hashes: bool = True) -> list:
    errors = []

    for filename in REQUIRED_FILES:
        if not (catalog_dir / filename).is_file():
            errors.append(f"Missing required catalog file: {filename}")
    if errors:
        return errors

    data = {}
    for filename in REQUIRED_FILES:
        try:
            data[filename] = json.loads((catalog_dir / filename).read_text(encoding="utf-8"))
        except json.JSONDecodeError as exc:
            errors.append(f"Invalid JSON in {filename}: {exc}")
    if errors:
        return errors

    # 1. Validate methods.json
    methods = data["methods.json"]
    if not isinstance(methods, list) or len(methods) < 25:
        errors.append("methods.json must be a non-empty list with at least 25 verified methods")
        return errors

    method_ids = set()
    for idx, m in enumerate(methods):
        mid = m.get("id", f"<index {idx}>")
        if not m.get("id") or not isinstance(m["id"], str):
            errors.append(f"Method at index {idx} missing valid string id")
        elif m["id"] in method_ids:
            errors.append(f"Duplicate method id: {m['id']}")
        else:
            method_ids.add(m["id"])

        if not m.get("name"):
            errors.append(f"Method {mid} missing name")
        if m.get("primaryCategory") not in VALID_CATEGORIES:
            errors.append(f"Method {mid} has invalid primaryCategory: {m.get('primaryCategory')}")
        for cat in m.get("categories", []):
            if cat not in VALID_CATEGORIES:
                errors.append(f"Method {mid} has invalid category: {cat}")
        if m.get("risk") not in VALID_RISKS:
            errors.append(f"Method {mid} has invalid risk: {m.get('risk')}")
        if m.get("intensity") not in VALID_INTENSITIES:
            errors.append(f"Method {mid} has invalid intensity: {m.get('intensity')}")
        if m.get("confidence") not in VALID_CONFIDENCES:
            errors.append(f"Method {mid} has invalid confidence: {m.get('confidence')}")

        src = m.get("primarySourceUrl", "")
        if not any(src.startswith(d) for d in ALLOWED_SOURCE_DOMAINS):
            errors.append(f"Method {mid} primarySourceUrl not on allowlisted wiki domain: {src}")

        min_gp = m.get("minGpPerHour", 0)
        typ_gp = m.get("typicalGpPerHour", 0)
        max_gp = m.get("maxGpPerHour", 0)
        if not (min_gp <= typ_gp <= max_gp):
            errors.append(f"Method {mid} violates minGpPerHour <= typicalGpPerHour <= maxGpPerHour ({min_gp}, {typ_gp}, {max_gp})")

        if m.get("supplyCostsPerHour", 0) < 0 or m.get("replacementCostsPerHour", 0) < 0 or m.get("initialCapitalGp", 0) < 0:
            errors.append(f"Method {mid} contains negative cost or capital")

        # Anti-inflation checks for ONE_TIME and PASSIVE methods
        if m.get("oneTime") and typ_gp > 0:
            errors.append(f"One-time method {mid} must set typicalGpPerHour=0 and use gpPerExecution instead")
        if m.get("oneTime") and m.get("gpPerExecution", 0) <= 0:
            errors.append(f"One-time method {mid} must specify positive gpPerExecution")
        if m.get("passiveOrDaily") and not m.get("frequencyLabel"):
            errors.append(f"Passive/daily method {mid} must declare frequencyLabel")

        # Declarative safety check: forbid script-like constructs
        raw_str = json.dumps(m)
        for forbidden in ("<script", "java.lang.Runtime", "ProcessBuilder", "eval("):
            if forbidden in raw_str:
                errors.append(f"Method {mid} contains forbidden token: {forbidden}")

    # 2. Validate items.json
    items = data["items.json"]
    item_ids = set()
    for it in items:
        iid = it.get("itemId", -1)
        if not isinstance(iid, int) or iid <= 0:
            errors.append(f"Invalid itemId in items.json: {it}")
        elif iid in item_ids:
            errors.append(f"Duplicate itemId in items.json: {iid}")
        else:
            item_ids.add(iid)
        if it.get("highAlch", 0) < 0 or it.get("lowAlch", 0) < 0 or it.get("storeValue", 0) < 0:
            errors.append(f"Negative value for item {iid}")

    # 3. Validate shops.json
    shops = data["shops.json"]
    shop_ids = set()
    for s in shops:
        sid = s.get("id", "")
        if not sid or sid in shop_ids:
            errors.append(f"Missing or duplicate shop id: {sid}")
        shop_ids.add(sid)
        if not (0 <= s.get("buyMultiplierPermille", -1) <= 1000):
            errors.append(f"Shop {sid} invalid buyMultiplierPermille")
        if s.get("deltaPermille", -1) < 0:
            errors.append(f"Shop {sid} negative deltaPermille")

    # 4. Validate revenants.json
    rev_doc = data["revenants.json"]
    revs = rev_doc.get("revenants", [])
    artefacts = rev_doc.get("ancientArtefacts", [])
    if len(revs) != 11:
        errors.append(f"Expected 11 documented Revenants, found {len(revs)}")
    if len(artefacts) != 6:
        errors.append(f"Expected 6 Ancient Artefacts, found {len(artefacts)}")
    for r in revs:
        if r.get("combatLevel", 0) <= 0 or r.get("hitpoints", 0) <= 0 or r.get("npcId", 0) <= 0:
            errors.append(f"Invalid Revenant profile: {r.get('id')}")
    for a in artefacts:
        if a.get("emblemTraderGp", 0) <= 0 or not a.get("alwaysLostOnDeath"):
            errors.append(f"Invalid Ancient Artefact entry: {a.get('name')}")

    # 5. Validate sailing.json
    sailing = data["sailing.json"]
    if len(sailing) < 8:
        errors.append(f"Expected at least 8 Sailing entries (8 shipwreck tiers + more), found {len(sailing)}")
    for sm in sailing:
        if sm.get("requiredSailingLevel", 0) < 1 or sm.get("requiredSailingLevel", 0) > 99:
            errors.append(f"Invalid requiredSailingLevel for {sm.get('id')}")

    # 6. Validate wilderness.json
    wild = data["wilderness.json"]
    if len(wild) < 8:
        errors.append(f"Expected at least 8 Wilderness entries, found {len(wild)}")
    for wm in wild:
        for alt_id in wm.get("safeAlternativeMethodIds", []):
            if alt_id not in method_ids:
                errors.append(f"Wilderness entry {wm.get('id')} references unknown safe alternative method: {alt_id}")

    # 7. Validate manifest.json counts & SHA-256 checksums
    manifest = data["manifest.json"]
    if manifest.get("totalMethods") != len(methods):
        errors.append(f"Manifest totalMethods ({manifest.get('totalMethods')}) != methods.json ({len(methods)})")
    if manifest.get("totalItems") != len(items):
        errors.append(f"Manifest totalItems ({manifest.get('totalItems')}) != items.json ({len(items)})")
    if manifest.get("totalShops") != len(shops):
        errors.append(f"Manifest totalShops ({manifest.get('totalShops')}) != shops.json ({len(shops)})")
    if manifest.get("totalRevenants") != len(revs):
        errors.append(f"Manifest totalRevenants ({manifest.get('totalRevenants')}) != revenants.json ({len(revs)})")

    if check_manifest_hashes:
        hashes = manifest.get("fileSha256", {})
        for filename in REQUIRED_FILES:
            if filename == "manifest.json":
                continue
            expected = hashes.get(filename)
            actual = sha256_file(catalog_dir / filename)
            if expected != actual:
                errors.append(f"SHA-256 mismatch for {filename}: manifest={expected}, actual={actual}")

    return errors


def main() -> int:
    catalog_dir = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("src/main/resources/catalog")
    errors = validate_catalog(catalog_dir)
    if errors:
        print(f"VALIDATION FAILED ({len(errors)} error(s)):")
        for err in errors:
            print(f"  - {err}")
        return 1
    print(f"VALIDATION PASSED: All {len(REQUIRED_FILES)} catalog files and SHA-256 checksums are valid.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
