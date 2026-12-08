"""Fetch every page of the persisted Bookservice catalogue for AI model preparation."""
import json
import os
from pathlib import Path
import requests

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "data" / "processed" / "catalog.json"
BASE_URL = os.getenv("BOOKSERVICE_URL", "http://localhost:8082").rstrip("/")
PAGE_SIZE = 100

def names(values):
    result = []
    for value in values or []:
        if isinstance(value, dict):
            name = value.get("name")
            if name:
                result.append(str(name))
        elif value:
            result.append(str(value))
    return result

def main():
    all_books = []
    page = 0
    while True:
        response = requests.get(
            f"{BASE_URL}/api/books",
            params={"page": page, "size": PAGE_SIZE, "sortBy": "createdAt", "direction": "ASC"},
            timeout=30,
        )
        response.raise_for_status()
        payload = response.json()
        rows = payload if isinstance(payload, list) else payload.get("content", [])
        for row in rows:
            all_books.append({
                "book_id": str(row.get("bookId")),
                "title": row.get("title") or "",
                "authors": names(row.get("authors")),
                "categories": names(row.get("categories")),
                "description": row.get("description") or "",
                "publication_year": row.get("publicationYear"),
                "language": row.get("language") or "",
                "isbn": row.get("isbn") or "",
                "cover_url": row.get("coverUrl"),
                "average_rating": 0,
                "ratings_count": 0,
                "publisher": "",
            })
        if isinstance(payload, list) or not payload.get("last", True) or len(rows) < PAGE_SIZE:
            break
        page += 1
    if not all_books:
        raise SystemExit("Bookservice ne contient aucun livre. Importez le catalogue avant la synchronisation.")
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(all_books, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"{len(all_books)} livres synchronisés depuis Bookservice vers {OUTPUT}")

if __name__ == "__main__":
    main()
