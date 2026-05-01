from __future__ import annotations

from datetime import date
from decimal import Decimal

from pydantic import BaseModel, Field


class Requester(BaseModel):
    employeeId: str | None = None
    fullName: str | None = None
    email: str


class MessagePayload(BaseModel):
    subject: str | None = None
    body: str


class AttachmentPayload(BaseModel):
    fileName: str
    mimeType: str
    base64: str


class LeaveBalanceItem(BaseModel):
    leaveType: str
    balanceDays: Decimal


class PolicyContext(BaseModel):
    leaveBalances: list[LeaveBalanceItem] = Field(default_factory=list)


class AgentAnalysisRequest(BaseModel):
    requestId: str
    requester: Requester
    message: MessagePayload
    attachments: list[AttachmentPayload] = Field(default_factory=list)
    policyContext: PolicyContext = Field(default_factory=PolicyContext)


class DocumentCheck(BaseModel):
    required: bool = False
    present: bool = False
    documentType: str | None = None
    valid: bool = False
    notes: str | None = None
    extractedSubjectName: str | None = None
    extractedDocumentDate: date | None = None


class Recommendation(BaseModel):
    status: str
    confidence: Decimal
    needsHumanReview: bool
    rationale: str


class AgentAnalysisResponse(BaseModel):
    leaveType: str
    reason: str
    requestedStartDate: date | None = None
    requestedEndDate: date | None = None
    requestedDays: Decimal
    requesterName: str | None = None
    documentCheck: DocumentCheck
    recommendation: Recommendation

