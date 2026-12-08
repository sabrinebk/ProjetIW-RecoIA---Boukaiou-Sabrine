from contextlib import asynccontextmanager
from fastapi import FastAPI, HTTPException, Query
from app.config import APP_NAME, APP_VERSION, ENABLE_GRPC
from app.schemas import RecommendationRequest
from app.model.recommender import BookRecommender
from app.services.metadata_apis import search_external_books
import json
from app.config import CATALOG_PATH

recommender = BookRecommender()

@asynccontextmanager
async def lifespan(app: FastAPI):
    yield

app = FastAPI(title=APP_NAME, version=APP_VERSION, lifespan=lifespan,
              description="Service de recommandations de livres RecoIA.")

@app.get("/health")
def health():
    return {"status": "ok", "service": APP_NAME, "version": APP_VERSION}

@app.get("/api/v1/model/status")
def model_status():
    return recommender.status()

@app.post("/api/v1/model/reload")
def reload_model():
    try:
        recommender.reload()
        return recommender.status()
    except Exception as exc:
        raise HTTPException(status_code=500, detail=str(exc))

@app.get("/api/v1/books")
def list_books(limit: int = Query(20, ge=1, le=100), offset: int = Query(0, ge=0)):
    if not CATALOG_PATH.exists():
        raise HTTPException(status_code=503, detail="Catalogue non préparé.")
    books = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
    return {"total": len(books), "items": books[offset:offset + limit]}

@app.get("/api/v1/books/search/external")
def external_book_search(q: str = Query(..., min_length=2), limit: int = Query(10, ge=1, le=20)):
    try:
        return {"query": q, "items": search_external_books(q, limit)}
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"Erreur API externe : {exc}")

@app.get("/api/v1/books/{book_id}")
def get_book(book_id: str):
    if not CATALOG_PATH.exists():
        raise HTTPException(status_code=503, detail="Catalogue non préparé.")
    books = json.loads(CATALOG_PATH.read_text(encoding="utf-8"))
    for book in books:
        if str(book.get("book_id")) == str(book_id):
            return book
    raise HTTPException(status_code=404, detail="Livre introuvable.")

@app.post("/api/v1/recommendations")
def get_recommendations(request: RecommendationRequest):
    try:
        items = recommender.recommend(request.model_dump())
        return {"user_id": request.user_id, "count": len(items), "items": items}
    except RuntimeError as exc:
        raise HTTPException(status_code=503, detail=str(exc))
    except Exception as exc:
        raise HTTPException(status_code=500, detail=f"Erreur recommandation : {exc}")
