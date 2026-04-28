from fastapi import APIRouter, HTTPException
from models.schemas import AssetPredictionRequest, AssetPredictionResponse
from services.asset_prediction_service import AssetPredictionService
from typing import List, Dict

router = APIRouter()

@router.post("/predict", response_model=AssetPredictionResponse)
async def predict_asset(request: AssetPredictionRequest):
    try:
        result = AssetPredictionService.predict(request)
        return result
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"预测失败: {str(e)}")

@router.post("/predict-batch")
async def predict_batch(assets: List[Dict]):
    try:
        results = AssetPredictionService.predict_batch(assets)
        return {"predictions": results}
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"批量预测失败: {str(e)}")

@router.post("/risk-distribution")
async def get_risk_distribution(assets: List[Dict]):
    try:
        distribution = AssetPredictionService.get_risk_distribution(assets)
        return distribution
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"获取风险分布失败: {str(e)}")

@router.get("/health")
async def health_check():
    return {"status": "healthy", "service": "asset_prediction"}
