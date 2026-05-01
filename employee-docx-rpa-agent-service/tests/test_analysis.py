from decimal import Decimal

from app.models.contracts import AgentAnalysisRequest, MessagePayload, PolicyContext, Requester
from app.services.analysis import LeaveAnalyzer


def test_recommends_document_for_sick_leave_without_attachment() -> None:
    analyzer = LeaveAnalyzer()
    request = AgentAnalysisRequest(
        requestId="LR-TEST",
        requester=Requester(fullName="Jane Smith", email="jane@example.com"),
        message=MessagePayload(
            subject="Sick leave request",
            body="I need 3 days sick leave from 2026-05-04 to 2026-05-06 because my doctor advised bed rest.",
        ),
        attachments=[],
        policyContext=PolicyContext(leaveBalances=[]),
    )

    response = analyzer.analyze(request)
    assert response.leaveType == "sick"
    assert response.requestedDays == Decimal("3")
    assert response.recommendation.status == "REQUEST_DOCUMENT"
