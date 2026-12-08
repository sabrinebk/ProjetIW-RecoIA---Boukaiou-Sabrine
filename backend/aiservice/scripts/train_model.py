import json
from pathlib import Path
import sys
import numpy as np

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
from app.config import MODEL_NAME, CATALOG_PATH, EMBEDDINGS_PATH, MODEL_METADATA_PATH, INTERACTIONS_PATH

def text_for_book(book: dict) -> str:
    fields = [
        book.get("title", ""),
        " ".join(book.get("authors") or []),
        book.get("description", ""),
        " ".join(book.get("categories") or []),
        book.get("publisher", ""),
    ]
    return " ".join(str(x) for x in fields if x).strip()

def main():
    if not CATALOG_PATH.exists():
        raise SystemExit("Catalogue absent. Lance prepare_goodreads.py.")
    books = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
    if len(books) > 500:
        raise SystemExit("Sécurité : plus de 500 livres détectés.")
    if not books:
        raise SystemExit("Le catalogue est vide.")
    if INTERACTIONS_PATH.exists():
        import csv
        with INTERACTIONS_PATH.open("r", encoding="utf-8", newline="") as stream:
            count = sum(1 for _ in csv.DictReader(stream))
        if count > 500:
            raise SystemExit("Sécurité : plus de 500 interactions détectées.")

    print(f"Chargement du modèle : {MODEL_NAME}")
    try:
        from sentence_transformers import SentenceTransformer
    except Exception as exc:
        raise SystemExit(
            "Impossible de charger sentence-transformers. Vérifie la politique Windows "
            "Smart App Control et les versions installées. Détail : " + str(exc)
        )
    model = SentenceTransformer(MODEL_NAME)
    texts = [text_for_book(book) or book.get("title", "") for book in books]
    embeddings = model.encode(texts, batch_size=16, show_progress_bar=True,
                              convert_to_numpy=True, normalize_embeddings=True)
    EMBEDDINGS_PATH.parent.mkdir(parents=True, exist_ok=True)
    np.save(EMBEDDINGS_PATH, embeddings.astype(np.float32))
    metadata = {
        "model_name": MODEL_NAME,
        "books_count": len(books),
        "embedding_dimension": int(embeddings.shape[1]),
        "normalized": True,
        "max_books": 500,
        "max_interactions_total": 500,
    }
    MODEL_METADATA_PATH.write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    print(json.dumps(metadata, indent=2))
    print("Entraînement/encodage terminé.")

if __name__ == "__main__":
    main()
