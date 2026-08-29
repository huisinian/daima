# -*- coding: utf-8 -*-
"""
AI医疗微服务 - FastAPI
支持DeepSeek API对接 + Mock降级
"""
import os
import json
import httpx
from typing import Optional
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel

app = FastAPI(title="Medical AI Service", version="1.0.0")

# CORS配置：指定允许的源而非通配符
ALLOWED_ORIGINS = os.getenv("CORS_ALLOWED_ORIGINS",
    "http://localhost:8080,http://localhost:5173,http://localhost:5174").split(",")

app.add_middleware(
    CORSMiddleware,
    allow_origins=ALLOWED_ORIGINS,
    allow_credentials=True,
    allow_methods=["GET", "POST", "OPTIONS"],
    allow_headers=["Authorization", "Content-Type"],
    max_age=3600,
)

DEEPSEEK_API_KEY = os.getenv("DEEPSEEK_API_KEY", "")
DEEPSEEK_BASE_URL = os.getenv("DEEPSEEK_BASE_URL", "https://api.deepseek.com").rstrip("/") + "/v1"
MOCK_MODE = os.getenv("MOCK_MODE", "true").lower() == "true"


class QARequest(BaseModel):
    question: str


class SummaryRequest(BaseModel):
    content: str


class RecommendRequest(BaseModel):
    hospitals: list
    category: str
    latitude: float
    longitude: float


async def call_deepseek(messages: list, max_tokens: int = 1024) -> str:
    """调用DeepSeek API"""
    if MOCK_MODE or not DEEPSEEK_API_KEY:
        return ""

    async with httpx.AsyncClient(timeout=30.0) as client:
        resp = await client.post(
            f"{DEEPSEEK_BASE_URL}/chat/completions",
            headers={
                "Authorization": f"Bearer {DEEPSEEK_API_KEY}",
                "Content-Type": "application/json",
            },
            json={
                "model": "deepseek-chat",
                "messages": messages,
                "max_tokens": max_tokens,
                "temperature": 0.7,
            },
        )
        if resp.status_code == 200:
            data = resp.json()
            return data["choices"][0]["message"]["content"]
        raise HTTPException(status_code=502, detail="AI服务调用失败")


@app.post("/api/qa")
async def medical_qa(req: QARequest):
    """医疗智能问答"""
    answer = await call_deepseek([
        {"role": "system", "content": "你是一位专业的医疗助手，请用中文简洁回答医疗相关问题。如不确定请说明。"},
        {"role": "user", "content": req.question},
    ])

    if not answer:
        q = req.question
        if "高血压" in q:
            answer = "高血压注意事项:\n1. 低盐饮食(<6g/日)\n2. 规律服药\n3. 定期监测血压\n4. 适量运动\n5. 戒烟限酒"
        elif "糖尿病" in q:
            answer = "糖尿病管理建议:\n1. 控制碳水摄入\n2. 定时监测血糖\n3. 遵医嘱用药\n4. 适量运动\n5. 定期复查糖化血红蛋白"
        else:
            answer = "关于「" + q + "」的建议:\n请咨询专科医生获取个性化医疗建议。保持良好生活习惯，定期体检。"

    return {"question": req.question, "answer": answer, "mock": MOCK_MODE}


@app.post("/api/summary")
async def generate_summary(req: SummaryRequest):
    """生成转诊摘要"""
    summary = await call_deepseek([
        {"role": "system", "content": "你是一位医疗文书专家，请根据病历内容生成简洁的转诊摘要(200字以内)。"},
        {"role": "user", "content": f"请根据以下病历生成转诊摘要:\n{req.content}"},
    ], max_tokens=512)

    if not summary:
        brief = req.content[:200] + "..." if len(req.content) > 200 else req.content
        summary = f"【转诊摘要】经初步评估，患者病情需转至专科医院进一步诊治。关键信息: {brief}"

    return {"summary": summary, "mock": MOCK_MODE}


@app.post("/api/recommend")
async def recommend_hospitals(req: RecommendRequest):
    """
    紧急转诊医院推荐 - R-NSGA-III简化版
    降级为加权评分法
    """
    hospitals = req.hospitals

    for h in hospitals:
        score = 0.0

        # 专科匹配度 0.3
        specs = h.get("specialties", "")
        if isinstance(specs, str):
            try:
                specs = json.loads(specs)
            except json.JSONDecodeError:
                specs = [specs]
        if isinstance(specs, list) and req.category in specs:
            score += 30

        # 候诊人数 0.2 (越少越好)
        waiting = h.get("waitingCount", 50)
        if isinstance(waiting, (int, float)):
            score += max(0, 20 - waiting * 0.1)

        # 治愈率 0.3
        cure = h.get("cureRate", 0)
        if isinstance(cure, (int, float)):
            score += cure * 30

        # 距离 0.2 (越近越好)
        hl = h.get("latitude", 0)
        ho = h.get("longitude", 0)
        if isinstance(hl, (int, float)) and isinstance(ho, (int, float)):
            dist = ((float(hl) - req.latitude) ** 2 + (float(ho) - req.longitude) ** 2) ** 0.5 * 111000
            score += max(0, 20 - dist / 500)

        h["score"] = round(score, 2)

    hospitals.sort(key=lambda x: x.get("score", 0), reverse=True)
    return {"recommendations": hospitals[:3], "algorithm": "weighted_scoring"}


@app.get("/api/health")
async def health():
    return {"status": "ok", "mock": MOCK_MODE}


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
