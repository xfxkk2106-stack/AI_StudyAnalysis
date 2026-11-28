# Vector Search API Service

BGE-M3 embedding + Milvus vector database service for question case retrieval.

## Setup

```bash
pip install -r requirements.txt
```

## Initialize Milvus Collection

```bash
python init_milvus.py
```

## Start Service

```bash
python main.py
```

Service runs at `http://localhost:8000`.

## API

### POST /api/vector/search

```json
{
  "subject": "数学",
  "query_text": "题目+学生答案+错因",
  "topics": ["导数", "积分"],
  "possible_errors": ["计算粗心"],
  "question_type": "计算",
  "top_k": 5
}
```

### GET /api/vector/health

Health check endpoint.
