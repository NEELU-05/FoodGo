#!/usr/bin/env python3
"""
Automated integrity verifier for app/src/main/assets/zomato_siliguri_seed.json.

Asserts D-01, D-02, D-03, and FOUND-02/FOUND-03 security & asset constraints.
"""

from __future__ import annotations

import json
import sys
from collections import defaultdict
from pathlib import Path

SEED_PATH = Path("app/src/main/assets/zomato_siliguri_seed.json")

CANONICAL_ASSET_KEYS = {
    "cat_biryani",
    "cat_bengali",
    "cat_pizza",
    "cat_chinese",
    "cat_momos",
    "cat_north_indian",
    "cat_tandoor",
    "cat_mughlai",
    "cat_south_indian",
    "cat_burgers",
    "cat_fast_food",
    "cat_bakery",
    "cat_desserts",
    "cat_ice_cream",
    "cat_waffle",
    "cat_beverages",
    "cat_thali",
    "cat_seafood",
    "cat_chaat",
    "cat_snacks",
    "cat_continental",
    "cat_italian",
    "cat_mexican",
    "cat_asian",
    "cat_combo",
    "food_placeholder",
}

EXPECTED_PIN_CODES = {f"7340{i:02d}" for i in range(1, 16)}


def main() -> None:
    assert SEED_PATH.exists(), f"Missing seed file: {SEED_PATH}"
    raw_text = SEED_PATH.read_text(encoding="utf-8")
    size_bytes = len(raw_text.encode("utf-8"))
    assert 80 * 1024 <= size_bytes <= 400 * 1024, (
        f"Seed size {size_bytes} bytes outside expected 80 KB - 400 KB range"
    )

    # Zero external image or HTTP URLs
    assert "http://" not in raw_text.lower(), "Found forbidden http:// URL in seed JSON"
    assert "https://" not in raw_text.lower(), "Found forbidden https:// URL in seed JSON"

    data = json.loads(raw_text)
    restaurants = data["restaurants"]
    categories = data["categories"]
    food_items = data["foodItems"]
    coupons = data["coupons"]

    # D-01 & D-03: 50 Siliguri restaurants, 45 ACTIVE / 5 INACTIVE, ratings >= 4.0, pin codes 734001..734015
    assert len(restaurants) == 50, f"Expected 50 restaurants, got {len(restaurants)}"
    active_cnt = sum(1 for r in restaurants if r["status"] == "ACTIVE")
    inactive_cnt = sum(1 for r in restaurants if r["status"] == "INACTIVE")
    assert active_cnt == 45, f"Expected 45 ACTIVE restaurants, got {active_cnt}"
    assert inactive_cnt == 5, f"Expected 5 INACTIVE restaurants, got {inactive_cnt}"

    rest_ids = set()
    for r in restaurants:
        rid = r["restaurantId"]
        assert rid not in rest_ids, f"Duplicate restaurantId: {rid}"
        rest_ids.add(rid)
        assert r["city"] == "Siliguri", f"Invalid city for {rid}: {r['city']}"
        assert set(r["servicePinCodes"]) == EXPECTED_PIN_CODES, (
            f"Pin codes mismatch for {rid}"
        )
        assert isinstance(r["ratingAvg"], (int, float)) and r["ratingAvg"] >= 4.0, (
            f"Rating < 4.0 for {rid}: {r['ratingAvg']}"
        )
        assert r["ratingCount"], f"Missing ratingCount for {rid}"
        assert r["costForTwo"] > 0, f"Invalid costForTwo for {rid}"
        assert r["locality"], f"Missing locality for {rid}"
        assert r["imageKey"] in CANONICAL_ASSET_KEYS, (
            f"Unknown restaurant imageKey {r['imageKey']} on {rid}"
        )
        assert r["imageKey"] != "food_placeholder", (
            f"Restaurant {rid} fell back to food_placeholder"
        )

    # Categories check
    cat_ids = {c["categoryId"] for c in categories}
    assert len(cat_ids) == len(categories), "Duplicate categoryId found"
    for c in categories:
        assert c["restaurantId"] in rest_ids, (
            f"Category {c['categoryId']} references unknown restaurant {c['restaurantId']}"
        )

    # D-02: 8-10 dishes per restaurant, 400..500 total, unique names per restaurant, price > 0
    assert 400 <= len(food_items) <= 500, (
        f"Expected 400..500 foodItems, got {len(food_items)}"
    )
    dishes_by_rest: dict[str, list[dict]] = defaultdict(list)
    food_ids = set()
    for item in food_items:
        fid = item["foodId"]
        assert fid not in food_ids, f"Duplicate foodId: {fid}"
        food_ids.add(fid)
        rid = item["restaurantId"]
        assert rid in rest_ids, f"FoodItem {fid} references unknown restaurant {rid}"
        assert item["categoryId"] in cat_ids, (
            f"FoodItem {fid} references unknown category {item['categoryId']}"
        )
        assert isinstance(item["price"], (int, float)) and item["price"] > 0, (
            f"Non-positive price on {fid}: {item['price']}"
        )
        assert isinstance(item["isVeg"], bool), f"Invalid isVeg type on {fid}"
        assert isinstance(item["availability"], bool), f"Invalid availability on {fid}"
        assert item["imageKey"] in CANONICAL_ASSET_KEYS, (
            f"Unknown food imageKey {item['imageKey']} on {fid}"
        )
        assert item["imageKey"] != "food_placeholder", (
            f"FoodItem {fid} fell back to food_placeholder"
        )
        dishes_by_rest[rid].append(item)

    for rid in rest_ids:
        items = dishes_by_rest[rid]
        assert 8 <= len(items) <= 10, (
            f"Restaurant {rid} has {len(items)} dishes (expected 8..10)"
        )
        names = [d["name"].strip().lower() for d in items]
        assert len(names) == len(set(names)), (
            f"Duplicate dish names in restaurant {rid}: {names}"
        )

    # Coupons check (7 demo coupons including expired and maxed-out test fixtures)
    assert len(coupons) == 7, f"Expected 7 coupons, got {len(coupons)}"
    codes = {c["code"] for c in coupons}
    expected_codes = {
        "WELCOME50",
        "SILIGURI20",
        "FLAT75",
        "FREEDEL",
        "FEAST150",
        "EXPIRED10",
        "MAXEDOUT",
    }
    assert codes == expected_codes, f"Coupon codes mismatch: {codes}"

    print(
        f"VERIFIED: {len(restaurants)} restaurants ({active_cnt} ACTIVE / {inactive_cnt} INACTIVE), "
        f"{len(categories)} categories, {len(food_items)} dishes, {len(coupons)} coupons, "
        f"{size_bytes / 1024:.1f} KB, 0 external URLs."
    )


if __name__ == "__main__":
    try:
        main()
    except AssertionError as exc:
        print(f"SEED VERIFICATION FAILED: {exc}", file=sys.stderr)
        sys.exit(1)
