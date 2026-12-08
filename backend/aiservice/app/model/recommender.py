import json
from pathlib import Path
from typing import Any
import numpy as np
import csv
from app.config import MODEL_NAME, CATALOG_PATH, EMBEDDINGS_PATH, INTERACTIONS_PATH

class BookRecommender:
    def __init__(self):
        self.books: list[dict[str, Any]] = []
        self.embeddings: np.ndarray | None = None
        self.interactions: list[dict[str, str]] = []
        self.model = None
        self.load_error: str | None = None
        self.reload()

    def reload(self):
        self.books = []
        self.embeddings = None
        if not CATALOG_PATH.exists() or not EMBEDDINGS_PATH.exists():
            self.load_error = "Catalogue ou embeddings absents. Exécute les scripts de préparation et de modèle."
            return
        self.books = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
        if len(self.books) > 500:
            raise ValueError("Le catalogue dépasse la limite de 500 livres.")
        self.embeddings = np.load(EMBEDDINGS_PATH)
        if len(self.books) != len(self.embeddings):
            raise ValueError("Le nombre d'embeddings ne correspond pas au nombre de livres.")
        self.interactions = []
        if INTERACTIONS_PATH.exists():
            with INTERACTIONS_PATH.open("r", encoding="utf-8", newline="") as stream:
                self.interactions = list(csv.DictReader(stream))
            if len(self.interactions) > 500:
                raise ValueError("Plus de 500 interactions détectées.")
        self.load_error = None

    def status(self):
        return {
            "ready": self.embeddings is not None,
            "books_count": len(self.books),
            "interactions_count_total": len(self.interactions),
            "max_books": 500,
            "max_interactions_total": 500,
            "model_name": MODEL_NAME,
            "error": self.load_error,
        }

    def _ensure_text_model(self):
        if self.model is None:
            from sentence_transformers import SentenceTransformer
            self.model = SentenceTransformer(MODEL_NAME)
        return self.model

    def recommend(self, payload: dict[str, Any]) -> list[dict[str, Any]]:
        if self.embeddings is None:
            raise RuntimeError(self.load_error or "Modèle non prêt.")
        ids = [str(b.get("book_id")) for b in self.books]
        index_by_id = {book_id: i for i, book_id in enumerate(ids)}
        excluded = set(map(str, payload.get("rejected_book_ids", [])))
        excluded.update(map(str, payload.get("interacted_book_ids", [])))
        positive = set(map(str, payload.get("liked_book_ids", [])))
        positive.update(map(str, payload.get("interacted_book_ids", [])))

        # Profil de contenu : moyenne des livres appréciés + intérêts textuels.
        profile_vectors = [self.embeddings[index_by_id[x]] for x in positive if x in index_by_id]
        interests = payload.get("interests") or []
        if interests:
            interest_text = " ".join(map(str, interests))
            interest_vector = self._ensure_text_model().encode(
                [interest_text], convert_to_numpy=True, normalize_embeddings=True
            )[0]
            profile_vectors.append(interest_vector)
        if profile_vectors:
            profile = np.mean(np.vstack(profile_vectors), axis=0, keepdims=True)
            norm = np.linalg.norm(profile)
            if norm:
                profile = profile / norm
            content_scores = (profile @ self.embeddings.T)[0]
        else:
            # Cold start : popularité/rating Goodreads, sans inventer de profil.
            content_scores = np.array([
                (float(b.get("average_rating") or 0) / 5.0) * 0.7
                + min(float(b.get("ratings_count") or 0), 100000) / 100000 * 0.3
                for b in self.books
            ])

        # Le filtrage collaboratif est volontairement expérimental et faiblement pondéré.
        collaborative = np.zeros(len(self.books), dtype=float)
        user_id = payload.get("user_id")
        if user_id and self.interactions:
            positive_ids = {
                str(row.get("book_id")) for row in self.interactions
                if str(row.get("user_id")) == str(user_id)
                and float(row.get("rating") or 0) >= 4
            }
            positive_indices = [index_by_id[x] for x in positive_ids if x in index_by_id]
            if positive_indices:
                collaborative = np.max(
                    self.embeddings @ self.embeddings[positive_indices].T, axis=1
                )

        # Avec un petit échantillon, le contenu domine largement.
        beta = 0.05 if np.any(collaborative) else 0.0
        scores = (1.0 - beta) * content_scores + beta * collaborative

        preferred_languages = {str(x).lower() for x in payload.get("preferred_languages", [])}
        results = []
        for i, book in enumerate(self.books):
            book_id = ids[i]
            if book_id in excluded:
                continue
            score = float(scores[i])
            language = str(book.get("language") or "").lower()
            if preferred_languages and language and language not in preferred_languages:
                score *= 0.92
            reason = "Correspondance avec vos centres d'intérêt" if interests or positive else "Suggestion populaire pour démarrer"
            results.append({
                "book_id": book_id,
                "title": book.get("title", "Titre inconnu"),
                "authors": book.get("authors") or [],
                "score": round(max(0.0, min(score, 1.0)), 4),
                "reason": reason,
                "description": book.get("description"),
                "cover_url": book.get("cover_url"),
                "language": book.get("language"),
            })
        results.sort(key=lambda x: x["score"], reverse=True)
        return results[:int(payload.get("limit", 10))]
