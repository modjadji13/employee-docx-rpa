from fastapi import FastAPI

from app.models.contracts import AgentAnalysisRequest, AgentAnalysisResponse
from app.services.analysis import LeaveAnalyzer

app = FastAPI(title="Employee Docx RPA Agent Service", version="1.0.0")
analyzer = LeaveAnalyzer()


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/internal/agent/leave-analysis", response_model=AgentAnalysisResponse)
def analyze_leave_request(request: AgentAnalysisRequest) -> AgentAnalysisResponse:
    return analyzer.analyze(request)
