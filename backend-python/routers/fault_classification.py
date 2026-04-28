from fastapi import APIRouter, HTTPException
from models.schemas import FaultClassificationRequest, FaultClassificationResponse
from services.fault_classification_service import FaultClassificationService
from typing import List, Dict

router = APIRouter()

@router.post("/classify", response_model=FaultClassificationResponse)
async def classify_fault(request: FaultClassificationRequest):
    try:
        result = FaultClassificationService.classify(request)
        return result
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"分类失败: {str(e)}")

@router.get("/categories", response_model=List[Dict])
async def get_categories():
    try:
        categories = FaultClassificationService.get_all_categories()
        return categories
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"获取分类失败: {str(e)}")

@router.post("/recommend")
async def recommend_categories(title: str, description: str = None):
    try:
        request = FaultClassificationRequest(title=title, description=description)
        result = FaultClassificationService.classify(request)
        return {
            "primary_category": result.category,
            "confidence": result.confidence,
            "suggestions": result.suggested_categories
        }
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"推荐失败: {str(e)}")
