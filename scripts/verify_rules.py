import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RULES_PATH = ROOT / "firestore.rules"
FIREBASE_JSON_PATH = ROOT / "firebase.json"
COLLECTIONS_KT_PATH = ROOT / "app/src/main/java/com/foodgo/app/data/remote/FirestoreCollections.kt"


def main() -> None:
    rules_text = RULES_PATH.read_text(encoding="utf-8")
    firebase_cfg = json.loads(FIREBASE_JSON_PATH.read_text(encoding="utf-8"))

    assert firebase_cfg.get("firestore", {}).get("rules") == "firestore.rules", (
        "firebase.json must point firestore.rules to 'firestore.rules'"
    )

    required_clauses = [
        "rules_version = '2';",
        "catalog_seeded",
        "role == 'CUSTOMER'",
        "status == 'ACTIVE'",
        "hasAny(['role', 'status'])",
        "allow read, write: if false;",
        "resource.data.status != 'Payment Failed'",
        "hasOnly(['readStatus'])",
        "allow update, delete: if false;",
        "request.resource.data.status == 'COD_COLLECTED'",
    ]
    for clause in required_clauses:
        assert clause in rules_text, f"Missing required security guard clause: {clause}"

    # Verify no permissive authenticated or unauthenticated wildcard write rules exist
    permissive_write_pattern = re.compile(
        r"allow\s+(?:write|create|update|delete)\s*:\s*if\s+(?:true|request\.auth\s*!=\s*null|isSignedIn\(\))\s*;"
    )
    matches = permissive_write_pattern.findall(rules_text)
    assert not matches, f"Found permissive write rule(s) in firestore.rules: {matches}"

    # Verify OrderItems and Payments keep read and create separated (no request.resource in allow read)
    for collection in ("OrderItems", "Payments"):
        block_match = re.search(
            rf"match\s+/{collection}/\{{[^}}]+\}}\s*\{{(?P<body>.*?)\n\s*\}}",
            rules_text,
            re.DOTALL,
        )
        assert block_match, f"Missing match block for {collection}"
        body = block_match.group("body")
        read_lines = [line.strip() for line in body.splitlines() if "allow read" in line]
        assert read_lines, f"Missing allow read rule in {collection}"
        for line in read_lines:
            assert "request.resource" not in line, (
                f"{collection} allow read must not reference request.resource: {line}"
            )

    # Verify all 15+ collections from FirestoreCollections.kt are matched in firestore.rules
    collections_kt = COLLECTIONS_KT_PATH.read_text(encoding="utf-8")
    collection_names = re.findall(
        r'const val (?!DOC_|ROLE_|STATUS_)[A-Z0-9_]+\s*=\s*"([A-Za-z0-9_]+)"',
        collections_kt,
    )
    assert len(collection_names) >= 16, (
        f"Expected at least 16 collection constants in FirestoreCollections.kt, found {collection_names}"
    )
    for col in collection_names:
        assert f"match /{col}/" in rules_text, (
            f"Collection '{col}' from FirestoreCollections.kt is not matched in firestore.rules"
        )

    print(
        f"VERIFIED firestore.rules: {len(collection_names)} collections matched, "
        f"all {len(required_clauses)} guard clauses present, 0 permissive write rules."
    )


if __name__ == "__main__":
    main()
