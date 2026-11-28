"""
Quick test script for the vector search API.
Start the service first: python main.py
"""

import requests

URL = "http://localhost:8000/api/vector/search"

payload = {
    "subject": "数学",
    "query_text": "求函数f(x)=x^2+2x+1的导数，学生答案为2x+1，错误原因：计算粗心",
    "topics": ["导数", "求导法则"],
    "possible_errors": ["计算粗心"],
    "question_type": "计算",
    "top_k": 5,
}

print("Sending request ...")
resp = requests.post(URL, json=payload, timeout=30)
print(f"Status: {resp.status_code}")
print(f"Response: {resp.json()}")
