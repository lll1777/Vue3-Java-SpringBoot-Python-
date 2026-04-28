from pydantic import BaseModel
from typing import List, Optional

class FaultClassificationRequest(BaseModel):
    title: str
    description: Optional[str] = None

class FaultClassificationResponse(BaseModel):
    category: str
    confidence: float
    suggested_categories: List[dict]

class KeywordExtractionRequest(BaseModel):
    text: str

class KeywordExtractionResponse(BaseModel):
    keywords: List[dict]

class AssetPredictionRequest(BaseModel):
    asset_id: str
    asset_name: str
    purchase_date: str
    maintenance_count: int
    fault_count: int
    age_years: float

class AssetPredictionResponse(BaseModel):
    asset_id: str
    predicted_fault_probability: float
    predicted_next_maintenance_days: int
    risk_level: str
    suggestions: List[str]
