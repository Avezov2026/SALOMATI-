"""
Лёгкий серверный API и Telegram-уведомитель для SALOMATI (Этап 15).
Запуск:
    python server.py
Переменные окружения (необязательно):
    SALOMATI_PORT=8080
    TELEGRAM_BOT_TOKEN=<токен бота>
    TELEGRAM_CHAT_ID=<id чата или канала>
"""

import json
import os
import sqlite3
import urllib.request
from http.server import BaseHTTPRequestHandler, HTTPServer

PORT = int(os.environ.get("PORT", os.environ.get("SALOMATI_PORT", "8080")))
DB_PATH = os.path.join(os.path.dirname(__file__), "salomati_backend.db")
TG_TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
TG_CHAT_ID = os.environ.get("TELEGRAM_CHAT_ID", "").strip()


def init_db():
    with sqlite3.connect(DB_PATH) as conn:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS orders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                client_order_id INTEGER,
                user_id INTEGER,
                items_summary TEXT,
                total_amount REAL,
                delivery_address TEXT,
                delivery_type TEXT,
                pharmacy_name TEXT,
                status TEXT,
                created_at INTEGER
            )
            """
        )
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS consultations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                client_consult_id INTEGER,
                user_id INTEGER,
                doctor_id INTEGER,
                doctor_name TEXT,
                specialty TEXT,
                date TEXT,
                time TEXT,
                status TEXT,
                notes TEXT
            )
            """
        )


def send_telegram(text: str):
    if not TG_TOKEN or not TG_CHAT_ID:
        return
    url = f"https://api.telegram.org/bot{TG_TOKEN}/sendMessage"
    payload = json.dumps({"chat_id": TG_CHAT_ID, "text": text}).encode("utf-8")
    req = urllib.request.Request(
        url, data=payload, headers={"Content-Type": "application/json"}, method="POST"
    )
    try:
        with urllib.request.urlopen(req, timeout=5):
            pass
    except Exception as exc:
        print(f"[Telegram] Error: {exc}")


class SalomatiHandler(BaseHTTPRequestHandler):
    def _send_json(self, status_code: int, payload: dict):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(status_code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _read_json(self) -> dict:
        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length) if length > 0 else b"{}"
        return json.loads(raw.decode("utf-8"))

    def do_GET(self):
        if self.path == "/api/health":
            self._send_json(200, {"status": "ok", "service": "salomati-backend"})
            return
        if self.path == "/api/orders":
            with sqlite3.connect(DB_PATH) as conn:
                conn.row_factory = sqlite3.Row
                rows = [dict(r) for r in conn.execute("SELECT * FROM orders ORDER BY id DESC").fetchall()]
            self._send_json(200, {"orders": rows})
            return
        if self.path == "/api/consultations":
            with sqlite3.connect(DB_PATH) as conn:
                conn.row_factory = sqlite3.Row
                rows = [dict(r) for r in conn.execute("SELECT * FROM consultations ORDER BY id DESC").fetchall()]
            self._send_json(200, {"consultations": rows})
            return
        self._send_json(404, {"error": "Not found"})

    def do_POST(self):
        try:
            data = self._read_json()
        except Exception:
            self._send_json(400, {"error": "Invalid JSON"})
            return

        if self.path == "/api/orders":
            with sqlite3.connect(DB_PATH) as conn:
                cur = conn.execute(
                    """
                    INSERT INTO orders (
                        client_order_id, user_id, items_summary, total_amount,
                        delivery_address, delivery_type, pharmacy_name, status, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        data.get("id", 0),
                        data.get("userId", 0),
                        data.get("itemsSummary", ""),
                        data.get("totalAmount", 0.0),
                        data.get("deliveryAddress", ""),
                        data.get("deliveryType", "delivery"),
                        data.get("pharmacyName", ""),
                        data.get("status", "new"),
                        data.get("createdAt", 0),
                    ),
                )
                server_id = cur.lastrowid

            send_telegram(
                f"🛒 Новый заказ #{server_id}\n"
                f"🏥 {data.get('pharmacyName', '')}\n"
                f"💊 {data.get('itemsSummary', '')}\n"
                f"💰 {data.get('totalAmount', 0)} сом.\n"
                f"📍 {data.get('deliveryAddress', '')}"
            )
            self._send_json(201, {"ok": True, "serverId": server_id})
            return

        if self.path == "/api/consultations":
            with sqlite3.connect(DB_PATH) as conn:
                cur = conn.execute(
                    """
                    INSERT INTO consultations (
                        client_consult_id, user_id, doctor_id, doctor_name,
                        specialty, date, time, status, notes
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        data.get("id", 0),
                        data.get("userId", 0),
                        data.get("doctorId", 0),
                        data.get("doctorName", ""),
                        data.get("specialty", ""),
                        data.get("date", ""),
                        data.get("time", ""),
                        data.get("status", "pending"),
                        data.get("notes", ""),
                    ),
                )
                server_id = cur.lastrowid

            send_telegram(
                f"🩺 Новая запись к врачу #{server_id}\n"
                f"👨‍⚕️ {data.get('doctorName', '')} ({data.get('specialty', '')})\n"
                f"📅 {data.get('date', '')} в {data.get('time', '')}\n"
                f"📝 {data.get('notes', '')}"
            )
            self._send_json(201, {"ok": True, "serverId": server_id})
            return

        self._send_json(404, {"error": "Not found"})


if __name__ == "__main__":
    init_db()
    server = HTTPServer(("0.0.0.0", PORT), SalomatiHandler)
    print(f"SALOMATI Backend running on http://0.0.0.0:{PORT}")
    server.serve_forever()
