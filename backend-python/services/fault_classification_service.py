import re
from typing import List, Dict
from models.schemas import FaultClassificationRequest, FaultClassificationResponse

FAULT_CATEGORIES = [
    {
        "code": "ELEC",
        "name": "电气设备故障",
        "keywords": ["电", "灯", "插座", "开关", "电路", "电线", "跳闸", "断电", "短路", "插座", "插头", "灯不亮", "没电", "电压", "电流", "电表", "变压器", "发电机", "UPS"],
        "priority": 1
    },
    {
        "code": "PLUMB",
        "name": "水暖设备故障",
        "keywords": ["水", "水管", "漏水", "水龙头", "马桶", "下水道", "堵塞", "漏水", "阀门", "管道", "水箱", "水泵", "热水器", "暖气", "空调", "漏水", "滴水"],
        "priority": 1
    },
    {
        "code": "IT",
        "name": "IT设备故障",
        "keywords": ["电脑", "网络", "打印机", "投影仪", "音响", "麦克风", "显示器", "键盘", "鼠标", "系统", "软件", "病毒", "wifi", "WiFi", "网络", "路由器", "交换机", "服务器", "数据库", "摄像头", "监控"],
        "priority": 2
    },
    {
        "code": "FURNITURE",
        "name": "家具设备故障",
        "keywords": ["桌椅", "柜子", "门", "锁", "窗户", "玻璃", "地板", "墙面", "天花板", "家具", "椅子", "桌子", "床", "柜子", "抽屉", "把手", "合页"],
        "priority": 3
    },
    {
        "code": "HVAC",
        "name": "空调通风故障",
        "keywords": ["空调", "制冷", "制热", "风扇", "通风", "空调", "冷气", "暖气", "新风", "空调", "不制冷", "不制热", "噪音", "漏水", "过滤网"],
        "priority": 2
    },
    {
        "code": "LIFT",
        "name": "电梯故障",
        "keywords": ["电梯", "扶梯", "升降", "被困", "电梯", "电梯", "按钮", "门", "故障", "停运"],
        "priority": 0
    },
    {
        "code": "FIRE",
        "name": "消防设备故障",
        "keywords": ["消防", "灭火器", "烟感", "喷淋", "消防", "报警", "消防栓", "逃生"],
        "priority": 0
    },
    {
        "code": "OTHER",
        "name": "其他故障",
        "keywords": [],
        "priority": 99
    }
]

class FaultClassificationService:
    
    @staticmethod
    def classify(request: FaultClassificationRequest) -> FaultClassificationResponse:
        text = f"{request.title} {request.description or ''}".lower()
        
        category_scores = {}
        for category in FAULT_CATEGORIES:
            score = 0
            for keyword in category["keywords"]:
                if keyword.lower() in text:
                    score += 1
            
            if score > 0:
                category_scores[category["code"]] = {
                    "score": score,
                    "category": category
                }
        
        if not category_scores:
            return FaultClassificationResponse(
                category="其他故障",
                confidence=0.5,
                suggested_categories=[
                    {"category": "其他故障", "confidence": 0.5}
                ]
            )
        
        sorted_categories = sorted(
            category_scores.values(),
            key=lambda x: (x["score"], -x["category"]["priority"]),
            reverse=True
        )
        
        total_score = sum(item["score"] for item in sorted_categories)
        
        primary = sorted_categories[0]
        primary_confidence = primary["score"] / total_score if total_score > 0 else 0.5
        
        suggested_categories = []
        for item in sorted_categories[:3]:
            confidence = item["score"] / total_score if total_score > 0 else 0.3
            suggested_categories.append({
                "category": item["category"]["name"],
                "confidence": round(confidence, 2)
            })
        
        return FaultClassificationResponse(
            category=primary["category"]["name"],
            confidence=round(primary_confidence, 2),
            suggested_categories=suggested_categories
        )
    
    @staticmethod
    def get_all_categories() -> List[Dict]:
        return [
            {
                "code": cat["code"],
                "name": cat["name"],
                "keywords": cat["keywords"]
            }
            for cat in FAULT_CATEGORIES
            if cat["code"] != "OTHER"
        ]
