#!/usr/bin/env python3
"""
Layer 1: Wiki Data Collector for Ironman Money Making Helper.
Queries the official OSRS Wiki MediaWiki API and OSRS Wiki Mapping API to detect
revision changes across all monitored pages, extracts updated metadata/item values,
generates a Markdown change report, and flags major structural/formula changes
for human review.

Never executes wikitext or remote instructions. Purely declarative JSON processing.
"""

import argparse
import hashlib
import json
import re
import sys
import urllib.parse
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

from validate_catalog import REQUIRED_FILES, sha256_file, validate_catalog

USER_AGENT = "IronmanMoneyMakingHelperSync/1.0 (https://github.com/ezequielmdev/ironman-money-making-helper; contact: CK8)"
MEDIAWIKI_API = "https://oldschool.runescape.wiki/api.php"
MAPPING_API = "https://prices.runescape.wiki/api/v1/osrs/mapping"


def fetch_json(url: str, timeout: int = 25) -> dict:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        raw = resp.read()
        if len(raw) > 15 * 1024 * 1024:
            raise ValueError(f"Response exceeds safety size cap (15 MB): {url}")
        return json.loads(raw.decode("utf-8"))


def query_wiki_revisions(titles: list) -> dict:
    results = {}
    for i in range(0, len(titles), 20):
        batch = titles[i:i + 20]
        qs = urllib.parse.urlencode({
            "action": "query",
            "titles": "|".join(batch),
            "prop": "revisions|info",
            "rvprop": "ids|timestamp|size",
            "redirects": "1",
            "format": "json",
            "formatversion": "2",
        })
        payload = fetch_json(f"{MEDIAWIKI_API}?{qs}")
        for page in payload.get("query", {}).get("pages", []):
            if page.get("missing"):
                continue
            revs = page.get("revisions") or []
            if not revs:
                continue
            results[page["title"]] = {
                "pageId": page.get("pageid", 0),
                "revisionId": revs[0].get("revid", 0),
                "revisionTimestamp": revs[0].get("timestamp", ""),
                "size": revs[0].get("size", 0),
            }
    return results


def parse_ironman_guide_method_headings(wikitext: str) -> list:
    """Extracts method names from wikitables in 'Ironman money making guide'."""
    methods = []
    in_table = False
    for line in wikitext.splitlines():
        stripped = line.strip()
        if stripped.startswith("{|"):
            in_table = True
            continue
        if stripped.startswith("|}"):
            in_table = False
            continue
        if in_table and stripped.startswith("|-"):
            methods.append("__ROW__")
        elif in_table and methods and methods[-1] == "__ROW__" and stripped.startswith("|") and not stripped.startswith("|+"):
            cell = stripped.lstrip("|").strip()
            # Clean wiki links [[Target|Label]] -> Label
            cleaned = re.sub(r"\[\[[^\]|]+\|([^\]]+)\]\]", r"\1", cell)
            cleaned = re.sub(r"\[\[([^\]]+)\]\]", r"\1", cleaned)
            cleaned = re.sub(r"\{\{[^}]+\}\}", "", cleaned).strip()
            methods[-1] = cleaned
    return [m for m in methods if m and m != "__ROW__"]


def fetch_wikitext(title: str) -> str:
    qs = urllib.parse.urlencode({
        "action": "query",
        "titles": title,
        "prop": "revisions",
        "rvprop": "content",
        "rvslots": "main",
        "redirects": "1",
        "format": "json",
        "formatversion": "2",
    })
    payload = fetch_json(f"{MEDIAWIKI_API}?{qs}")
    pages = payload.get("query", {}).get("pages", [])
    if not pages or pages[0].get("missing"):
        return ""
    revs = pages[0].get("revisions") or []
    if not revs:
        return ""
    return revs[0].get("slots", {}).get("main", {}).get("content", "")


def recompute_manifest(catalog_dir: Path, primary_rev: int, changed_count: int) -> None:
    manifest_path = catalog_dir / "manifest.json"
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    methods = json.loads((catalog_dir / "methods.json").read_text(encoding="utf-8"))
    items = json.loads((catalog_dir / "items.json").read_text(encoding="utf-8"))
    shops = json.loads((catalog_dir / "shops.json").read_text(encoding="utf-8"))
    rev_doc = json.loads((catalog_dir / "revenants.json").read_text(encoding="utf-8"))
    sailing = json.loads((catalog_dir / "sailing.json").read_text(encoding="utf-8"))
    wild = json.loads((catalog_dir / "wilderness.json").read_text(encoding="utf-8"))

    hashes = {}
    for fname in REQUIRED_FILES:
        if fname == "manifest.json":
            continue
        hashes[fname] = sha256_file(catalog_dir / fname)

    now_utc = datetime.now(timezone.utc)
    manifest["catalogVersion"] = now_utc.strftime("%Y.%m.%d")
    manifest["generatedAtUtc"] = now_utc.strftime("%Y-%m-%dT%H:%M:%SZ")
    manifest["primaryWikiRevisionId"] = primary_rev
    manifest["totalMethods"] = len(methods)
    manifest["totalItems"] = len(items)
    manifest["totalShops"] = len(shops)
    manifest["totalRevenants"] = len(rev_doc.get("revenants", []))
    manifest["totalSailingMethods"] = len(sailing)
    manifest["totalWildernessMethods"] = len(wild)
    manifest["updatedMethodsCount"] = changed_count
    manifest["fileSha256"] = hashes

    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")


def run_sync(catalog_dir: Path, report_path: Path, apply_updates: bool, sync_items: bool) -> int:
    sources_path = catalog_dir / "sources.json"
    sources = json.loads(sources_path.read_text(encoding="utf-8"))
    titles = [s["pageTitle"] for s in sources]

    print(f"Checking {len(titles)} OSRS Wiki pages via MediaWiki API...")
    live_revs = query_wiki_revisions(titles)

    changed_sources = []
    requires_human_review = False
    primary_rev = 0

    for src in sources:
        title = src["pageTitle"]
        live = live_revs.get(title)
        if not live:
            continue
        if title == "Ironman money making guide":
            primary_rev = live["revisionId"]
        if live["revisionId"] != src.get("revisionId"):
            changed_sources.append({
                "pageTitle": title,
                "oldRev": src.get("revisionId"),
                "newRev": live["revisionId"],
                "newTimestamp": live["revisionTimestamp"],
            })
            if title in ("Ironman money making guide", "Template:Revenants/Drops", "Shipwreck salvaging", "Wilderness Agility Course"):
                requires_human_review = True
            if apply_updates:
                src["revisionId"] = live["revisionId"]
                src["revisionTimestamp"] = live["revisionTimestamp"]
                if live["pageId"]:
                    src["pageId"] = live["pageId"]

    item_updates = 0
    if sync_items and apply_updates:
        mapping = fetch_json(MAPPING_API)
        by_id = {entry["id"]: entry for entry in mapping if "id" in entry}
        items_path = catalog_dir / "items.json"
        items = json.loads(items_path.read_text(encoding="utf-8"))
        for it in items:
            live_item = by_id.get(it["itemId"])
            if live_item:
                new_ha = live_item.get("highalch", it.get("highAlch", 0)) or 0
                new_la = live_item.get("lowalch", it.get("lowAlch", 0)) or 0
                new_val = live_item.get("value", it.get("storeValue", 0)) or 0
                if (new_ha, new_la, new_val) != (it.get("highAlch"), it.get("lowAlch"), it.get("storeValue")):
                    it["highAlch"] = new_ha
                    it["lowAlch"] = new_la
                    it["storeValue"] = new_val
                    item_updates += 1
        if item_updates > 0:
            items_path.write_text(json.dumps(items, indent=2) + "\n", encoding="utf-8")

    discovered_headings = []
    if any(c["pageTitle"] == "Ironman money making guide" for c in changed_sources):
        wikitext = fetch_wikitext("Ironman money making guide")
        discovered_headings = parse_ironman_guide_method_headings(wikitext)

    if apply_updates and (changed_sources or item_updates > 0):
        sources_path.write_text(json.dumps(sources, indent=2) + "\n", encoding="utf-8")
        recompute_manifest(catalog_dir, primary_rev or sources[0]["revisionId"], len(changed_sources))
        errors = validate_catalog(catalog_dir)
        if errors:
            print("ERROR: Updated catalog failed validation; aborting publication.")
            for e in errors:
                print(f"  - {e}")
            return 2

    lines = [
        "# OSRS Wiki Synchronization Report",
        "",
        f"- **Timestamp (UTC):** {datetime.now(timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ')}",
        f"- **Monitored Pages:** {len(sources)}",
        f"- **Changed Wiki Pages:** {len(changed_sources)}",
        f"- **Updated Item Mapping Values:** {item_updates}",
        f"- **Requires Human Review:** {'YES (core method/formula page changed)' if requires_human_review else 'No'}",
        "",
    ]
    if changed_sources:
        lines.append("## Revision Changes")
        lines.append("")
        lines.append("| Page | Previous Rev | New Rev | Timestamp |")
        lines.append("|---|---:|---:|---|")
        for c in changed_sources:
            lines.append(f"| {c['pageTitle']} | {c['oldRev']} | {c['newRev']} | {c['newTimestamp']} |")
        lines.append("")
    if discovered_headings:
        lines.append(f"## Parsed Table Headings ({len(discovered_headings)} rows)")
        lines.append("")
        for h in discovered_headings[:30]:
            lines.append(f"- {h}")
        lines.append("")

    report_path.parent.mkdir(parents=True, exist_ok=True)
    report_path.write_text("\n".join(lines), encoding="utf-8")
    print(f"Report written to {report_path} ({len(changed_sources)} page changes, {item_updates} item updates).")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="OSRS Wiki catalog sync collector")
    parser.add_argument("--catalog-dir", default="src/main/resources/catalog")
    parser.add_argument("--report", default="build/wiki-sync-report.md")
    parser.add_argument("--apply", action="store_true", help="Write updated revisions and recompute manifest")
    parser.add_argument("--sync-items", action="store_true", help="Sync High/Low Alch values from OSRS Wiki Mapping API")
    args = parser.parse_args()
    return run_sync(Path(args.catalog_dir), Path(args.report), args.apply, args.sync_items)


if __name__ == "__main__":
    sys.exit(main())
