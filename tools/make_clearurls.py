#!/usr/bin/env python3
"""Make clearurls_rules.txt: which parts of a link are tracking, for "Clean copied links".

From the ClearURLs rules (https://github.com/ClearURLs/Rules, data.min.json, LGPL-3.0),
by Kevin Roebert and the ClearURLs contributors. Converted to a plain line format so the
keyboard needs no JSON library:

  P <TAB> name <TAB> urlPattern    a site (regex on the whole link)
  R <TAB> regex                    a query or #fragment field to remove (whole key must match)
  W <TAB> regex                    raw rule: removed from the link wherever it matches
  E <TAB> regex                    exception: links matching this are left alone
  D <TAB> regex                    redirect wrapper: group 1 is the real link

Left out, as in ClearURLs' default settings: referral-marketing rules (affiliate tags stay),
and "complete providers" (whole tracking sites, which ClearURLs blocks instead of cleaning).

Usage: python3 tools/make_clearurls.py path/to/data.min.json
"""
import json
import sys
from pathlib import Path

data = json.load(open(sys.argv[1], encoding="utf-8"))
out = [
    "# ClearURLs rules (LGPL-3.0), by Kevin Roebert and the ClearURLs contributors:",
    "# https://github.com/ClearURLs/Rules. Converted by tools/make_clearurls.py; see licenses/.",
]
count = 0
for name, p in data["providers"].items():
    if p.get("completeProvider"):
        continue
    out.append(f"P\t{name}\t{p['urlPattern']}")
    for kind, key in (("R", "rules"), ("W", "rawRules"), ("E", "exceptions"), ("D", "redirections")):
        for rx in p.get(key, []):
            if "\t" in rx or "\n" in rx:
                continue
            out.append(f"{kind}\t{rx}")
    count += 1

dest = Path(__file__).resolve().parent.parent / "app/src/main/assets/clearurls_rules.txt"
dest.write_text("\n".join(out) + "\n", encoding="utf-8")
print(f"{count} sites written to {dest.name}")
