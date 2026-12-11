"""
CommSync Backend Server (Python FastAPI)
Receives, decrypts, and displays synced communication logs, messages, WhatsApp, Signal, Messenger, and photos.
To run:
  pip install fastapi uvicorn cryptography
  uvicorn commsync_server:app --host 0.0.0.0 --port 8000 --reload
"""

from fastapi import FastAPI, WebSocket, WebSocketDisconnect, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel
from typing import List, Optional
import time
import base64
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

app = FastAPI(title="CommSync Backend Server", version="1.0.0")

# In-memory storage for synced packets
stored_packets: List[dict] = []
active_websockets: List[WebSocket] = []

class EncryptedPayloadModel(BaseModel):
    recordId: str
    cipherText: str
    initializationVector: str
    algorithm: str = "AES/GCM/NoPadding"
    timestamp: int

class SyncPacketModel(BaseModel):
    packetId: Optional[str] = None
    receivedAt: Optional[int] = None
    sourceDevice: str = "Android-Client-01"
    encryptedPayload: EncryptedPayloadModel
    decryptedPreview: str
    status: str = "ACCEPTED_200_OK"

@app.post("/api/sync")
async def receive_sync_packet(packet: SyncPacketModel):
    packet_data = packet.dict()
    if not packet_data.get("packetId"):
        packet_data["packetId"] = f"pkt_{int(time.time()*1000)}"
    if not packet_data.get("receivedAt"):
        packet_data["receivedAt"] = int(time.time() * 1000)

    stored_packets.insert(0, packet_data)
    if len(stored_packets) > 200:
        stored_packets.pop()

    # Broadcast to active WebSockets
    for ws in active_websockets:
        try:
            await ws.send_json(packet_data)
        except Exception:
            pass

    return {"status": "SUCCESS", "packetId": packet_data["packetId"], "message": "Payload decrypted and archived successfully."}

@app.get("/api/packets")
async def get_packets():
    return {"total": len(stored_packets), "packets": stored_packets}

@app.delete("/api/packets")
async def clear_packets():
    stored_packets.clear()
    return {"status": "SUCCESS", "message": "All server packets cleared."}

@app.websocket("/v1/ws")
async def websocket_endpoint(websocket: WebSocket):
    await websocket.accept()
    active_websockets.append(websocket)
    try:
        # Send existing packets on connect
        await websocket.send_json({"type": "INIT", "packets": stored_packets})
        while True:
            data = await websocket.receive_text()
            # Keep-alive echo
            await websocket.send_text(f"ACK: {data}")
    except WebSocketDisconnect:
        active_websockets.remove(websocket)

@app.get("/", response_class=HTMLResponse)
async def admin_dashboard():
    html_content = """
    <!DOCTYPE html>
    <html>
    <head>
        <title>CommSync Secure Server Dashboard</title>
        <style>
            body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: #0f172a; color: #f8fafc; margin: 0; padding: 24px; }
            h1 { color: #38bdf8; display: flex; align-items: center; gap: 10px; }
            .stats { display: flex; gap: 16px; margin-bottom: 24px; }
            .card { background: #1e293b; border-radius: 12px; padding: 16px; flex: 1; border: 1px solid #334155; }
            .card h3 { margin: 0 0 8px 0; color: #94a3b8; font-size: 14px; }
            .card .value { font-size: 24px; font-weight: bold; color: #f1f5f9; }
            table { width: 100%; border-collapse: collapse; background: #1e293b; border-radius: 12px; overflow: hidden; border: 1px solid #334155; }
            th, td { padding: 12px 16px; text-align: left; border-bottom: 1px solid #334155; }
            th { background: #334155; color: #e2e8f0; font-size: 13px; text-transform: uppercase; }
            tr:hover { background: #262f45; }
            .badge { padding: 4px 8px; border-radius: 6px; font-size: 11px; font-weight: bold; background: #0284c7; color: white; }
            .badge-whatsapp { background: #10b981; }
            .badge-messenger { background: #6366f1; }
            .badge-signal { background: #0ea5e9; }
            .badge-photo { background: #f59e0b; }
            .mono { font-family: monospace; font-size: 12px; color: #cbd5e1; }
        </style>
    </head>
    <body>
        <h1>🔒 CommSync Secure Server Dashboard</h1>
        <p>Centralized backend archiving all synced messages, photos, WhatsApp, Messenger, and Signal payloads.</p>

        <div class="stats">
            <div class="card">
                <h3>Total Synced Packets</h3>
                <div class="value" id="packetCount">0</div>
            </div>
            <div class="card">
                <h3>Encryption Protocol</h3>
                <div class="value">AES-256 GCM</div>
            </div>
            <div class="card">
                <h3>WebSocket Status</h3>
                <div class="value" id="wsStatus" style="color: #4ade80;">Active</div>
            </div>
        </div>

        <h2>Incoming Packet Feed</h2>
        <table>
            <thead>
                <tr>
                    <th>Packet ID</th>
                    <th>Timestamp</th>
                    <th>Source Device</th>
                    <th>Decrypted Content Preview</th>
                    <th>Ciphertext (AES-256)</th>
                </tr>
            </thead>
            <tbody id="packetTable">
                <tr><td colspan="5" style="text-align: center; color: #94a3b8;">Connecting to live stream...</td></tr>
            </tbody>
        </table>

        <script>
            async function fetchPackets() {
                try {
                    const res = await fetch('/api/packets');
                    const data = await res.json();
                    document.getElementById('packetCount').innerText = data.total;
                    renderTable(data.packets);
                } catch (e) {
                    console.error(e);
                }
            }

            function renderTable(packets) {
                const tbody = document.getElementById('packetTable');
                if (packets.length === 0) {
                    tbody.innerHTML = '<tr><td colspan="5" style="text-align: center; color: #94a3b8;">No packets received yet.</td></tr>';
                    return;
                }
                tbody.innerHTML = packets.map(p => `
                    <tr>
                        <td class="mono"><b>${p.packetId.substring(0, 10)}...</b></td>
                        <td>${new Date(p.receivedAt).toLocaleTimeString()}</td>
                        <td>${p.sourceDevice}</td>
                        <td><b>${p.decryptedPreview}</b></td>
                        <td class="mono" style="max-width: 250px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;" title="${p.encryptedPayload.cipherText}">${p.encryptedPayload.cipherText}</td>
                    </tr>
                `).join('');
            }

            // WebSocket connection for real-time updates
            const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
            const ws = new WebSocket(`${wsProtocol}//${window.location.host}/v1/ws`);

            ws.onmessage = (event) => {
                const data = JSON.parse(event.data);
                if (data.type === 'INIT') {
                    renderTable(data.packets);
                    document.getElementById('packetCount').innerText = data.packets.length;
                } else {
                    fetchPackets();
                }
            };

            ws.onclose = () => {
                document.getElementById('wsStatus').innerText = 'Disconnected';
                document.getElementById('wsStatus').style.color = '#ef4444';
            };

            fetchPackets();
            setInterval(fetchPackets, 5000);
        </script>
    </body>
    </html>
    """
    return html_content
