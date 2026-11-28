"""
Vector Search API Service
Receives query via HTTP, embeds with BGE-M3, searches Milvus, returns top_k results.
"""

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field
from typing import List, Optional
from contextlib import asynccontextmanager
from pymilvus import connections, Collection, utility
import numpy as np
import logging
import time

from config import (
    MILVUS_HOST, MILVUS_PORT, MILVUS_COLLECTION,
    EMBEDDING_MODEL, EMBEDDING_DIM,
    SERVER_HOST, SERVER_PORT,
)

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

# --- Globals ---
embed_model = None
milvus_collection = None
_collection_loaded = False


# --- Lifespan ---
@asynccontextmanager
async def lifespan(app: FastAPI):
    global embed_model, milvus_collection, _collection_loaded

    logger.info("Importing sentence_transformers ...")
    from sentence_transformers import SentenceTransformer

    logger.info(f"Loading BGE-M3 model ({EMBEDDING_MODEL}) ...")
    embed_model = SentenceTransformer(EMBEDDING_MODEL)
    logger.info("BGE-M3 model loaded.")

    logger.info(f"Connecting to Milvus {MILVUS_HOST}:{MILVUS_PORT} ...")
    connections.connect(alias="default", host=MILVUS_HOST, port=MILVUS_PORT)

    if not utility.has_collection(MILVUS_COLLECTION):
        logger.warning(f"Collection '{MILVUS_COLLECTION}' does not exist. Run init_milvus.py first.")
    else:
        milvus_collection = Collection(MILVUS_COLLECTION)
        for idx in milvus_collection.indexes:
            logger.info(f"  Index: field={idx.field_name}, type={idx.params.get('index_type', 'N/A')}, metric={idx.params.get('metric_type', 'N/A')}")
        milvus_collection.flush()
        num_entities = milvus_collection.num_entities
        logger.info(f"Collection '{MILVUS_COLLECTION}' has {num_entities} entities.")
        if num_entities > 0:
            logger.info("Loading collection into memory ...")
            milvus_collection.load()
            _collection_loaded = True
            logger.info(f"Collection '{MILVUS_COLLECTION}' loaded.")
        else:
            logger.info("Collection is empty, skipping load(). Will load on first insert.")

    yield

    if milvus_collection:
        milvus_collection.release()
    connections.disconnect("default")
    logger.info("Shutdown complete.")


app = FastAPI(title="Vector Search API", lifespan=lifespan)


# --- Models ---
class SearchRequest(BaseModel):
    subject: str = Field(..., description="学科")
    query_text: str = Field(..., description="题目+学生答案+错因")
    topics: List[str] = Field(default_factory=list, description="知识点数组")
    possible_errors: List[str] = Field(default_factory=list, description="错因标签")
    question_type: Optional[str] = Field(None, description="题目类型")
    top_k: int = Field(default=5, ge=1, le=50, description="返回数量")


class SearchResult(BaseModel):
    id: str
    document: str
    subject: str
    topics: List[str]
    question_type: str
    difficulty: str
    possible_errors: List[str]
    source: str
    created_at: str
    score: float


class SearchResponse(BaseModel):
    code: int = 200
    message: str = "success"
    data: List[SearchResult] = []
    cost_ms: float = 0


class InsertRequest(BaseModel):
    id: Optional[str] = Field(None, description="案例ID（可选，不传则自动生成UUID）")
    document: str = Field(..., description="用于embedding的语义文本")
    subject: str = Field(..., description="学科")
    topics: List[str] = Field(default_factory=list, description="知识点数组")
    question_type: str = Field(..., description="题型")
    difficulty: str = Field(..., description="难度: easy/medium/hard")
    possible_errors: List[str] = Field(default_factory=list, description="错因标签")


class InsertResponse(BaseModel):
    code: int = 200
    message: str = "success"
    id: str = ""


# --- Embedding ---
def embed_text(text: str) -> List[float]:
    """Encode text to vector using SentenceTransformer."""
    vec = embed_model.encode(text)
    if isinstance(vec, np.ndarray):
        vec = vec.tolist()
    return vec


# --- Filter expression builder ---
def build_filter_expr(subject: str, topics: List[str], possible_errors: List[str], question_type: Optional[str]) -> str:
    parts = [f'subject == "{subject}"']

    if topics:
        topic_clauses = [f'"{t}" in topics' for t in topics]
        parts.append(f'({" or ".join(topic_clauses)})')

    if possible_errors:
        err_clauses = [f'"{e}" in possible_errors' for e in possible_errors]
        parts.append(f'({" or ".join(err_clauses)})')

    if question_type:
        parts.append(f'question_type == "{question_type}"')

    return " and ".join(parts)


def try_search(vector: List[float], expr: str, top_k: int, output_fields: list) -> list:
    try:
        results = milvus_collection.search(
            data=[vector],
            anns_field="vector",
            param={"metric_type": "COSINE", "params": {"ef": 64}},
            limit=top_k,
            expr=expr,
            output_fields=output_fields,
        )
        return results[0]
    except Exception as e:
        logger.warning(f"Search failed with expr '{expr}': {e}")
        return []


OUTPUT_FIELDS = [
    "id", "document", "subject", "topics", "question_type",
    "difficulty", "possible_errors", "source", "created_at",
]


def search_with_fallback(vector: List[float], subject: str, topics: List[str],
                         possible_errors: List[str], question_type: Optional[str], top_k: int) -> List[dict]:
    filter_combos = [
        (topics, possible_errors, question_type),
        (topics, possible_errors, None),
        (topics, [], None),
        ([], [], None),
    ]

    for t, e, q in filter_combos:
        expr = build_filter_expr(subject, t, e, q)
        hits = try_search(vector, expr, top_k, OUTPUT_FIELDS)
        if hits:
            logger.info(f"Found {len(hits)} results with filter: {expr}")
            return [
                {
                    "id": str(hit.entity.get("id", "")),
                    "document": hit.entity.get("document", ""),
                    "subject": hit.entity.get("subject", ""),
                    "topics": hit.entity.get("topics", []),
                    "question_type": hit.entity.get("question_type", ""),
                    "difficulty": hit.entity.get("difficulty", ""),
                    "possible_errors": hit.entity.get("possible_errors", []),
                    "source": hit.entity.get("source", ""),
                    "created_at": str(hit.entity.get("created_at", "")),
                    "score": round(hit.score, 4),
                }
                for hit in hits
            ]

    logger.warning("No results found with any filter combination.")
    return []


def ensure_loaded():
    """Ensure collection is loaded into memory before search."""
    global _collection_loaded
    if milvus_collection is None:
        raise HTTPException(status_code=503, detail="Milvus collection not available")
    if not _collection_loaded:
        milvus_collection.flush()
        if milvus_collection.num_entities > 0:
            logger.info("Lazy-loading collection into memory ...")
            milvus_collection.load()
            _collection_loaded = True
        else:
            raise HTTPException(status_code=503, detail="Collection is empty, no data to search")


# --- Routes ---
@app.post("/api/vector/search", response_model=SearchResponse)
async def search(req: SearchRequest):
    ensure_loaded()

    start = time.time()

    vector = embed_text(req.query_text)
    results = search_with_fallback(
        vector=vector,
        subject=req.subject,
        topics=req.topics,
        possible_errors=req.possible_errors,
        question_type=req.question_type,
        top_k=req.top_k,
    )

    cost_ms = round((time.time() - start) * 1000, 2)
    logger.info(f"Search completed: {len(results)} results in {cost_ms}ms")

    return SearchResponse(data=[SearchResult(**r) for r in results], cost_ms=cost_ms)


@app.get("/api/vector/health")
async def health():
    return {
        "status": "ok",
        "model_loaded": embed_model is not None,
        "milvus_connected": milvus_collection is not None,
    }


@app.post("/api/vector/insert", response_model=InsertResponse)
async def insert_case(req: InsertRequest):
    global _collection_loaded
    if milvus_collection is None:
        raise HTTPException(status_code=503, detail="Milvus collection not available")

    try:
        import uuid
        from datetime import datetime

        case_id = req.id if req.id else str(uuid.uuid4())
        vector = embed_text(req.document)
        now = datetime.now().strftime("%Y-%m-%d %H:%M:%S")

        entities = [
            [case_id],
            [req.document],
            [vector],
            [req.subject],
            [req.topics],
            [req.question_type],
            [req.difficulty],
            [req.possible_errors],
            ["管理员录入"],
            [now],
        ]

        milvus_collection.insert(entities)
        milvus_collection.flush()

        # Mark as needing reload
        _collection_loaded = False

        logger.info(f"Inserted case {case_id}: subject={req.subject}")
        return InsertResponse(id=case_id)

    except Exception as e:
        logger.error(f"Insert failed: {e}")
        raise HTTPException(status_code=500, detail=f"Insert failed: {str(e)}")


@app.delete("/api/vector/delete/{case_id}")
async def delete_case(case_id: str):
    global _collection_loaded
    if milvus_collection is None:
        raise HTTPException(status_code=503, detail="Milvus collection not available")

    try:
        expr = f'id == "{case_id}"'
        milvus_collection.delete(expr)
        milvus_collection.flush()
        _collection_loaded = False
        logger.info(f"Deleted case {case_id}")
        return {"code": 200, "message": "success"}
    except Exception as e:
        logger.error(f"Delete failed: {e}")
        raise HTTPException(status_code=500, detail=f"Delete failed: {str(e)}")


class ListResponse(BaseModel):
    code: int = 200
    message: str = "success"
    data: list = []
    total: int = 0


@app.get("/api/vector/list", response_model=ListResponse)
async def list_cases(
    page: int = 1,
    page_size: int = 20,
    subject: Optional[str] = None,
    difficulty: Optional[str] = None,
    question_type: Optional[str] = None,
):
    if milvus_collection is None:
        raise HTTPException(status_code=503, detail="Milvus collection not available")

    try:
        milvus_collection.flush()
        if milvus_collection.num_entities == 0:
            return ListResponse(data=[], total=0)

        # Build filter expression
        parts = []
        if subject:
            parts.append(f'subject == "{subject}"')
        if difficulty:
            parts.append(f'difficulty == "{difficulty}"')
        if question_type:
            parts.append(f'question_type == "{question_type}"')
        expr = " and ".join(parts) if parts else None

        # Query with pagination
        offset = (page - 1) * page_size
        results = milvus_collection.query(
            expr=expr if expr else "id != \"\"",
            output_fields=OUTPUT_FIELDS,
            limit=page_size,
            offset=offset,
        )

        # Get total count
        count_expr = expr if expr else "id != \"\""
        count_results = milvus_collection.query(
            expr=count_expr,
            output_fields=["id"],
        )
        total = len(count_results)

        data = [
            {
                "id": str(r.get("id", "")),
                "document": r.get("document", ""),
                "subject": r.get("subject", ""),
                "topics": r.get("topics", []),
                "question_type": r.get("question_type", ""),
                "difficulty": r.get("difficulty", ""),
                "possible_errors": r.get("possible_errors", []),
                "source": r.get("source", ""),
                "created_at": str(r.get("created_at", "")),
            }
            for r in results
        ]

        return ListResponse(data=data, total=total)
    except Exception as e:
        logger.error(f"List failed: {e}")
        raise HTTPException(status_code=500, detail=f"List failed: {str(e)}")


if __name__ == "__main__":
    import uvicorn
    print(f"Starting server on {SERVER_HOST}:{SERVER_PORT} ...", flush=True)
    uvicorn.run("main:app", host=SERVER_HOST, port=SERVER_PORT, reload=False, log_level="info")
