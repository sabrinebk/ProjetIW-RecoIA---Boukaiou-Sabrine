"""Convert the prepared Goodreads catalogue JSON into the CSV format accepted by Bookservice."""
import csv
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "data" / "processed" / "catalog.json"
TARGET = ROOT / "data" / "processed" / "bookservice_import.csv"

def main():
    if not SOURCE.exists():
        raise SystemExit(f"Catalogue introuvable: {SOURCE}. Lance prepare_goodreads.py d'abord.")
    books = json.loads(SOURCE.read_text(encoding="utf-8"))
    fields = ["title", "isbn", "description", "publication_year", "page_count",
              "language", "cover_url", "preview_url", "authors", "categories"]
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    with TARGET.open("w", encoding="utf-8-sig", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=fields)
        writer.writeheader()
        for book in books:
            authors = book.get("authors") or []
            categories = book.get("categories") or []
            writer.writerow({
                "title": book.get("title") or "",
                "isbn": book.get("isbn") or "",
                "description": book.get("description") or "",
                "publication_year": book.get("publication_year") or "",
                "page_count": book.get("page_count") or "",
                "language": book.get("language") or "",
                "cover_url": book.get("cover_url") or "",
                "preview_url": book.get("preview_url") or "",
                "authors": ";".join(str(x).replace(";", ",") for x in authors if x),
                "categories": ";".join(str(x).replace(";", ",") for x in categories if x),
            })
    print(f"{len(books)} livres exportés vers: {TARGET}")

if __name__ == "__main__":
    main()
