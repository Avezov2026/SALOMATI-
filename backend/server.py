
import json
import os
import urllib.request
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlsplit

import psycopg
from psycopg.rows import dict_row

PORT = int(os.environ.get("PORT", os.environ.get("SALOMATI_PORT", "8080")))
DATABASE_URL = os.environ.get("DATABASE_URL", "").strip()

TG_TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
TG_CHAT_ID = os.environ.get("TELEGRAM_CHAT_ID", "").strip()


def get_db():
    if not DATABASE_URL:
        raise RuntimeError("DATABASE_URL is not configured")

    return psycopg.connect(
        DATABASE_URL,
        row_factory=dict_row
    )


def init_db():
    with get_db() as conn:
        conn.execute("""
            CREATE TABLE IF NOT EXISTS orders (
                id BIGSERIAL PRIMARY KEY,
                client_order_id INTEGER,
                user_id INTEGER,
                items_summary TEXT,
                total_amount DOUBLE PRECISION,
                delivery_address TEXT,
                delivery_type TEXT,
                pharmacy_name TEXT,
                status TEXT,
                created_at BIGINT
            )
        """)

        conn.execute("""
            CREATE TABLE IF NOT EXISTS consultations (
                id BIGSERIAL PRIMARY KEY,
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
        """)

    print("[Database] PostgreSQL connected and tables ready")


def send_telegram(message: str):
    if not TG_TOKEN or not TG_CHAT_ID:
        print("[Telegram] Not configured")
        return

    url = f"https://api.telegram.org/bot{TG_TOKEN}/sendMessage"

    payload = json.dumps({
        "chat_id": TG_CHAT_ID,
        "text": message
    }).encode("utf-8")

    request = urllib.request.Request(
        url,
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST"
    )

    try:
        with urllib.request.urlopen(request, timeout=5):
            pass
    except Exception as exc:
        print(f"[Telegram] Error: {exc}")


class SalomatiHandler(BaseHTTPRequestHandler):

    def _send_json(self, status_code: int, payload: dict):
        body = json.dumps(
            payload,
            ensure_ascii=False
        ).encode("utf-8")

        self.send_response(status_code)
        self.send_header(
            "Content-Type",
            "application/json; charset=utf-8"
        )
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _read_json(self):
        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length) if length > 0 else b"{}"
        return json.loads(raw.decode("utf-8"))

    def do_HEAD(self):
        if urlsplit(self.path).path in ("/", "/api/health"):
            self.send_response(200)
        else:
            self.send_response(404)

        self.end_headers()

    def do_GET(self):
        path = urlsplit(self.path).path

        try:
            if path == "/":
                self._send_json(200, {
                    "service": "SALOMATI Backend",
                    "status": "running"
                })
                return

            if path == "/api/health":
                with get_db() as conn:
                    conn.execute("SELECT 1")

                self._send_json(200, {
                    "status": "ok",
                    "service": "salomati-backend",
                    "database": "connected"
                })
                return

            if path == "/api/orders":
                with get_db() as conn:
                    rows = conn.execute(
                        "SELECT * FROM orders ORDER BY id DESC"
                    ).fetchall()

                self._send_json(200, {"orders": rows})
                return

            if path == "/api/consultations":
                with get_db() as conn:
                    rows = conn.execute(
                        "SELECT * FROM consultations ORDER BY id DESC"
                    ).fetchall()

                self._send_json(200, {"consultations": rows})
                return

            self._send_json(404, {"error": "Not found"})

        except Exception as exc:
            print(f"[GET] Error: {exc}")
            self._send_json(500, {"error": "Server error"})

    def do_POST(self):
        try:
            data = self._read_json()
        except Exception:
            self._send_json(400, {"error": "Invalid JSON"})
            return

        path = urlsplit(self.path).path

        try:
            if path == "/api/orders":
                with get_db() as conn:
                    row = conn.execute(
                        """
                        INSERT INTO orders (
                            client_order_id, user_id, items_summary,
                            total_amount, delivery_address, delivery_type,
                            pharmacy_name, status, created_at
                        )
                        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)
                        RETURNING id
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
                            data.get("createdAt", 0)
                        )
                    ).fetchone()

                    server_id = row["id"]

                send_telegram(
                    f"🛒 Новый заказ #{server_id}\n"
                    f"🏥 {data.get('pharmacyName', '')}\n"
                    f"💊 {data.get('itemsSummary', '')}\n"
                    f"💰 {data.get('totalAmount', 0)} сом.\n"
                    f"📍 {data.get('deliveryAddress', '')}"
                )

                self._send_json(201, {
                    "ok": True,
                    "serverId": server_id
                })
                return

            if path == "/api/consultations":
                with get_db() as conn:
                    row = conn.execute(
                        """
                        INSERT INTO consultations (
                            client_consult_id, user_id, doctor_id,
                            doctor_name, specialty, date, time,
                            status, notes
                        )
                        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)
                        RETURNING id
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
                            data.get("notes", "")
                        )
                    ).fetchone()

                    server_id = row["id"]

                send_telegram(
                    f"🩺 Новая запись к врачу #{server_id}\n"
                    f"👨‍⚕️ {data.get('doctorName', '')} "
                    f"({data.get('specialty', '')})\n"
                    f"📅 {data.get('date', '')} "
                    f"в {data.get('time', '')}\n"
                    f"📝 {data.get('notes', '')}"
                )

                self._send_json(201, {
                    "ok": True,
                    "serverId": server_id
                })
                return

            self._send_json(404, {"error": "Not found"})

        except Exception as exc:
            print(f"[POST] Error: {exc}")
            self._send_json(500, {"error": "Server error"})


if __name__ == "__main__":
    init_db()

    server = HTTPServer(("0.0.0.0", PORT), SalomatiHandler)

    print(f"SALOMATI Backend running on port {PORT}")
    server.serve_forever()
