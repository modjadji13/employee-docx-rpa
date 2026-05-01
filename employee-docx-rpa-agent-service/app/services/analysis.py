from __future__ import annotations

import re
from datetime import date, datetime, timedelta
from decimal import Decimal

from dateutil import parser as date_parser

from app.models.contracts import (
    AgentAnalysisRequest,
    AgentAnalysisResponse,
    DocumentCheck,
    Recommendation,
)


class LeaveAnalyzer:
    def analyze(self, request: AgentAnalysisRequest) -> AgentAnalysisResponse:
        text = f"{request.message.subject or ''}\n{request.message.body}".strip()
        leave_type = self._detect_leave_type(text)
        requested_start, requested_end = self._extract_dates(text)
        requested_days = self._extract_days(text, requested_start, requested_end)
        reason = self._extract_reason(text, leave_type)
        requester_name = request.requester.fullName or self._extract_name(text)

        document_check = self._review_documents(
            request=request,
            leave_type=leave_type,
            requested_days=requested_days,
            requested_start=requested_start,
        )
        recommendation = self._recommend(
            request=request,
            leave_type=leave_type,
            requested_days=requested_days,
            document_check=document_check,
        )

        return AgentAnalysisResponse(
            leaveType=leave_type,
            reason=reason,
            requestedStartDate=requested_start,
            requestedEndDate=requested_end,
            requestedDays=requested_days,
            requesterName=requester_name,
            documentCheck=document_check,
            recommendation=recommendation,
        )

    def _detect_leave_type(self, text: str) -> str:
        lowered = text.lower()
        if any(term in lowered for term in ("sick", "doctor", "medical", "flu", "bed rest")):
            return "sick"
        if any(term in lowered for term in ("funeral", "death", "bereavement", "family emergency")):
            return "family"
        if "annual" in lowered or "vacation" in lowered or "holiday" in lowered:
            return "annual"
        return "other"

    def _extract_dates(self, text: str) -> tuple[date | None, date | None]:
        iso_dates = re.findall(r"\b\d{4}-\d{2}-\d{2}\b", text)
        if len(iso_dates) >= 2:
            return date.fromisoformat(iso_dates[0]), date.fromisoformat(iso_dates[1])
        if len(iso_dates) == 1:
            single = date.fromisoformat(iso_dates[0])
            return single, single

        lowered = text.lower()
        today = date.today()
        if "tomorrow" in lowered:
            start = today + timedelta(days=1)
            return start, start
        if "next week" in lowered:
            start = today + timedelta(days=7)
            end = start + timedelta(days=2)
            return start, end

        phrase_match = re.search(r"from ([a-z0-9 ,]+?) to ([a-z0-9 ,]+?)(?:\.|,|$)", lowered)
        if phrase_match:
            try:
                start = date_parser.parse(phrase_match.group(1), fuzzy=True, default=datetime.combine(today, datetime.min.time())).date()
                end = date_parser.parse(phrase_match.group(2), fuzzy=True, default=datetime.combine(today, datetime.min.time())).date()
                return start, end
            except (ValueError, OverflowError):
                return None, None
        return None, None

    def _extract_days(self, text: str, requested_start: date | None, requested_end: date | None) -> Decimal:
        days_match = re.search(r"(\d+)\s+(day|days)", text.lower())
        if days_match:
            return Decimal(days_match.group(1))
        if requested_start and requested_end:
            return Decimal((requested_end - requested_start).days + 1)
        return Decimal("1")

    def _extract_reason(self, text: str, leave_type: str) -> str:
        lowered = text.lower()
        if leave_type == "sick":
            if "flu" in lowered:
                return "flu symptoms"
            if "doctor" in lowered:
                return "doctor advised rest"
            return "medical leave"
        if leave_type == "family":
            if "funeral" in lowered:
                return "family funeral"
            if "death" in lowered:
                return "death in family"
            return "family responsibility"
        if leave_type == "annual":
            return "annual leave"
        return "general leave request"

    def _extract_name(self, text: str) -> str | None:
        match = re.search(r"(?:i am|this is)\s+([A-Z][a-z]+(?:\s+[A-Z][a-z]+)*)", text)
        return match.group(1) if match else None

    def _review_documents(
        self,
        request: AgentAnalysisRequest,
        leave_type: str,
        requested_days: Decimal,
        requested_start: date | None,
    ) -> DocumentCheck:
        required = (leave_type == "sick" and requested_days > Decimal("2")) or leave_type == "family"
        attachments = request.attachments
        if not attachments:
            return DocumentCheck(
                required=required,
                present=False,
                valid=not required,
                notes="No supporting document attached." if required else "No document needed for this request.",
            )

        attachment = attachments[0]
        file_name = attachment.fileName.lower()

        if leave_type == "sick":
            valid = "sick" in file_name or "doctor" in file_name or attachment.mimeType in {"application/pdf", "image/jpeg", "image/png"}
            return DocumentCheck(
                required=required,
                present=True,
                documentType="sick_note",
                valid=valid,
                notes="Attachment appears consistent with a medical note." if valid else "Attachment does not clearly look like a medical note.",
                extractedSubjectName=request.requester.fullName,
                extractedDocumentDate=requested_start,
            )

        if leave_type == "family":
            valid = "death" in file_name or "funeral" in file_name or "certificate" in file_name
            return DocumentCheck(
                required=required,
                present=True,
                documentType="death_certificate",
                valid=valid,
                notes="Attachment appears consistent with a family responsibility document." if valid else "Attachment does not clearly support family leave.",
                extractedSubjectName=request.requester.fullName,
                extractedDocumentDate=requested_start,
            )

        return DocumentCheck(
            required=required,
            present=True,
            documentType="other",
            valid=True,
            notes="Attachment received.",
            extractedSubjectName=request.requester.fullName,
            extractedDocumentDate=requested_start,
        )

    def _recommend(
        self,
        request: AgentAnalysisRequest,
        leave_type: str,
        requested_days: Decimal,
        document_check: DocumentCheck,
    ) -> Recommendation:
        balances = {item.leaveType.lower(): item.balanceDays for item in request.policyContext.leaveBalances}
        balance = balances.get(leave_type, Decimal("999"))

        if document_check.required and not document_check.present:
            return Recommendation(
                status="REQUEST_DOCUMENT",
                confidence=Decimal("0.87"),
                needsHumanReview=False,
                rationale="A supporting document is required before the request can be approved.",
            )

        if document_check.present and not document_check.valid:
            return Recommendation(
                status="FLAG_FOR_REVIEW",
                confidence=Decimal("0.79"),
                needsHumanReview=True,
                rationale="The attached document does not clearly support the request.",
            )

        if leave_type == "annual" and requested_days > balance:
            return Recommendation(
                status="REJECT",
                confidence=Decimal("0.91"),
                needsHumanReview=False,
                rationale="The request exceeds the current annual leave balance.",
            )

        return Recommendation(
            status="APPROVE",
            confidence=Decimal("0.82"),
            needsHumanReview=False,
            rationale="The request structure and supporting evidence appear consistent.",
        )

