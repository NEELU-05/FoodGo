#!/usr/bin/env python3
"""
Deterministic TF-IDF Zomato Siliguri seed extractor for FoodGo.

Reads restaurant.csv, food.csv, and menu.csv from --zomato-dir (or ZOMATO_DATA_DIR),
selects the top 50 rated Siliguri restaurants, curates 8-10 cuisine-matched unique
dishes per restaurant (~450 total) with median INR prices and consensus Veg/Non-veg
classifications, and emits app/src/main/assets/zomato_siliguri_seed.json.
"""

from __future__ import annotations

import argparse
import csv
import json
import os
import re
import statistics
from collections import Counter, defaultdict
from pathlib import Path

DEFAULT_ZOMATO_DIR = (
    "C:/Users/neelo/.gemini/antigravity/brain/"
    "13bbb1dc-ba77-48e3-bf5d-ae5028291cbf/scratch/zomato"
)
DEFAULT_OUT_PATH = "app/src/main/assets/zomato_siliguri_seed.json"

SILIGURI_PIN_CODES = [f"7340{i:02d}" for i in range(1, 16)]  # 734001..734015
INACTIVE_INDICES = {4, 14, 24, 34, 44}  # Exactly 5 INACTIVE, 45 ACTIVE

CUISINE_TO_ASSET_KEY = {
    "biryani": "cat_biryani",
    "hyderabadi": "cat_biryani",
    "bengali": "cat_bengali",
    "pizzas": "cat_pizza",
    "pizza": "cat_pizza",
    "chinese": "cat_chinese",
    "tibetan": "cat_momos",
    "nepalese": "cat_momos",
    "momos": "cat_momos",
    "north indian": "cat_north_indian",
    "indian": "cat_north_indian",
    "tandoor": "cat_tandoor",
    "mughlai": "cat_mughlai",
    "south indian": "cat_south_indian",
    "burgers": "cat_burgers",
    "american": "cat_burgers",
    "fast food": "cat_fast_food",
    "bakery": "cat_bakery",
    "desserts": "cat_desserts",
    "ice cream": "cat_ice_cream",
    "waffle": "cat_waffle",
    "beverages": "cat_beverages",
    "thalis": "cat_thali",
    "thali": "cat_thali",
    "seafood": "cat_seafood",
    "chaat": "cat_chaat",
    "snacks": "cat_snacks",
    "continental": "cat_continental",
    "italian": "cat_italian",
    "mexican": "cat_mexican",
    "asian": "cat_asian",
    "malaysian": "cat_asian",
    "combo": "cat_combo",
}

NON_VEG_KEYWORDS = (
    "chicken",
    "mutton",
    "egg",
    "fish",
    "prawn",
    "keema",
    "pepperoni",
    "sausage",
    "meat",
    "lamb",
    "crab",
    "bacon",
    "ham",
    "duck",
    "shawarma",
    "kebab",
    "murgh",
    "gosht",
    "pomfret",
    "hilsa",
    "ilish",
    "rohu",
    "katla",
    "bhetki",
    "chingri",
)
VEG_OVERRIDE_PREFIXES = ("veg ", "veg-", "paneer ", "soya ", "mock ", "vegetarian ")

NOISE_SUBSTRINGS = (
    "sauce bottle",
    "carry bag",
    "cutlery",
    "tissue",
    "packaging",
    "water bottle",
    "mineral water",
    "add on",
    "add-on",
    "chutney",
    "mayo dip",
)

SILIGURI_LOCALITIES = [
    ("mahananda para", "Mahananda Para"),
    ("khalpara", "Khalpara"),
    ("sevoke road", "Sevoke Road"),
    ("sevok road", "Sevoke Road"),
    ("hill cart", "Hill Cart Road"),
    ("salbari", "Salbari"),
    ("methibari", "Methibari"),
    ("hakim para", "Hakim Para"),
    ("hakimpara", "Hakim Para"),
    ("pradhan nagar", "Pradhan Nagar"),
    ("pardhan nagar", "Pradhan Nagar"),
    ("bidhan road", "Bidhan Road"),
    ("matigara", "Matigara"),
    ("city centre", "Matigara"),
    ("city center", "Matigara"),
    ("uttarayon", "Matigara"),
    ("champasari", "Champasari"),
    ("mallaguri", "Mallaguri"),
    ("mallagudi", "Mallaguri"),
    ("pranami mandir", "Pranami Mandir Road"),
    ("jyotinagar", "Jyotinagar"),
    ("nazrul sarani", "Nazrul Sarani"),
    ("burdhawan road", "Burdwan Road"),
    ("janta nagar", "Janta Nagar"),
    ("darjeeling more", "Darjeeling More"),
    ("nivedita road", "Pradhan Nagar"),
    ("bimal sinha sarani", "Bidhan Nagar"),
    ("haidar para", "Haidar Para"),
    ("siliguri bazar", "Siliguri Bazar"),
]


def normalize_dish_name(name: str) -> str:
    return " ".join(name.strip().lower().split())


def parse_cost_for_two(cost_raw: str) -> int:
    digits = re.sub(r"[^\d]", "", cost_raw or "")
    if not digits:
        return 250
    val = int(digits)
    return val if val > 0 else 250


def extract_locality(address: str) -> str:
    low = (address or "").lower()
    for needle, label in SILIGURI_LOCALITIES:
        if needle in low:
            return label
    return "Siliguri Central"


def cuisine_to_asset(cuisine: str) -> str:
    key = (cuisine or "").strip().lower()
    return CUISINE_TO_ASSET_KEY.get(key, "food_placeholder")


def resolve_is_veg(norm_name: str, votes: Counter[str]) -> bool:
    has_veg_prefix = any(
        norm_name.startswith(prefix) or f" {prefix.strip()} " in f" {norm_name} "
        for prefix in ("veg", "paneer", "soya")
    )
    # Explicit non-veg keywords override unless clearly prefixed as veg/paneer/soya
    # Note: e.g. "veg egg roll" shouldn't happen, and "paneer tikka kebab" is veg.
    has_non_veg_kw = any(
        re.search(rf"\b{re.escape(kw)}s?\b", norm_name) for kw in NON_VEG_KEYWORDS
    )
    if has_non_veg_kw and not (
        norm_name.startswith(VEG_OVERRIDE_PREFIXES)
        and "chicken" not in norm_name
        and "mutton" not in norm_name
        and "egg" not in norm_name
        and "fish" not in norm_name
        and "prawn" not in norm_name
    ):
        return False

    if "egg" in re.findall(r"[a-z]+", norm_name) and not norm_name.startswith("eggless"):
        return False

    veg_cnt = votes.get("Veg", 0)
    non_veg_cnt = votes.get("Non-veg", 0)
    if non_veg_cnt > veg_cnt:
        return False
    if veg_cnt > non_veg_cnt:
        return True
    if has_veg_prefix:
        return True
    return True


def is_clean_dish(norm_name: str) -> bool:
    if len(norm_name) < 3 or len(norm_name) > 72:
        return False
    if any(noise in norm_name for noise in NOISE_SUBSTRINGS):
        return False
    if norm_name.startswith(("extra ", "add ", "no ")):
        return False
    return True


def build_coupons() -> list[dict]:
    # 2028-12-31T23:59:59Z -> 1861919999000 ms
    # 2024-01-01T00:00:00Z -> 1704067200000 ms
    future_expiry_ms = 1861919999000
    past_expiry_ms = 1704067200000
    return [
        {
            "couponId": "coupon_welcome50",
            "code": "WELCOME50",
            "description": "50% off up to Rs. 100 on your first Siliguri order above Rs. 199",
            "discountType": "PERCENT",
            "discountValue": 50.0,
            "minOrderAmount": 199.0,
            "maxDiscount": 100.0,
            "expiryEpochMs": future_expiry_ms,
            "usageLimit": 1000,
            "usedCount": 12,
            "status": "ACTIVE",
        },
        {
            "couponId": "coupon_siliguri20",
            "code": "SILIGURI20",
            "description": "Flat 20% off up to Rs. 80 across top Siliguri kitchens",
            "discountType": "PERCENT",
            "discountValue": 20.0,
            "minOrderAmount": 249.0,
            "maxDiscount": 80.0,
            "expiryEpochMs": future_expiry_ms,
            "usageLimit": 1000,
            "usedCount": 48,
            "status": "ACTIVE",
        },
        {
            "couponId": "coupon_flat75",
            "code": "FLAT75",
            "description": "Flat Rs. 75 off on orders above Rs. 349",
            "discountType": "FLAT",
            "discountValue": 75.0,
            "minOrderAmount": 349.0,
            "maxDiscount": 75.0,
            "expiryEpochMs": future_expiry_ms,
            "usageLimit": 500,
            "usedCount": 19,
            "status": "ACTIVE",
        },
        {
            "couponId": "coupon_freedel",
            "code": "FREEDEL",
            "description": "Free delivery on orders of Rs. 149 or more",
            "discountType": "FREE_DELIVERY",
            "discountValue": 29.0,
            "minOrderAmount": 149.0,
            "maxDiscount": 29.0,
            "expiryEpochMs": future_expiry_ms,
            "usageLimit": 1000,
            "usedCount": 85,
            "status": "ACTIVE",
        },
        {
            "couponId": "coupon_feast150",
            "code": "FEAST150",
            "description": "Flat Rs. 150 off on family feast orders above Rs. 699",
            "discountType": "FLAT",
            "discountValue": 150.0,
            "minOrderAmount": 699.0,
            "maxDiscount": 150.0,
            "expiryEpochMs": future_expiry_ms,
            "usageLimit": 300,
            "usedCount": 7,
            "status": "ACTIVE",
        },
        {
            "couponId": "coupon_expired10",
            "code": "EXPIRED10",
            "description": "Expired promotional coupon (used to verify expiry validation)",
            "discountType": "PERCENT",
            "discountValue": 10.0,
            "minOrderAmount": 99.0,
            "maxDiscount": 50.0,
            "expiryEpochMs": past_expiry_ms,
            "usageLimit": 100,
            "usedCount": 10,
            "status": "ACTIVE",
        },
        {
            "couponId": "coupon_maxedout",
            "code": "MAXEDOUT",
            "description": "Fully redeemed coupon (used to verify usage-limit validation)",
            "discountType": "FLAT",
            "discountValue": 60.0,
            "minOrderAmount": 199.0,
            "maxDiscount": 60.0,
            "expiryEpochMs": future_expiry_ms,
            "usageLimit": 5,
            "usedCount": 5,
            "status": "ACTIVE",
        },
    ]


def load_top_50_siliguri(restaurant_csv: Path) -> list[tuple[float, str, dict]]:
    siliguri = []
    with restaurant_csv.open("r", encoding="utf-8", errors="replace") as f:
        for row in csv.DictReader(f):
            if row["city"].strip().lower() == "siliguri":
                try:
                    rating = float(row["rating"].strip())
                except ValueError:
                    continue
                siliguri.append((rating, row["name"].strip(), row))
    siliguri.sort(key=lambda item: (-item[0], item[1]))
    top50 = siliguri[:50]
    if len(top50) != 50:
        raise RuntimeError(f"Expected 50 Siliguri restaurants, found {len(top50)}")
    return top50


def load_food_and_menu(
    food_csv: Path, menu_csv: Path, needed_cuisines: set[str]
) -> tuple[dict[str, list[tuple[str, str, float, bool]]], dict[str, str]]:
    food_map: dict[str, tuple[str, str]] = {}
    with food_csv.open("r", encoding="utf-8", errors="replace") as f:
        for row in csv.DictReader(f):
            fid = row["f_id"].strip()
            item = row["item"].strip()
            veg = row["veg_or_non_veg"].strip()
            if fid and item:
                food_map[fid] = (item, veg)

    global_counts: Counter[str] = Counter()
    cuisine_counts: dict[str, Counter[str]] = defaultdict(Counter)
    cuisine_prices: dict[str, dict[str, list[float]]] = defaultdict(
        lambda: defaultdict(list)
    )
    veg_votes: dict[str, Counter[str]] = defaultdict(Counter)
    display_names: dict[str, str] = {}

    with menu_csv.open("r", encoding="utf-8", errors="replace") as f:
        for row in csv.DictReader(f):
            fid = row["f_id"].strip()
            if fid not in food_map:
                continue
            item, veg = food_map[fid]
            norm = normalize_dish_name(item)
            if not is_clean_dish(norm):
                continue
            try:
                price = float(row["price"])
            except ValueError:
                continue
            if price < 20.0 or price > 5000.0:
                continue

            if norm not in display_names:
                display_names[norm] = " ".join(item.strip().split())
            global_counts[norm] += 1
            veg_votes[norm][veg] += 1
            for raw_c in row["cuisine"].split(","):
                c = raw_c.strip()
                if c:
                    cuisine_counts[c][norm] += 1
                    if c in needed_cuisines:
                        cuisine_prices[c][norm].append(price)

    ranked_by_cuisine: dict[str, list[tuple[str, str, float, bool]]] = {}
    for c in sorted(needed_cuisines):
        scored: list[tuple[float, int, str]] = []
        total_unique = len(cuisine_counts[c])
        for norm, cc in cuisine_counts[c].items():
            if cc < 2 and total_unique >= 50:
                continue
            score = (cc ** 2) / global_counts[norm]
            scored.append((score, cc, norm))
        scored.sort(key=lambda x: (-x[0], -x[1], x[2]))

        pool: list[tuple[str, str, float, bool]] = []
        for _, _, norm in scored[:80]:
            prices = cuisine_prices[c][norm]
            if not prices:
                continue
            med_price = round(float(statistics.median(prices)), 0)
            if med_price <= 0:
                continue
            is_veg = resolve_is_veg(norm, veg_votes[norm])
            pool.append((norm, display_names[norm], med_price, is_veg))
        ranked_by_cuisine[c] = pool

    return ranked_by_cuisine, display_names


def generate_seed(zomato_dir: Path, out_path: Path) -> dict:
    top50 = load_top_50_siliguri(zomato_dir / "restaurant.csv")
    needed_cuisines: set[str] = set()
    for _, _, row in top50:
        for c in row["cuisine"].split(","):
            if c.strip():
                needed_cuisines.add(c.strip())
    needed_cuisines.update({"North Indian", "Snacks"})

    ranked_by_cuisine, _ = load_food_and_menu(
        zomato_dir / "food.csv", zomato_dir / "menu.csv", needed_cuisines
    )

    restaurants: list[dict] = []
    categories: list[dict] = []
    food_items: list[dict] = []

    cuisine_cursor: Counter[str] = Counter()

    for idx, (rating, name, row) in enumerate(top50):
        zomato_id = row["id"].strip()
        rest_id = f"rest_{zomato_id}"
        cuisines = [c.strip() for c in row["cuisine"].split(",") if c.strip()]
        if not cuisines:
            cuisines = ["North Indian"]

        primary_cuisine = cuisines[0]
        rest_image_key = cuisine_to_asset(primary_cuisine)
        locality = extract_locality(row["address"])
        cost_for_two = parse_cost_for_two(row["cost"])
        status = "INACTIVE" if idx in INACTIVE_INDICES else "ACTIVE"

        # Build 1-2 categories matching restaurant's cuisines
        rest_cats = cuisines[:2]
        cat_entries: list[dict] = []
        for c_idx, cat_name in enumerate(rest_cats, start=1):
            cat_id = f"cat_{zomato_id}_{c_idx}"
            cat_entries.append(
                {
                    "categoryId": cat_id,
                    "restaurantId": rest_id,
                    "categoryName": cat_name,
                    "sortOrder": c_idx,
                }
            )
            categories.append(cat_entries[-1])

        # Select 9 dishes per restaurant (within 8-10 range -> 450 total dishes)
        target_dishes = 9
        selected_norms: set[str] = set()
        selected_dishes: list[tuple[str, str, float, bool, str, str]] = []

        # Distribute dishes evenly across restaurant cuisines, advancing cursor for variety
        pools_for_rest = [(c, ranked_by_cuisine.get(c, [])) for c in cuisines]
        fallback_pool = ranked_by_cuisine.get("Snacks", []) + ranked_by_cuisine.get(
            "North Indian", []
        )

        attempts = 0
        c_turn = 0
        while len(selected_dishes) < target_dishes and attempts < 400:
            attempts += 1
            c_name, pool = pools_for_rest[c_turn % len(pools_for_rest)]
            c_turn += 1
            if not pool:
                continue
            pos = cuisine_cursor[c_name] % len(pool)
            cuisine_cursor[c_name] += 1
            norm, disp_name, price, is_veg = pool[pos]
            if norm in selected_norms:
                continue
            selected_norms.add(norm)
            cat_id = (
                cat_entries[0]["categoryId"]
                if len(cat_entries) == 1 or c_name == rest_cats[0]
                else cat_entries[1]["categoryId"]
            )
            dish_asset = cuisine_to_asset(c_name)
            selected_dishes.append(
                (disp_name, c_name, price, is_veg, cat_id, dish_asset)
            )

        # Fallback if a niche cuisine lacked enough distinct dishes
        fb_idx = 0
        while len(selected_dishes) < 8 and fb_idx < len(fallback_pool):
            norm, disp_name, price, is_veg = fallback_pool[fb_idx]
            fb_idx += 1
            if norm in selected_norms:
                continue
            selected_norms.add(norm)
            selected_dishes.append(
                (
                    disp_name,
                    rest_cats[0],
                    price,
                    is_veg,
                    cat_entries[0]["categoryId"],
                    cuisine_to_asset(rest_cats[0]),
                )
            )

        for d_idx, (disp_name, c_name, price, is_veg, cat_id, dish_asset) in enumerate(
            selected_dishes, start=1
        ):
            diet_label = "Pure Veg" if is_veg else "Chef's Non-Veg"
            food_items.append(
                {
                    "foodId": f"food_{zomato_id}_{d_idx:02d}",
                    "restaurantId": rest_id,
                    "categoryId": cat_id,
                    "name": disp_name,
                    "description": f"{diet_label} {c_name} preparation from {name}.",
                    "price": float(price),
                    "imageKey": dish_asset,
                    "isVeg": is_veg,
                    "availability": True,
                }
            )

        veg_only = all(item[3] for item in selected_dishes)
        cuisine_str = " & ".join(cuisines[:2])
        restaurants.append(
            {
                "restaurantId": rest_id,
                "name": name,
                "description": f"Popular {cuisine_str} kitchen in {locality}, Siliguri.",
                "address": row["address"].strip(),
                "locality": locality,
                "city": "Siliguri",
                "servicePinCodes": list(SILIGURI_PIN_CODES),
                "cuisines": cuisines,
                "costForTwo": cost_for_two,
                "ratingAvg": float(rating),
                "ratingCount": row["rating_count"].strip(),
                "imageKey": rest_image_key,
                "status": status,
                "vegOnly": veg_only,
            }
        )

    payload = {
        "version": 1,
        "city": "Siliguri",
        "restaurants": restaurants,
        "categories": categories,
        "foodItems": food_items,
        "coupons": build_coupons(),
    }

    out_path.parent.mkdir(parents=True, exist_ok=True)
    with out_path.open("w", encoding="utf-8") as f:
        json.dump(payload, f, indent=2, ensure_ascii=False)
    return payload


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate FoodGo Siliguri Zomato seed JSON")
    parser.add_argument(
        "--zomato-dir",
        default=os.environ.get("ZOMATO_DATA_DIR", DEFAULT_ZOMATO_DIR),
        help="Directory containing restaurant.csv, food.csv, and menu.csv",
    )
    parser.add_argument(
        "--out",
        default=DEFAULT_OUT_PATH,
        help="Output JSON path",
    )
    args = parser.parse_args()

    payload = generate_seed(Path(args.zomato_dir), Path(args.out))
    size_kb = Path(args.out).stat().st_size / 1024.0
    print(
        f"Generated {args.out} ({size_kb:.1f} KB): "
        f"{len(payload['restaurants'])} restaurants, "
        f"{len(payload['categories'])} categories, "
        f"{len(payload['foodItems'])} food items, "
        f"{len(payload['coupons'])} coupons"
    )


if __name__ == "__main__":
    main()
