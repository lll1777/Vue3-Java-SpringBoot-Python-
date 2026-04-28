import jieba
import jieba.analyse
from typing import List, Dict
from models.schemas import KeywordExtractionRequest, KeywordExtractionResponse

STOP_WORDS = set([
    "的", "了", "是", "在", "我", "有", "和", "就",
    "不", "人", "都", "一", "一个", "上", "也", "很",
    "到", "说", "要", "去", "你", "会", "着", "没有",
    "看", "好", "自己", "这", "那", "她", "他", "它",
    "们", "这个", "那个", "什么", "怎么", "为什么", "哪",
    "谁", "多少", "几", "啊", "吧", "呢", "吗", "呀",
    "哦", "嗯", "哈", "啦", "呀", "哇", "了", "的话",
    "是不是", "有没有", "能不能", "可以", "可能", "应该",
    "必须", "一定", "需要", "想要", "希望", "请求", "帮忙",
    "请问", "您好", "你好", "谢谢", "麻烦", "请", "帮忙",
    "一下", "一下下", "有点", "比较", "非常", "特别", "很",
    "太", "真", "实在", "确实", "真的", "实在是", "好像",
    "似乎", "大概", "大约", "可能", "也许", "或者", "还是",
    "以及", "等等", "之类", "等等", "等", "的话", "来说",
    "对于", "关于", "至于", "由于", "因为", "所以", "因此",
    "但是", "可是", "然而", "不过", "只是", "而且", "并且",
    "或者", "还是", "要么", "不是", "就是", "与其", "不如",
    "虽然", "但是", "即使", "也", "无论", "都", "不管", "也",
    "只要", "就", "只有", "才", "除非", "否则", "如果", "就",
    "假如", "那么", "即使", "也", "纵然", "也", "纵使", "也",
    "尽管", "还是", "固然", "但是", "诚然", "不过", "固然",
    "可是", "的确", "诚然", "其实", "事实上", "实际上", "其实",
    "也就是说", "换句话说", "换言之", "即", "就是说", "亦即"
])

class KeywordExtractionService:
    
    @staticmethod
    def extract(request: KeywordExtractionRequest) -> KeywordExtractionResponse:
        text = request.text
        
        keywords = jieba.analyse.extract_tags(
            text,
            topK=10,
            withWeight=True,
            allowPOS=('n', 'nr', 'ns', 'nt', 'nz', 'v', 'vd', 'vn', 'a', 'ad', 'an')
        )
        
        filtered_keywords = []
        for word, weight in keywords:
            if word not in STOP_WORDS and len(word) > 1:
                filtered_keywords.append({
                    "keyword": word,
                    "weight": round(weight, 4),
                    "length": len(word)
                })
        
        if not filtered_keywords:
            words = jieba.lcut(text)
            word_freq = {}
            for word in words:
                if word not in STOP_WORDS and len(word) > 1:
                    word_freq[word] = word_freq.get(word, 0) + 1
            
            sorted_words = sorted(word_freq.items(), key=lambda x: x[1], reverse=True)
            filtered_keywords = [
                {"keyword": word, "weight": round(count / len(words), 4), "length": len(word)}
                for word, count in sorted_words[:10]
            ]
        
        return KeywordExtractionResponse(
            keywords=filtered_keywords
        )
    
    @staticmethod
    def extract_keywords_simple(text: str) -> List[str]:
        keywords = jieba.analyse.extract_tags(
            text,
            topK=5,
            withWeight=False,
            allowPOS=('n', 'nr', 'ns', 'v', 'a')
        )
        
        filtered = [kw for kw in keywords if kw not in STOP_WORDS and len(kw) > 1]
        
        if not filtered:
            words = jieba.lcut(text)
            filtered = [w for w in words if w not in STOP_WORDS and len(w) > 1]
        
        return filtered[:5]
    
    @staticmethod
    def analyze_fault_description(text: str) -> Dict:
        keywords = KeywordExtractionService.extract_keywords_simple(text)
        
        fault_indicators = {
            "urgent": ["紧急", "立刻", "马上", "现在", "急需", "救命", "危险", "严重", "漏水", "断电", "火灾"],
            "location": ["教室", "办公室", "宿舍", "食堂", "图书馆", "体育馆", "实验室", "走廊", "楼梯", "卫生间"],
            "equipment": ["电脑", "打印机", "投影仪", "空调", "电灯", "电梯", "马桶", "水龙头", "门锁", "窗户"]
        }
        
        analysis = {
            "keywords": keywords,
            "is_urgent": False,
            "location_hints": [],
            "equipment_hints": [],
            "severity": "normal"
        }
        
        for keyword in keywords:
            if keyword in fault_indicators["urgent"]:
                analysis["is_urgent"] = True
                analysis["severity"] = "high"
            
            if keyword in fault_indicators["location"]:
                analysis["location_hints"].append(keyword)
            
            if keyword in fault_indicators["equipment"]:
                analysis["equipment_hints"].append(keyword)
        
        urgent_words = [w for w in fault_indicators["urgent"] if w in text]
        if urgent_words:
            analysis["is_urgent"] = True
            analysis["severity"] = "high"
        
        return analysis
