import os

# Milvus 连接信息从环境变量读取（真实地址不进 git）
# Git Bash: export MILVUS_HOST=your-host；PowerShell: $env:MILVUS_HOST="your-host"
MILVUS_HOST = os.environ.get("MILVUS_HOST", "localhost")
MILVUS_PORT = int(os.environ.get("MILVUS_PORT", "19530"))
MILVUS_COLLECTION = "question_cases"

EMBEDDING_MODEL = "BAAI/bge-m3"
EMBEDDING_DIM = 1024

SERVER_HOST = "0.0.0.0"
SERVER_PORT = 8000
