import os
from pathlib import Path
from dotenv import load_dotenv

ROOT_DIR = Path(__file__).resolve().parent.parent
load_dotenv(ROOT_DIR / ".env")

def env_path(name: str, default: str) -> Path:
    value = Path(os.getenv(name, default))
    return value if value.is_absolute() else ROOT_DIR / value

APP_NAME = os.getenv("APP_NAME", "RecoIA AI Service")
APP_VERSION = os.getenv("APP_VERSION", "1.0.0")
APP_HOST = os.getenv("APP_HOST", "0.0.0.0")
APP_PORT = int(os.getenv("APP_PORT", "8000"))
GRPC_HOST = os.getenv("GRPC_HOST", "0.0.0.0")
GRPC_PORT = int(os.getenv("GRPC_PORT", "9090"))
ENABLE_GRPC = os.getenv("ENABLE_GRPC", "false").lower() == "true"
MODEL_NAME = os.getenv("MODEL_NAME", "paraphrase-multilingual-MiniLM-L12-v2")
RAW_DATA_DIR = env_path("RAW_DATA_DIR", "data/raw")
PROCESSED_DIR = env_path("PROCESSED_DIR", "data/processed")
CATALOG_PATH = env_path("CATALOG_PATH", "data/processed/catalog.json")
INTERACTIONS_PATH = env_path("INTERACTIONS_PATH", "data/processed/interactions.csv")
EMBEDDINGS_PATH = env_path("EMBEDDINGS_PATH", "data/processed/book_embeddings.npy")
MODEL_METADATA_PATH = env_path("MODEL_METADATA_PATH", "data/processed/model_metadata.json")
GOOGLE_BOOKS_API_KEY = os.getenv("GOOGLE_BOOKS_API_KEY", "")
EXTERNAL_API_TIMEOUT = float(os.getenv("EXTERNAL_API_TIMEOUT", "15"))
