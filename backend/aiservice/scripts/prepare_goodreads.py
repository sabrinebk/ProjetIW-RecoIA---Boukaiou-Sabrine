import argparse
import gzip
import heapq
import json
import csv
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / "data" / "raw"
OUT = ROOT / "data" / "processed"
MAX_ALLOWED = 500

def parse_json_lines(path: Path):
    opener = gzip.open if path.suffix == ".gz" else open
    with opener(path, "rt", encoding="utf-8") as stream:
        for line in stream:
            line = line.strip()
            if not line:
                continue
            try:
                yield json.loads(line)
            except json.JSONDecodeError:
                continue

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--max-books", type=int, default=500)
    parser.add_argument("--max-interactions", type=int, default=500)
    args = parser.parse_args()
    if not 1 <= args.max_books <= MAX_ALLOWED:
        raise SystemExit("--max-books doit être compris entre 1 et 500.")
    if not 1 <= args.max_interactions <= MAX_ALLOWED:
        raise SystemExit("--max-interactions doit être compris entre 1 et 500.")

    required = [
        RAW / "goodreads_books.json.gz",
        RAW / "goodreads_interactions.csv",
        RAW / "goodreads_book_genres_initial.json.gz",
        RAW / "goodreads_book_authors.json.gz",
        RAW / "book_id_map.csv",
    ]
    missing = [str(p) for p in required if not p.exists()]
    if missing:
        raise SystemExit("Fichiers manquants :\n" + "\n".join(missing))

    OUT.mkdir(parents=True, exist_ok=True)
    print("Lecture du catalogue Goodreads : conservation en mémoire des 500 meilleurs livres maximum...")
    heap = []
    counter = 0
    for row in parse_json_lines(RAW / "goodreads_books.json.gz"):
        book_id = str(row.get("book_id") or row.get("goodreads_book_id") or "")
        title = (row.get("title") or "").strip()
        if not book_id or not title:
            continue
        authors_raw = row.get("authors") or []
        if isinstance(authors_raw, str):
            author_ids = [a.strip() for a in authors_raw.split(";") if a.strip()]
        else:
            author_ids = [
                str(a.get("author_id")) if isinstance(a, dict) and a.get("author_id") else str(a)
                for a in authors_raw if a
            ]
        authors = []
        try:
            ratings_count = int(row.get("ratings_count") or 0)
        except (ValueError, TypeError):
            ratings_count = 0
        try:
            average_rating = float(row.get("average_rating") or 0)
        except (ValueError, TypeError):
            average_rating = 0.0
        book = {
            "book_id": book_id,
            "title": title,
            "authors": authors,
            "_author_ids": author_ids,
            "description": row.get("description") or "",
            "average_rating": average_rating,
            "ratings_count": ratings_count,
            "publication_year": row.get("original_publication_year"),
            "language": row.get("language_code"),
            "isbn": row.get("isbn"),
            "cover_url": row.get("image_url"),
            "publisher": row.get("publisher"),
            "categories": [],
        }
        entry = (ratings_count, bool(book["description"]), counter, book)
        counter += 1
        if len(heap) < args.max_books:
            heapq.heappush(heap, entry)
        elif entry[:3] > heap[0][:3]:
            heapq.heapreplace(heap, entry)

    books = [entry[3] for entry in sorted(heap, key=lambda x: x[:3], reverse=True)]
    selected_ids = {b["book_id"] for b in books}
    selected_author_ids = {author_id for book in books for author_id in book.get("_author_ids", [])}
    print(f"Livres retenus : {len(books)}")

    print("Résolution des identifiants d'auteurs en noms...")
    author_names = {}
    for row in parse_json_lines(RAW / "goodreads_book_authors.json.gz"):
        author_id = str(row.get("author_id") or "")
        if author_id in selected_author_ids and row.get("name"):
            author_names[author_id] = str(row["name"]).strip()
    for book in books:
        # Les noms sont préférés; les identifiants sans nom connu sont ignorés.
        book["authors"] = [author_names[x] for x in book.get("_author_ids", []) if x in author_names]
        book.pop("_author_ids", None)

    print("Lecture des genres uniquement pour les livres sélectionnés...")
    book_by_id = {b["book_id"]: b for b in books}
    for row in parse_json_lines(RAW / "goodreads_book_genres_initial.json.gz"):
        bid = str(row.get("book_id", ""))
        if bid in selected_ids:
            genres = row.get("genres", {})
            if isinstance(genres, dict):
                book = book_by_id.get(bid)
                if book:
                    book["categories"] = [name for name, count in genres.items()
                                          if count and name.lower() != "none"]

    
    print("Lecture de la table de correspondance Goodreads (seulement les livres retenus)...")
    goodreads_to_internal = {}

    with (RAW / "book_id_map.csv").open(
        "r", encoding="utf-8-sig", newline=""
    ) as stream:
        reader = csv.DictReader(stream)

        required_columns = {"book_id_csv", "book_id"}

        if not reader.fieldnames or not required_columns.issubset(reader.fieldnames):
            raise SystemExit(
                "Colonnes attendues absentes de book_id_map.csv : "
                "book_id_csv, book_id"
            )

        for row in reader:
            internal_id = (row.get("book_id_csv") or "").strip()
            goodreads_id = (row.get("book_id") or "").strip()

            if internal_id and goodreads_id and goodreads_id in selected_ids:
                goodreads_to_internal[internal_id] = goodreads_id

    print(f"Correspondances trouvées : {len(goodreads_to_internal)}")


    print("Extraction d'au plus 500 interactions au total...")
    selected_interactions = []
    seen = set()
    with (RAW / "goodreads_interactions.csv").open("r", encoding="utf-8", newline="") as stream:
        reader = csv.DictReader(stream)
        required_columns = {"user_id", "book_id", "rating"}
        if not reader.fieldnames or not required_columns.issubset(reader.fieldnames):
            raise SystemExit("Colonnes attendues absentes de goodreads_interactions.csv : user_id, book_id, rating")
        for row in reader:
            goodreads_id = goodreads_to_internal.get((row.get("book_id") or "").strip())
            user_id = (row.get("user_id") or "").strip()
            if not goodreads_id or not user_id:
                continue
            key = (user_id, goodreads_id)
            if key in seen:
                continue
            seen.add(key)
            try:
                rating = int(row.get("rating") or 0)
            except (ValueError, TypeError):
                rating = 0
            selected_interactions.append({
                "user_id": user_id,
                "book_id": goodreads_id,
                "rating": rating,
                "is_read": (row.get("is_read") or ""),
            })
            if len(selected_interactions) >= args.max_interactions:
                break

    unique = selected_interactions[:args.max_interactions]

    (OUT / "catalog.json").write_text(json.dumps(books, ensure_ascii=False, indent=2), encoding="utf-8")
    with (OUT / "interactions.csv").open("w", encoding="utf-8", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=["user_id", "book_id", "rating", "is_read"])
        writer.writeheader()
        writer.writerows(unique)
    metadata = {
        "source": "Goodreads public dataset",
        "max_books_requested": args.max_books,
        "books_selected": len(books),
        "max_interactions_requested": args.max_interactions,
        "interactions_selected_total": len(unique),
        "limits_enforced": True,
    }
    (OUT / "preparation_metadata.json").write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    print(json.dumps(metadata, indent=2))
    print("Préparation terminée.")

if __name__ == "__main__":
    main()
