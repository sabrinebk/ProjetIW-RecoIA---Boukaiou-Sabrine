
import argparse
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from app.services.metadata_apis import enrich_book

ROOT = Path(__file__).resolve().parents[1]
CATALOG = ROOT / "data" / "processed" / "catalog.json"


def save_catalog(books):
    """Sauvegarde atomique du catalogue."""
    temporary_file = CATALOG.with_suffix(".tmp")

    temporary_file.write_text(
        json.dumps(books, ensure_ascii=False, indent=2),
        encoding="utf-8"
    )

    temporary_file.replace(CATALOG)


def main():
    parser = argparse.ArgumentParser(
        description="Enrichissement du catalogue RecoIA avec Open Library."
    )

    parser.add_argument(
        "--limit",
        type=int,
        default=500,
        help="Nombre maximum de livres à traiter (maximum 500)."
    )

    args = parser.parse_args()

    if not 1 <= args.limit <= 500:
        raise SystemExit("--limit doit être compris entre 1 et 500.")

    if not CATALOG.exists():
        raise SystemExit(
            "catalog.json absent. Exécute d'abord "
            "scripts/prepare_goodreads.py."
        )

    books = json.loads(CATALOG.read_text(encoding="utf-8"))

    if not isinstance(books, list):
        raise SystemExit("catalog.json doit contenir une liste de livres.")

    if len(books) > 500:
        raise SystemExit(
            "Sécurité : le catalogue dépasse 500 livres."
        )

    total = min(len(books), args.limit)

    print(f"Catalogue : {len(books)} livres")
    print(f"Livres à traiter : {total}")
    print("Source externe principale : Open Library")
    print("Sauvegarde après chaque livre.")
    print("-" * 55)

    for index in range(total):
        book = books[index]

        print(
            f"\n[{index + 1}/{total}] "
            f"{book.get('title', '')[:70]}",
            flush=True
        )

        try:
            books[index] = enrich_book(book)
            save_catalog(books)

        except KeyboardInterrupt:
            save_catalog(books)
            print("\nInterruption demandée. Catalogue sauvegardé.")
            raise SystemExit(1)

        except Exception as error:
            print(f"Erreur pour ce livre : {error}")
            # Le livre original reste dans le catalogue.
            save_catalog(books)

    print("\n" + "-" * 55)
    print("Enrichissement terminé.")
    print(f"Catalogue conservé : {len(books)} livres.")
    print(f"Livres traités pendant cette exécution : {total}.")
    print(f"Fichier sauvegardé : {CATALOG}")


if __name__ == "__main__":
    main()
