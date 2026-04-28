import math
from typing import Dict, List
from models.schemas import AssetPredictionRequest, AssetPredictionResponse

class AssetPredictionService:
    
    @staticmethod
    def predict(request: AssetPredictionRequest) -> AssetPredictionResponse:
        base_fault_probability = 0.05
        
        age_factor = request.age_years * 0.02
        
        maintenance_factor = 0
        if request.maintenance_count > 0:
            maintenance_factor = (request.fault_count / request.maintenance_count) * 0.3
        
        fault_count_factor = request.fault_count * 0.05
        
        fault_probability = base_fault_probability + age_factor + maintenance_factor + fault_count_factor
        fault_probability = min(0.95, max(0.01, fault_probability))
        
        avg_maintenance_interval = 365
        if request.maintenance_count > 0 and request.age_years > 0:
            avg_maintenance_interval = (request.age_years * 365) / request.maintenance_count
        
        next_maintenance_days = int(avg_maintenance_interval * (1 - fault_probability * 0.5))
        next_maintenance_days = max(7, min(365, next_maintenance_days))
        
        if fault_probability > 0.6:
            risk_level = "高风险"
        elif fault_probability > 0.3:
            risk_level = "中风险"
        else:
            risk_level = "低风险"
        
        suggestions = AssetPredictionService._generate_suggestions(
            fault_probability,
            request.age_years,
            request.fault_count,
            request.maintenance_count
        )
        
        return AssetPredictionResponse(
            asset_id=request.asset_id,
            predicted_fault_probability=round(fault_probability, 4),
            predicted_next_maintenance_days=next_maintenance_days,
            risk_level=risk_level,
            suggestions=suggestions
        )
    
    @staticmethod
    def _generate_suggestions(
        fault_probability: float,
        age_years: float,
        fault_count: int,
        maintenance_count: int
    ) -> List[str]:
        suggestions = []
        
        if fault_probability > 0.6:
            suggestions.append("建议立即安排预防性维护检查")
            suggestions.append("考虑更换关键部件或整机")
            suggestions.append("增加日常巡检频率")
        elif fault_probability > 0.3:
            suggestions.append("建议在近期安排预防性维护")
            suggestions.append("检查设备运行状态，记录异常情况")
            suggestions.append("准备常用备件")
        else:
            suggestions.append("设备状态良好，继续按计划维护")
            suggestions.append("建议保持当前维护频率")
        
        if age_years > 5:
            suggestions.append(f"设备已使用{age_years:.1f}年，建议评估设备剩余使用寿命")
        
        if fault_count > 5:
            suggestions.append(f"设备历史故障次数较多({fault_count}次)，建议分析故障原因")
        
        if maintenance_count == 0 and age_years > 1:
            suggestions.append("设备从未进行过维护，建议尽快安排首次全面检查")
        
        return suggestions
    
    @staticmethod
    def predict_batch(assets: List[Dict]) -> List[Dict]:
        results = []
        for asset in assets:
            try:
                request = AssetPredictionRequest(
                    asset_id=str(asset.get("asset_id", "")),
                    asset_name=str(asset.get("asset_name", "")),
                    purchase_date=str(asset.get("purchase_date", "")),
                    maintenance_count=int(asset.get("maintenance_count", 0)),
                    fault_count=int(asset.get("fault_count", 0)),
                    age_years=float(asset.get("age_years", 0))
                )
                prediction = AssetPredictionService.predict(request)
                results.append({
                    "asset_id": prediction.asset_id,
                    "asset_name": asset.get("asset_name", ""),
                    "predicted_fault_probability": prediction.predicted_fault_probability,
                    "predicted_next_maintenance_days": prediction.predicted_next_maintenance_days,
                    "risk_level": prediction.risk_level,
                    "suggestions": prediction.suggestions
                })
            except Exception as e:
                results.append({
                    "asset_id": asset.get("asset_id", ""),
                    "asset_name": asset.get("asset_name", ""),
                    "error": str(e)
                })
        return results
    
    @staticmethod
    def get_risk_distribution(assets: List[Dict]) -> Dict:
        predictions = AssetPredictionService.predict_batch(assets)
        
        distribution = {
            "high_risk": 0,
            "medium_risk": 0,
            "low_risk": 0,
            "total": len(predictions)
        }
        
        for pred in predictions:
            risk_level = pred.get("risk_level", "")
            if risk_level == "高风险":
                distribution["high_risk"] += 1
            elif risk_level == "中风险":
                distribution["medium_risk"] += 1
            elif risk_level == "低风险":
                distribution["low_risk"] += 1
        
        return distribution
