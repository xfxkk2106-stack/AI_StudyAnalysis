"""
Initialize Milvus collection for question cases.
Run this once before starting the service.

Usage: python init_milvus.py
"""

from pymilvus import connections, Collection, CollectionSchema, FieldSchema, DataType, utility
from config import MILVUS_HOST, MILVUS_PORT, MILVUS_COLLECTION, EMBEDDING_DIM


def create_collection():
    connections.connect(alias="default", host=MILVUS_HOST, port=MILVUS_PORT)

    # Drop if exists to ensure clean state
    if utility.has_collection(MILVUS_COLLECTION):
        print(f"Collection '{MILVUS_COLLECTION}' already exists. Dropping it.")
        utility.drop_collection(MILVUS_COLLECTION)

    fields = [
        FieldSchema(name="id", dtype=DataType.VARCHAR, is_primary=True, max_length=64),
        FieldSchema(name="document", dtype=DataType.VARCHAR, max_length=8192),
        FieldSchema(name="vector", dtype=DataType.FLOAT_VECTOR, dim=EMBEDDING_DIM),
        FieldSchema(name="subject", dtype=DataType.VARCHAR, max_length=32),
        FieldSchema(name="topics", dtype=DataType.ARRAY, element_type=DataType.VARCHAR, max_length=64, max_capacity=20),
        FieldSchema(name="question_type", dtype=DataType.VARCHAR, max_length=32),
        FieldSchema(name="difficulty", dtype=DataType.VARCHAR, max_length=16),
        FieldSchema(name="possible_errors", dtype=DataType.ARRAY, element_type=DataType.VARCHAR, max_length=128, max_capacity=20),
        FieldSchema(name="source", dtype=DataType.VARCHAR, max_length=128),
        FieldSchema(name="created_at", dtype=DataType.VARCHAR, max_length=32),
    ]

    schema = CollectionSchema(fields=fields, description="Question case bank for vector search")
    collection = Collection(name=MILVUS_COLLECTION, schema=schema)

    # Create HNSW index for vector field (semantic search)
    vector_index = {
        "metric_type": "COSINE",
        "index_type": "HNSW",
        "params": {"M": 16, "efConstruction": 200},
    }
    collection.create_index(field_name="vector", index_params=vector_index)

    # Create TRIE index for subject field (filtering)
    collection.create_index(field_name="subject", index_params={"index_type": "TRIE"})

    print(f"Collection '{MILVUS_COLLECTION}' created successfully.")
    print(f"  Embedding dim: {EMBEDDING_DIM}")
    print(f"  Schema fields: {[f.name for f in collection.schema.fields]}")
    print(f"  Indexes:")
    for idx in collection.indexes:
        print(f"    - field={idx.field_name}, type={idx.params.get('index_type', 'N/A')}, metric={idx.params.get('metric_type', 'N/A')}")

    print("Done. Collection is ready for use.")
    connections.disconnect("default")


if __name__ == "__main__":
    create_collection()
