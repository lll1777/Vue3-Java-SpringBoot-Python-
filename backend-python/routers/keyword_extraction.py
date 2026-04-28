from fastapi import APIRouter, HTTPException
from models.schemas import KeywordExtractionRequest, KeywordExtractionResponse
from services.keyword_extraction_service import KeywordExtractionService
from typing import Dict

router = APIRouter()

@router.post("/extract", response_model=KeywordExtractionResponse)
async def extract_keywords(request: KeywordExtractionRequest):
    try:
        result = KeywordExtractionService.extract(request)
        return result
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"关键词提取失败: {str(e)}")

@router.post("/analyze")
async def analyze_description(text: str):
    try:
        analysis = KeywordExtractionService.analyze_fault_description(text)
        return analysis
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"分析失败: {str(e)}")

@router.get("/simple")
async def get_simple_keywords(text: str):
    try:
        keywords = KeywordExtractionService.extract_keywords_simple(text)
        return {"keywords": keywords}
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"提取失败: {str(e)}")
