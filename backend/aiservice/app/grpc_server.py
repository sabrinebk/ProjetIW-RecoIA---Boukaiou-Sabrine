"""Serveur gRPC RecoIA. Générer les stubs avant lancement."""
from concurrent import futures
import sys
from pathlib import Path
import grpc
from app.model.recommender import BookRecommender
sys.path.insert(0, str(Path(__file__).resolve().parent / "generated"))
import ai_service_pb2
import ai_service_pb2_grpc

class AIRecommendationService(ai_service_pb2_grpc.AIRecommendationServiceServicer):
    def __init__(self):
        self.recommender = BookRecommender()

    def Recommend(self, request, context):
        payload = {
            "user_id": request.user_id or None,
            "liked_book_ids": list(request.liked_book_ids),
            "rejected_book_ids": list(request.rejected_book_ids),
            "interests": list(request.interests),
            "preferred_languages": list(request.preferred_languages),
            "limit": request.limit if request.limit > 0 else 10,
            "interacted_book_ids": [],
        }
        try:
            items = self.recommender.recommend(payload)
            return ai_service_pb2.RecommendResponse(items=[
                ai_service_pb2.RecommendedBook(
                    book_id=x["book_id"],
                    title=x["title"],
                    authors=x["authors"],
                    score=x["score"],
                    reason=x["reason"],
                ) for x in items
            ])
        except Exception as exc:
            context.set_code(grpc.StatusCode.INTERNAL)
            context.set_details(str(exc))
            return ai_service_pb2.RecommendResponse()

    def GetModelStatus(self, request, context):
        status = self.recommender.status()
        return ai_service_pb2.ModelStatusResponse(
            ready=status["ready"],
            books_count=status["books_count"],
            interactions_count_total=status["interactions_count_total"],
            model_name=status["model_name"],
            error=status["error"] or "",
        )

def serve(host="0.0.0.0", port=9090):
    server = grpc.server(futures.ThreadPoolExecutor(max_workers=10))
    ai_service_pb2_grpc.add_AIRecommendationServiceServicer_to_server(
        AIRecommendationService(), server
    )
    server.add_insecure_port(f"{host}:{port}")
    server.start()
    print(f"RecoIA gRPC démarré sur {host}:{port}")
    server.wait_for_termination()

if __name__ == "__main__":
    serve()
