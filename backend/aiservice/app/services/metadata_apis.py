
import ast
import json
import re
import time
from difflib import SequenceMatcher
from pathlib import Path
from typing import Any

import requests

from app.config import (
    GOOGLE_BOOKS_API_KEY,
    EXTERNAL_API_TIMEOUT,
    ROOT_DIR,
)

CACHE_DIR = ROOT_DIR / "data" / "cache"
CACHE_DIR.mkdir(parents=True, exist_ok=True)

SESSION = requests.Session()
SESSION.headers.update({
    "User-Agent": "RecoIA-Student-Project/1.0 (academic book recommendation project)"
})

# Petite pause entre les requêtes pour respecter le service Open Library.
OPEN_LIBRARY_DELAY = 1.0


def _cache_key(title: str) -> str:
    safe = re.sub(
        r"[^a-zA-Z0-9_-]+",
        "_",
        title.lower()
    ).strip("_")[:80]

    return safe or "unknown"


def _normalize_title(title: str) -> str:
    """Normalise un titre pour comparer les résultats externes."""
    title = title.lower()
    title = re.sub(r"\([^)]*\)", " ", title)
    title = re.sub(r"[^a-z0-9]+", " ", title)
    return " ".join(title.split())


def _clean_authors(authors: Any) -> list[str]:
    """
    Nettoie les auteurs Goodreads.

    Le dataset peut contenir des chaînes représentant des dictionnaires,
    par exemple "{'author_id': '153394', 'role': ''}".
    Ces identifiants ne sont pas des noms d'auteurs.
    """
    if not isinstance(authors, list):
        return []

    cleaned = []

    for author in authors:
        if isinstance(author, str):
            value = author.strip()

            if not value:
                continue

            if value.startswith("{") and value.endswith("}"):
                try:
                    parsed = ast.literal_eval(value)

                    if isinstance(parsed, dict):
                        # Le dictionnaire Goodreads ne contient pas
                        # nécessairement le nom de l'auteur.
                        continue
                except (ValueError, SyntaxError):
                    pass

            cleaned.append(value)

        elif isinstance(author, dict):
            name = author.get("name") or author.get("author_name")
            if name:
                cleaned.append(str(name).strip())

    return list(dict.fromkeys(x for x in cleaned if x))


def _get_json(
    url: str,
    params: dict[str, Any]
) -> dict[str, Any] | None:
    try:
        response = SESSION.get(
            url,
            params=params,
            timeout=EXTERNAL_API_TIMEOUT
        )

        response.raise_for_status()

        data = response.json()

        return data if isinstance(data, dict) else None

    except (requests.RequestException, ValueError) as error:
        print(f"API indisponible ({url}): {error}")
        return None


def lookup_google_books(
    title: str,
    authors: list[str] | None = None
) -> dict[str, Any]:
    """Recherche Google Books. Conservée pour une utilisation ultérieure."""
    params = {
        "q": f'intitle:"{title}"',
        "maxResults": 3,
        "printType": "books",
    }

    if authors:
        params["q"] += f' inauthor:"{authors[0]}"'

    if GOOGLE_BOOKS_API_KEY:
        params["key"] = GOOGLE_BOOKS_API_KEY

    data = _get_json(
        "https://www.googleapis.com/books/v1/volumes",
        params
    )

    items = (data or {}).get("items") or []

    if not items:
        return {}

    info = items[0].get("volumeInfo", {})
    image_links = info.get("imageLinks", {})

    return {
        "description": info.get("description"),
        "authors": info.get("authors", []),
        "categories": info.get("categories", []),
        "publisher": info.get("publisher"),
        "published_date": info.get("publishedDate"),
        "language": info.get("language"),
        "preview_link": info.get("previewLink"),
        "cover_url": (
            image_links.get("thumbnail")
            or image_links.get("smallThumbnail")
        ),
        "source_google_books": True,
    }


def lookup_open_library(
    title: str,
    authors: list[str] | None = None
) -> dict[str, Any]:
    """
    Recherche plusieurs résultats Open Library et choisit
    le titre qui correspond le mieux au livre demandé.

    On ne transmet pas les identifiants Goodreads comme noms d'auteurs.
    """
    params = {
        "title": title,
        "limit": 10,
    }

    data = _get_json(
        "https://openlibrary.org/search.json",
        params
    )

    docs = (data or {}).get("docs") or []

    if not docs:
        return {}

    wanted_title = _normalize_title(title)

    candidates = []

    for doc in docs:
        external_title = doc.get("title") or ""
        normalized_external = _normalize_title(external_title)

        if not normalized_external:
            continue

        similarity = SequenceMatcher(
            None,
            wanted_title,
            normalized_external
        ).ratio()

        candidates.append((similarity, doc))

    if not candidates:
        return {}

    candidates.sort(key=lambda item: item[0], reverse=True)

    similarity, doc = candidates[0]

    # Évite de fusionner les données d'un livre différent.
    if similarity < 0.65:
        print(
            f"  Correspondance Open Library insuffisante "
            f"pour « {title} » (score={similarity:.2f})."
        )
        return {}

    cover_id = doc.get("cover_i")

    author_names = doc.get("author_name") or []

    return {
        "authors": author_names,
        "categories": (doc.get("subject") or [])[:12],
        "publisher": (doc.get("publisher") or [None])[0],
        "publication_year": doc.get("first_publish_year"),
        "language": (doc.get("language") or [None])[0],
        "open_library_key": doc.get("key"),
        "cover_url": (
            f"https://covers.openlibrary.org/b/id/{cover_id}-M.jpg"
            if cover_id else None
        ),
        "source_open_library": True,
        "external_match_title": doc.get("title"),
        "external_match_score": round(similarity, 3),
    }


def _merge(
    book: dict[str, Any],
    extra: dict[str, Any]
) -> dict[str, Any]:
    result = dict(book)

    for key, value in extra.items():
        if value in (None, "", []):
            continue

        if key == "authors":
            current_authors = _clean_authors(result.get("authors"))

            # Remplace les identifiants Goodreads par les vrais noms
            # uniquement si l'API fournit effectivement des noms.
            if value and (not current_authors or not result.get("authors")):
                result[key] = value

            elif value and result.get("authors"):
                original = result.get("authors") or []

                # Les chaînes Goodreads représentant des dictionnaires
                # ne sont pas des noms d'auteurs.
                if all(
                    isinstance(a, str)
                    and a.strip().startswith("{")
                    for a in original
                ):
                    result[key] = value

        elif key == "categories":
            current = result.get(key) or []

            if not isinstance(current, list):
                current = [str(current)]

            if not isinstance(value, list):
                value = [str(value)]

            result[key] = list(dict.fromkeys(current + value))[:20]

        elif key == "publication_year":
            if not result.get(key):
                result[key] = value

        elif not result.get(key):
            result[key] = value

    return result


def enrich_book(book: dict[str, Any]) -> dict[str, Any]:
    title = (book.get("title") or "").strip()

    if not title:
        return book

    cache_file = CACHE_DIR / f"{_cache_key(title)}.json"

    # Un cache non vide est réutilisé.
    # Un cache {} est ignoré et sera retenté.
    if cache_file.exists():
        try:
            cached = json.loads(
                cache_file.read_text(encoding="utf-8")
            )

            if isinstance(cached, dict) and cached:
                return _merge(book, cached)

        except (OSError, json.JSONDecodeError):
            pass

    print("  Recherche Open Library...")

    # Open Library uniquement pour cet enrichissement initial.
    external_data = lookup_open_library(title)

    if external_data:
        print(
            "  Correspondance trouvée :",
            external_data.get("external_match_title")
        )
    else:
        print("  Aucun enrichissement externe fiable.")

    # On n'enregistre pas les réponses vides.
    # Cela permet de retenter la recherche ultérieurement.
    if external_data:
        try:
            cache_file.write_text(
                json.dumps(
                    external_data,
                    ensure_ascii=False,
                    indent=2
                ),
                encoding="utf-8"
            )
        except OSError as error:
            print(f"  Impossible d'enregistrer le cache : {error}")

    time.sleep(OPEN_LIBRARY_DELAY)

    return _merge(book, external_data)


def search_external_books(
    query: str,
    limit: int = 10
) -> list[dict[str, Any]]:
    """Recherche des livres externes, avec Open Library en secours."""
    limit = max(1, min(limit, 20))

    results = []

    # Google Books est tenté uniquement si une clé API est configurée.
    if GOOGLE_BOOKS_API_KEY:
        google = _get_json(
            "https://www.googleapis.com/books/v1/volumes",
            {
                "q": query,
                "maxResults": min(limit, 10),
                "key": GOOGLE_BOOKS_API_KEY,
            }
        )

        for item in (google or {}).get("items", []):
            info = item.get("volumeInfo", {})

            results.append({
                "title": info.get("title", "Titre inconnu"),
                "authors": info.get("authors", []),
                "description": info.get("description"),
                "publisher": info.get("publisher"),
                "language": info.get("language"),
                "cover_url": (
                    info.get("imageLinks") or {}
                ).get("thumbnail"),
                "source": "Google Books",
                "external_id": item.get("id"),
            })

    if len(results) < limit:
        ol = _get_json(
            "https://openlibrary.org/search.json",
            {
                "q": query,
                "limit": limit - len(results),
            }
        )

        for doc in (ol or {}).get("docs", []):
            cover_id = doc.get("cover_i")

            results.append({
                "title": doc.get("title", "Titre inconnu"),
                "authors": doc.get("author_name", []),
                "description": None,
                "publisher": (doc.get("publisher") or [None])[0],
                "language": (doc.get("language") or [None])[0],
                "cover_url": (
                    f"https://covers.openlibrary.org/b/id/{cover_id}-M.jpg"
                    if cover_id else None
                ),
                "source": "Open Library",
                "external_id": doc.get("key"),
            })

    return results[:limit]
