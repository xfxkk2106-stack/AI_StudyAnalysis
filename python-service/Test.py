from pymilvus import *
from config import MILVUS_HOST, MILVUS_PORT

connections.connect(
    alias="default",
    host=MILVUS_HOST,
    port=str(MILVUS_PORT)
)

c = Collection("question_cases")
print(c.num_entities)
# c.load(timeout=30)

print("loaded")