import { useEffect, useState } from "react";

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

const samplePayload = {
  senderEmail: "jane.smith@example.com",
  senderName: "Jane Smith",
  subject: "Sick leave request",
  body: "I need 3 days sick leave from 2026-05-04 to 2026-05-06. Doctor advised bed rest.",
  attachments: [
    {
      fileName: "sick-note.pdf",
      mimeType: "application/pdf",
      base64: "c2FtcGxl",
    },
  ],
};

const statusClass = {
  RECEIVED: "steel",
  ANALYZING: "amber",
  AWAITING_DOCUMENT: "amber",
  FLAGGED_FOR_REVIEW: "rose",
  APPROVED: "green",
  REJECTED: "rose",
  REPLIED: "steel",
};

export default function App() {
  const [requests, setRequests] = useState([]);
  const [selected, setSelected] = useState(null);
  const [payload, setPayload] = useState(JSON.stringify(samplePayload, null, 2));
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function loadRequests() {
    try {
      const res = await fetch(`${API_BASE}/api/leave-requests`);
      const data = await res.json();
      setRequests(data.content ?? []);
      if (!selected && data.content?.length) {
        loadDetail(data.content[0].id);
      }
    } catch (err) {
      setError(`Failed to load requests: ${err.message}`);
    }
  }

  async function loadDetail(id) {
    try {
      const res = await fetch(`${API_BASE}/api/leave-requests/${id}`);
      const data = await res.json();
      setSelected(data);
    } catch (err) {
      setError(`Failed to load request detail: ${err.message}`);
    }
  }

  async function submitIntake() {
    setLoading(true);
    setError("");
    try {
      const res = await fetch(`${API_BASE}/api/intake/email`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: payload,
      });
      if (!res.ok) {
        throw new Error(`HTTP ${res.status}`);
      }
      const data = await res.json();
      await loadRequests();
      setSelected(data);
    } catch (err) {
      setError(`Failed to submit intake: ${err.message}`);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadRequests();
  }, []);

  return (
    <div className="app-shell">
      <header className="hero">
        <div>
          <p className="eyebrow">Google-AI-ready leave automation</p>
          <h1>Employee Docx RPA Control Room</h1>
          <p className="hero-copy">
            Intake, document review, policy decisions, and HR overrides in one place.
          </p>
        </div>
        <button className="refresh-button" onClick={loadRequests}>
          Refresh
        </button>
      </header>

      <main className="grid">
        <section className="panel intake-panel">
          <div className="panel-heading">
            <h2>Test Intake</h2>
            <span>POST /api/intake/email</span>
          </div>
          <textarea
            value={payload}
            onChange={(event) => setPayload(event.target.value)}
            className="payload-input"
            spellCheck="false"
          />
          <button className="action-button" onClick={submitIntake} disabled={loading}>
            {loading ? "Submitting..." : "Submit Leave Request"}
          </button>
          {error ? <p className="error-text">{error}</p> : null}
        </section>

        <section className="panel list-panel">
          <div className="panel-heading">
            <h2>Requests</h2>
            <span>{requests.length} loaded</span>
          </div>
          <div className="request-list">
            {requests.map((request) => (
              <button
                key={request.id}
                className={`request-card ${selected?.id === request.id ? "active" : ""}`}
                onClick={() => loadDetail(request.id)}
              >
                <div className="request-topline">
                  <strong>{request.requesterName || request.requesterEmail}</strong>
                  <span className={`status-pill ${statusClass[request.status] ?? "steel"}`}>
                    {request.status}
                  </span>
                </div>
                <p>{request.leaveType || "unknown leave type"}</p>
                <small>
                  {request.requestedStartDate || "?"} -> {request.requestedEndDate || "?"}
                </small>
              </button>
            ))}
          </div>
        </section>

        <section className="panel detail-panel">
          <div className="panel-heading">
            <h2>Decision Detail</h2>
            <span>{selected?.requestRef ?? "No request selected"}</span>
          </div>
          {selected ? (
            <>
              <div className="detail-grid">
                <Detail label="Requester" value={selected.requesterName || selected.requesterEmail} />
                <Detail label="Leave Type" value={selected.leaveType} />
                <Detail label="Dates" value={`${selected.requestedStartDate || "?"} -> ${selected.requestedEndDate || "?"}`} />
                <Detail label="Days" value={selected.requestedDays} />
                <Detail label="Decision" value={selected.finalDecision} />
                <Detail label="Balance" value={selected.currentBalanceDays} />
              </div>

              <article className="note-card">
                <h3>Reason</h3>
                <p>{selected.reason || "No extracted reason available."}</p>
              </article>

              <article className="note-card">
                <h3>Decision Note</h3>
                <p>{selected.decisionReason || "No decision note available."}</p>
              </article>

              <article className="note-card">
                <h3>Documents</h3>
                {selected.documents?.length ? (
                  selected.documents.map((document) => (
                    <div key={document.id} className="document-row">
                      <span>{document.fileName}</span>
                      <span>{document.documentType || "other"}</span>
                      <span>{document.validationStatus}</span>
                    </div>
                  ))
                ) : (
                  <p>No documents recorded.</p>
                )}
              </article>

              <article className="note-card">
                <h3>Audit Trail</h3>
                {selected.auditTrail?.length ? (
                  selected.auditTrail.map((event, index) => (
                    <div key={`${event.action}-${index}`} className="audit-row">
                      <span>{event.action}</span>
                      <span>{event.newStatus}</span>
                    </div>
                  ))
                ) : (
                  <p>No audit events yet.</p>
                )}
              </article>
            </>
          ) : (
            <p className="empty-state">Submit a sample request or select one from the list.</p>
          )}
        </section>
      </main>
    </div>
  );
}

function Detail({ label, value }) {
  return (
    <div className="detail-item">
      <span>{label}</span>
      <strong>{value || "N/A"}</strong>
    </div>
  );
}
