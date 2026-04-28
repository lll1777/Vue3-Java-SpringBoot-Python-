from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from routers import fault_classification, keyword_extraction, asset_prediction

app = FastAPI(
    title="Campus Repair AI Service",
    description="AI services for campus repair management system",
    version="1.0.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(fault_classification.router, prefix="/api/fault", tags=["故障分类"])
app.include_router(keyword_extraction.router, prefix="/api/keyword", tags=["关键词提取"])
app.include_router(asset_prediction.router, prefix="/api/asset", tags=["资产预测"])

@app.get("/")
def root():
    return {"message": "Campus Repair AI Service is running"}

@app.get("/health")
def health_check():
    return {"status": "healthy"}
