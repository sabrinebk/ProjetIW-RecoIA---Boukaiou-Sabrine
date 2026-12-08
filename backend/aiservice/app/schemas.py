from pydantic import BaseModel, Field
from typing import List, Optional

class RecommendationRequest(BaseModel):
    user_id: Optional[str] = None
    interacted_book_ids: List[str] = Field(default_factory=list)
    liked_book_ids: List[str] = Field(default_factory=list)
    rejected_book_ids: List[str] = Field(default_factory=list)
    interests: List[str] = Field(default_factory=list)
    preferred_languages: List[str] = Field(default_factory=list)
    limit: int = Field(default=10, ge=1, le=50)

class RecommendationItem(BaseModel):
    book_id: str
    title: str
    authors: List[str] = Field(default_factory=list)
    score: float
    reason: str
    description: Optional[str] = None
    cover_url: Optional[str] = None
    language: Optional[str] = None
