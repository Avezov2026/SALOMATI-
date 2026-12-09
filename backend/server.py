
import json
import os
import urllib.request
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlsplit

import psycopg
from psycopg.rows import dict_row
import hashlib
import hmac
import secrets
import time

PORT = int(os.environ.get("PORT", os.environ.get("SALOMATI_PORT", "8080")))
DATABASE_URL = os.environ.get("DATABASE_URL", "").strip()

TG_TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
TG_CHAT_ID = os.environ.get("TELEGRAM_CHAT_ID", "").strip()
_firebase_app = None


def _firebase():
    """Инициализирует Firebase Admin SDK и возвращает приложение."""
    global _firebase_app

    service_account_json = os.environ.get(
        "FIREBASE_SERVICE_ACCOUNT_JSON", ""
    ).strip()

    if not service_account_json:
        return None

    try:
        import firebase_admin
        from firebase_admin import credentials

        if _firebase_app is None:
            service_account_info = json.loads(service_account_json)
            cred = credentials.Certificate(service_account_info)
            _firebase_app = firebase_admin.initialize_app(cred)

        return _firebase_app
    except Exception as exc:
        print(f"[FCM] Init error: {exc}")
        return None


def _tokens_for_users(user_ids):
    """FCM-токены конкретных пользователей."""
    user_ids = [int(uid) for uid in user_ids if uid]
    if not user_ids:
        return []

    placeholders = ",".join(["%s"] * len(user_ids))

    with get_db() as conn:
        rows = conn.execute(
            f"SELECT token FROM device_tokens WHERE user_id IN ({placeholders})",
            tuple(user_ids)
        ).fetchall()

    return [row["token"] for row in rows]


def _tokens_for_roles(roles):
    """FCM-токены всех пользователей с указанными ролями."""
    if not roles:
        return []

    placeholders = ",".join(["%s"] * len(roles))

    with get_db() as conn:
        rows = conn.execute(
            f"""
            SELECT dt.token
            FROM device_tokens dt
            JOIN users u ON u.id = dt.user_id
            WHERE u.role IN ({placeholders})
            """,
            tuple(roles)
        ).fetchall()

    return [row["token"] for row in rows]


def _tokens_for_pharmacy(pharmacy_name):
    """FCM-токены аптеки, название которой совпадает с заказом."""
    name = (pharmacy_name or "").strip()
    if not name:
        return []

    with get_db() as conn:
        rows = conn.execute(
            """
            SELECT dt.token
            FROM device_tokens dt
            JOIN users u ON u.id = dt.user_id
            JOIN pharmacies p ON p.user_id = u.id
            WHERE u.role = 'pharmacy' AND p.name = %s
            """,
            (name,)
        ).fetchall()

    return [row["token"] for row in rows]


def _tokens_for_doctor(doctor_name):
    """FCM-токены врача по ФИО из записи на приём."""
    name = (doctor_name or "").strip()
    if not name:
        return []

    with get_db() as conn:
        rows = conn.execute(
            """
            SELECT dt.token
            FROM device_tokens dt
            JOIN users u ON u.id = dt.user_id
            JOIN doctors d ON d.user_id = u.id
            WHERE u.role = 'doctor' AND d.full_name = %s
            """,
            (name,)
        ).fetchall()

    return [row["token"] for row in rows]


def send_push(tokens, title, body, data=None):
    """Отправляет push на список FCM-токенов и чистит недействительные."""
    tokens = list(dict.fromkeys(token for token in tokens if token))
    if not tokens:
        return

    if _firebase() is None:
        print("[FCM] Firebase service account is not configured")
        return

    try:
        from firebase_admin import messaging

        string_data = {
            str(key): str(value)
            for key, value in (data or {}).items()
            if value is not None
        }

        channel_id = {
            "order": "salomati_orders",
            "consultation": "salomati_appointments",
            "message": "salomati_messages",
        }.get(string_data.get("type"), "salomati_notifications")

        invalid_tokens = []

        # FCM принимает максимум 500 токенов за один запрос
        for start in range(0, len(tokens), 500):
            chunk = tokens[start:start + 500]

            multicast = messaging.MulticastMessage(
                notification=messaging.Notification(
                    title=title,
                    body=body
                ),
                data=string_data,
                android=messaging.AndroidConfig(
                    priority="high",
                    notification=messaging.AndroidNotification(
                        channel_id=channel_id
                    )
                ),
                tokens=chunk
            )

            result = messaging.send_each_for_multicast(multicast)

            for token, response in zip(chunk, result.responses):
                if response.success:
                    continue

                error = response.exception
                code = getattr(error, "code", "") or ""

                if code in (
                    "messaging/registration-token-not-registered",
                    "messaging/invalid-registration-token",
                    "messaging/invalid-argument",
                ):
                    invalid_tokens.append(token)

            print(
                f"[FCM] Sent: {result.success_count}, "
                f"failed: {result.failure_count}"
            )

        if invalid_tokens:
            placeholders = ",".join(["%s"] * len(invalid_tokens))
            with get_db() as conn:
                conn.execute(
                    f"DELETE FROM device_tokens WHERE token IN ({placeholders})",
                    tuple(invalid_tokens)
                )

    except Exception as exc:
        print(f"[FCM] Push error: {exc}")


def send_admin_push(title, message, data=None):
    """Push администраторам (оставлено для совместимости)."""
    try:
        send_push(
            _tokens_for_roles(["admin"]),
            title,
            message,
            data or {"type": "admin", "screen": "admin_cabinet"}
        )
    except Exception as exc:
        print(f"[FCM] Admin push error: {exc}")

def get_db():
    if not DATABASE_URL:
        raise RuntimeError("DATABASE_URL is not configured")

    return psycopg.connect(
        DATABASE_URL,
        row_factory=dict_row
    )

def create_admin_notification(event_type, title, message, user_id=None, user_role=""):
    try:
        with get_db() as conn:
            conn.execute(
                """
                INSERT INTO admin_notifications (
                    event_type, title, message,
                    user_id, user_role, created_at
                )
                VALUES (%s, %s, %s, %s, %s, %s)
                """,
                (
                    event_type,
                    title,
                    message,
                    user_id,
                    user_role,
                    int(time.time())
                )
            )

        # Отправка push-уведомления только администраторам
        send_admin_push(
            title,
            message,
            {
                "type": "admin",
                "event": event_type,
                "screen": "admin_cabinet"
            }
        )

    except Exception as exc:
        print(f"[ADMIN NOTIFICATION] Error: {exc}")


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

        conn.execute("""
            CREATE TABLE IF NOT EXISTS users (
                id BIGSERIAL PRIMARY KEY,
                first_name TEXT NOT NULL,
                last_name TEXT NOT NULL DEFAULT '',
                phone TEXT NOT NULL UNIQUE,
                email TEXT DEFAULT '',
                birth_date TEXT DEFAULT '',
                password_salt TEXT NOT NULL,
                password_hash TEXT NOT NULL,
                role TEXT NOT NULL,
                status TEXT NOT NULL DEFAULT 'pending',
                created_at BIGINT NOT NULL
            )
        """)

        conn.execute("""
            CREATE TABLE IF NOT EXISTS doctors (
                id BIGSERIAL PRIMARY KEY,
                user_id BIGINT UNIQUE REFERENCES users(id),
                full_name TEXT NOT NULL,
                phone TEXT NOT NULL,
                email TEXT DEFAULT '',
                specialty TEXT DEFAULT '',
                education TEXT DEFAULT '',
                experience_years INTEGER DEFAULT 0,
                workplace TEXT DEFAULT '',
                documents TEXT DEFAULT '',
                city TEXT DEFAULT 'Душанбе',
                status TEXT DEFAULT 'pending'
            )
        """)

        conn.execute("""
            CREATE TABLE IF NOT EXISTS pharmacies (
                id BIGSERIAL PRIMARY KEY,
                user_id BIGINT UNIQUE REFERENCES users(id),
                name TEXT NOT NULL,
                owner_name TEXT DEFAULT '',
                phone TEXT NOT NULL,
                email TEXT DEFAULT '',
                city TEXT DEFAULT 'Душанбе',
                address TEXT DEFAULT '',
                working_hours TEXT DEFAULT '08:00 - 22:00',
                license_number TEXT DEFAULT '',
                status TEXT DEFAULT 'pending'
            )
        """)

        conn.execute("""
            CREATE TABLE IF NOT EXISTS sessions (
                id BIGSERIAL PRIMARY KEY,
                user_id BIGINT NOT NULL REFERENCES users(id),
                token_hash TEXT NOT NULL UNIQUE,
                created_at BIGINT NOT NULL
            )
        """)

        conn.execute("""
            CREATE TABLE IF NOT EXISTS admin_notifications (
                id BIGSERIAL PRIMARY KEY,
                event_type TEXT NOT NULL,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                user_id BIGINT,
                user_role TEXT DEFAULT '',
                is_read BOOLEAN NOT NULL DEFAULT FALSE,
                created_at BIGINT NOT NULL
            )
        """)

        conn.execute("""
            CREATE TABLE IF NOT EXISTS device_tokens (
                id BIGSERIAL PRIMARY KEY,
                user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                token TEXT NOT NULL UNIQUE,
                updated_at BIGINT NOT NULL
            )
        """)

    print("[Database] PostgreSQL connected and tables ready")

def hash_password(password, salt=None):
    if salt is None:
        salt = secrets.token_hex(16)

    password_hash = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode("utf-8"),
        bytes.fromhex(salt),
        120000
    ).hex()

    return salt, password_hash


def verify_password(password, salt, saved_hash):
    _, password_hash = hash_password(password, salt)

    return hmac.compare_digest(password_hash, saved_hash)


def create_session(user_id):
    token = secrets.token_urlsafe(32)
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()

    with get_db() as conn:
        conn.execute(
            """
            INSERT INTO sessions (user_id, token_hash, created_at)
            VALUES (%s, %s, %s)
            """,
            (user_id, token_hash, int(time.time()))
        )

    return token


def get_user_by_token(token):
    if not token:
        return None

    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()

    with get_db() as conn:
        user = conn.execute(
            """
            SELECT users.*
            FROM users
            JOIN sessions ON sessions.user_id = users.id
            WHERE sessions.token_hash = %s
            """,
            (token_hash,)
        ).fetchone()

    return user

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

    def _get_current_user(self):
        auth = self.headers.get("Authorization", "")
        if not auth.startswith("Bearer "):
            return None

        return get_user_by_token(auth[7:].strip())

    def _register_user(self, data):
        first_name = str(data.get("firstName", "")).strip()
        last_name = str(data.get("lastName", "")).strip()
        phone = str(data.get("phone", "")).strip()
        email = str(data.get("email", "")).strip()
        password = str(data.get("password", ""))
        role = str(data.get("role", "client")).strip()

        if not first_name or not phone or len(password) < 6:
            self._send_json(400, {
                "error": "Заполните имя, телефон и пароль (минимум 6 символов)"
            })
            return

        if role not in ("client", "doctor", "pharmacy"):
            self._send_json(400, {"error": "Invalid role"})
            return

        status = "approved" if role == "client" else "pending"
        salt, password_hash = hash_password(password)

        try:
            with get_db() as conn:
                row = conn.execute(
                    """
                    INSERT INTO users (
                        first_name, last_name, phone, email,
                        birth_date, password_salt, password_hash,
                        role, status, created_at
                    )
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
                    RETURNING id
                    """,
                    (
                        first_name, last_name, phone, email,
                        data.get("birthDate", ""),
                        salt, password_hash, role, status, int(time.time())
                    )
                ).fetchone()

                user_id = row["id"]

                if role == "doctor":
                    conn.execute(
                        """
                        INSERT INTO doctors (
                            user_id, full_name, phone, email,
                            specialty, education, experience_years,
                            workplace, documents, city, status
                        )
                        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
                        """,
                        (
                            user_id,
                            data.get("fullName", first_name),
                            phone, email,
                            data.get("specialty", ""),
                            data.get("education", ""),
                            int(data.get("experienceYears", 0)),
                            data.get("workplace", ""),
                            data.get("documents", ""),
                            data.get("city", ""),
                            status
                        )
                    )

                elif role == "pharmacy":
                    conn.execute(
                        """
                        INSERT INTO pharmacies (
                            user_id, name, owner_name, phone, email,
                            city, address, working_hours,
                            license_number, status
                        )
                        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
                        """,
                        (
                            user_id,
                            data.get("pharmacyName", ""),
                            data.get("ownerName", ""),
                            phone, email,
                            data.get("city", ""),
                            data.get("address", ""),
                            data.get("workingHours", ""),
                            data.get("licenseNumber", ""),
                            status
                        )
                    )

            token = create_session(user_id)

            role_names = {
                "client": "Клиент",
                "doctor": "Врач",
                "pharmacy": "Аптека"
            }

            create_admin_notification(
                event_type="registration",
                title="Новая регистрация",
                message=(
                    f"{role_names.get(role, role)}: "
                    f"{first_name} {last_name}\n"
                    f"Телефон: {phone}\n"
                    f"Статус: {status}"
                ),
                user_id=user_id,
                user_role=role
            )

            self._send_json(201, {
                "ok": True,
                "userId": user_id,
                "role": role,
                "status": status,
                "token": token
            })

        except psycopg.errors.UniqueViolation:
            self._send_json(409, {"error": "Этот телефон уже зарегистрирован"})

    def _login_user(self, data):
        phone = str(data.get("phone", "")).strip()
        password = str(data.get("password", ""))

        admin_phone = os.environ.get("SALOMATI_ADMIN_PHONE", "").strip()
        admin_password = os.environ.get("SALOMATI_ADMIN_PASSWORD", "")

        if admin_phone and admin_password and phone == admin_phone:
            if not hmac.compare_digest(password, admin_password):
                self._send_json(401, {"error": "Неверный телефон или пароль"})
                return

            with get_db() as conn:
                row = conn.execute(
                    "SELECT id FROM users WHERE phone = %s",
                    (admin_phone,)
                ).fetchone()

                if row:
                    user_id = row["id"]
                    conn.execute(
                        "UPDATE users SET role = 'admin', status = 'approved' WHERE id = %s",
                        (user_id,)
                    )
                else:
                    salt, password_hash = hash_password(admin_password)
                    row = conn.execute(
                        """
                        INSERT INTO users (
                            first_name, last_name, phone, email,
                            birth_date, password_salt, password_hash,
                            role, status, created_at
                        )
                        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
                        RETURNING id
                        """,
                        (
                            "Администратор", "SALOMATI", admin_phone,
                            "admin@salomati.tj", "", salt, password_hash,
                            "admin", "approved", int(time.time())
                        )
                    ).fetchone()
                    user_id = row["id"]

            token = create_session(user_id)

            create_admin_notification(
                event_type="login",
                title="Вход администратора",
                message=f"Администратор вошёл. Телефон: {admin_phone}",
                user_id=user_id,
                user_role="admin"
            )

            self._send_json(200, {
                "ok": True, "userId": user_id,
                "role": "admin", "status": "approved",
                "token": token
            })
            return

        with get_db() as conn:
            user = conn.execute(
                "SELECT * FROM users WHERE phone = %s",
                (phone,)
            ).fetchone()

        if not user or not verify_password(
            password, user["password_salt"], user["password_hash"]
        ):
            self._send_json(401, {"error": "Неверный телефон или пароль"})
            return

        token = create_session(user["id"])

        role_names = {
            "client": "Клиент",
            "doctor": "Врач",
            "pharmacy": "Аптека",
            "admin": "Администратор"
        }

        create_admin_notification(
            event_type="login",
            title="Вход в SALOMATI",
            message=(
                f"{role_names.get(user['role'], user['role'])}: "
                f"{user['first_name']} {user['last_name']}\n"
                f"Телефон: {user['phone']}"
            ),
            user_id=user["id"],
            user_role=user["role"]
        )


        self._send_json(200, {
            "ok": True,
            "userId": user["id"],
            "role": user["role"],
            "status": user["status"],
            "token": token
        })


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

            # ── Заказы для сотрудников: админ видит всё, аптека — свои ──
            if path == "/api/staff/orders":
                staff = self._get_current_user()

                if not staff or staff.get("role") not in ("admin", "pharmacy"):
                    self._send_json(403, {"error": "Staff access required"})
                    return

                with get_db() as conn:
                    if staff.get("role") == "admin":
                        rows = conn.execute(
                            """
                            SELECT * FROM orders
                            ORDER BY id DESC
                            """
                        ).fetchall()
                    else:
                        rows = conn.execute(
                            """
                            SELECT DISTINCT o.*
                            FROM orders o
                            JOIN pharmacies p ON p.name = o.pharmacy_name
                            WHERE p.user_id = %s
                            ORDER BY o.id DESC
                            """,
                            (staff["id"],)
                        ).fetchall()

                self._send_json(200, {"orders": rows})
                return

            # ── Записи к врачу: админ видит всё, врач — свои ───────────
            if path == "/api/staff/consultations":
                staff = self._get_current_user()

                if not staff or staff.get("role") not in ("admin", "doctor"):
                    self._send_json(403, {"error": "Staff access required"})
                    return

                with get_db() as conn:
                    if staff.get("role") == "admin":
                        rows = conn.execute(
                            "SELECT * FROM consultations ORDER BY id DESC"
                        ).fetchall()
                    else:
                        rows = conn.execute(
                            """
                            SELECT DISTINCT c.*
                            FROM consultations c
                            JOIN doctors d ON d.full_name = c.doctor_name
                            WHERE d.user_id = %s
                            ORDER BY c.id DESC
                            """,
                            (staff["id"],)
                        ).fetchall()

                self._send_json(200, {"consultations": rows})
                return

            # Проверяем администратора
            if path.startswith("/api/admin/") or path == "/api/consultations":
                admin = self._get_current_user()

                if not admin or admin.get("role") != "admin":
                    self._send_json(403, {
                        "error": "Admin access required"
                    })
                    return

            if path == "/api/admin/notifications":
                with get_db() as conn:
                    rows = conn.execute("""
                        SELECT
                            id,
                            event_type,
                            title,
                            message,
                            user_id,
                            user_role,
                            is_read,
                            created_at
                        FROM admin_notifications
                        ORDER BY id DESC
                        LIMIT 100
                    """).fetchall()

                    unread = conn.execute("""
                        SELECT COUNT(*) AS total
                        FROM admin_notifications
                        WHERE is_read = FALSE
                    """).fetchone()

                self._send_json(200, {
                    "notifications": rows,
                    "unreadCount": unread["total"]
                })
                return

            if path == "/api/admin/orders":
                with get_db() as conn:
                    rows = conn.execute("""
                        SELECT
                            o.*,
                            u.first_name,
                            u.last_name,
                            u.phone,
                            u.email
                        FROM orders o
                        LEFT JOIN users u ON u.id = o.user_id
                        ORDER BY o.id DESC
                    """).fetchall()

                self._send_json(200, {"orders": rows})
                return


            if path == "/api/admin/users":
                with get_db() as conn:
                    rows = conn.execute("""
                        SELECT id, first_name, last_name, phone,
                            email, role, status, created_at
                        FROM users
                        ORDER BY id DESC
                    """).fetchall()

                self._send_json(200, {"users": rows})
                return

            if path == "/api/admin/doctors":
                with get_db() as conn:
                    rows = conn.execute("""
                        SELECT
                            d.user_id,
                            d.full_name,
                            d.phone,
                            d.email,
                            d.specialty,
                            d.education,
                            d.experience_years,
                            d.workplace,
                            d.documents,
                            d.city,
                            d.status,
                            u.created_at
                        FROM doctors d
                        JOIN users u ON u.id = d.user_id
                        ORDER BY d.user_id DESC
                    """).fetchall()

                self._send_json(200, {"doctors": rows})
                return

            if path == "/api/admin/pharmacies":
                with get_db() as conn:
                    rows = conn.execute("""
                        SELECT
                            p.user_id,
                            p.name,
                            p.owner_name,
                            p.phone,
                            p.email,
                            p.city,
                            p.address,
                            p.working_hours,
                            p.license_number,
                            p.status,
                            u.created_at
                        FROM pharmacies p
                        JOIN users u ON u.id = p.user_id
                        ORDER BY p.user_id DESC
                    """).fetchall()

                self._send_json(200, {"pharmacies": rows})
                return

            if path == "/api/orders":
                client = self._get_current_user()

                if not client or client.get("role") != "client":
                    self._send_json(401, {"error": "Unauthorized"})
                    return

                client_id = client["id"]

                with get_db() as conn:
                    rows = conn.execute(
                        """
                        SELECT * FROM orders
                        WHERE user_id = %s
                        ORDER BY id DESC
                        """,
                        (client_id,)
                    ).fetchall()

                self._send_json(200, {"orders": rows})
                return

            if path == "/api/my-consultations":
                client = self._get_current_user()

                if not client or client.get("role") != "client":
                    self._send_json(401, {"error": "Unauthorized"})
                    return

                with get_db() as conn:
                    rows = conn.execute(
                        """
                        SELECT * FROM consultations
                        WHERE user_id = %s
                        ORDER BY id DESC
                        """,
                        (client["id"],)
                    ).fetchall()

                self._send_json(200, {"consultations": rows})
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
            path = urlsplit(self.path).path
        except Exception:
            self._send_json(400, {"error": "Invalid JSON"})
            return
        
        if path == "/api/device-token":
            user = self._get_current_user()

            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return

            token = str(data.get("token", "")).strip()

            if not token:
                self._send_json(400, {"error": "FCM token required"})
                return

            try:
                with get_db() as conn:
                    conn.execute(
                        """
                        INSERT INTO device_tokens (user_id, token, updated_at)
                        VALUES (%s, %s, %s)
                        ON CONFLICT (token)
                        DO UPDATE SET
                            user_id = EXCLUDED.user_id,
                            updated_at = EXCLUDED.updated_at
                        """,
                        (user["id"], token, int(time.time()))
                    )

                self._send_json(200, {"ok": True})
            except Exception as exc:
                print(f"[FCM TOKEN] Error: {exc}")
                self._send_json(500, {"error": "Server error"})

            return

        if path == "/api/device-token/remove":
            user = self._get_current_user()

            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return

            token = str(data.get("token", "")).strip()

            if token:
                try:
                    with get_db() as conn:
                        conn.execute(
                            """
                            DELETE FROM device_tokens
                            WHERE token = %s AND user_id = %s
                            """,
                            (token, user["id"])
                        )
                except Exception as exc:
                    print(f"[FCM TOKEN REMOVE] Error: {exc}")

            self._send_json(200, {"ok": True})
            return

        if path == "/api/auth/register":
            self._register_user(data)
            return

        if path == "/api/auth/login":
            self._login_user(data)
            return

        if path == "/api/auth/me":
            user = self._get_current_user()

            if not user:
                self._send_json(401, {"error": "Unauthorized"})
                return

            self._send_json(200, {
                "userId": user["id"],
                "firstName": user["first_name"],
                "lastName": user["last_name"],
                "phone": user["phone"],
                "role": user["role"],
                "status": user["status"]
            })
            return

        # Одобрение или отклонение заявок врачей и аптек
        if path.startswith("/api/admin/doctors/") or path.startswith("/api/admin/pharmacies/"):
            admin = self._get_current_user()

            if not admin or admin.get("role") != "admin":
                self._send_json(403, {"error": "Admin access required"})
                return

            parts = path.strip("/").split("/")

            if (
                len(parts) != 5
                or parts[0] != "api"
                or parts[1] != "admin"
                or parts[2] not in ("doctors", "pharmacies")
                or parts[4] != "status"
            ):
                self._send_json(404, {"error": "Not found"})
                return

            try:
                user_id = int(parts[3])
            except ValueError:
                self._send_json(400, {"error": "Invalid user ID"})
                return

            new_status = data.get("status")

            if new_status not in ("approved", "rejected", "pending"):
                self._send_json(400, {"error": "Invalid status"})
                return

            table = parts[2]

            try:
                with get_db() as conn:
                    result = conn.execute(
                        f"UPDATE {table} SET status = %s WHERE user_id = %s",
                        (new_status, user_id)
                    )

                    if result.rowcount == 0:
                        self._send_json(404, {"error": "Profile not found"})
                        return

                    conn.execute(
                        "UPDATE users SET status = %s WHERE id = %s",
                        (new_status, user_id)
                    )

                self._send_json(200, {
                    "ok": True,
                    "userId": user_id,
                    "status": new_status
                })
            except Exception as exc:
                print(f"[ADMIN STATUS] Error: {exc}")
                self._send_json(500, {"error": "Server error"})

            return
        try:

            if path == "/api/orders":
                client = self._get_current_user()

                if not client or client.get("role") != "client":
                    self._send_json(401, {"error": "Unauthorized"})
                    return

                client_id = client["id"]

                with get_db() as conn:
                    user = conn.execute(
                        """
                        SELECT first_name, last_name, phone
                        FROM users
                        WHERE id = %s
                        """,
                        (client_id,)
                    ).fetchone()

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
                            client_id,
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

                client_name = (
                    f"{user['first_name']} {user['last_name']}"
                    if user else "Неизвестный клиент"
                )
                client_phone = user["phone"] if user else "Не указан"

                create_admin_notification(
                    event_type="order",
                    title=f"Новый заказ #{server_id}",
                    message=(
                        f"Клиент: {client_name}\n"
                        f"Телефон: {client_phone}\n"
                        f"Аптека: {data.get('pharmacyName', '')}\n"
                        f"Товары: {data.get('itemsSummary', '')}\n"
                        f"Сумма: {data.get('totalAmount', 0)} сом."
                    ),
                    user_id=client_id,
                    user_role="client"
                )

                # Push аптеке, к которой относится заказ
                pharmacy_name = data.get("pharmacyName", "")
                send_push(
                    _tokens_for_pharmacy(pharmacy_name),
                    f"Новый заказ #{server_id}",
                    (
                        f"{client_name} • {data.get('itemsSummary', '')}\n"
                        f"Сумма: {data.get('totalAmount', 0)} сом."
                    ),
                    {
                        "type": "order",
                        "event": "new_order",
                        "orderId": server_id,
                        "screen": "pharmacy_cabinet"
                    }
                )

                # Подтверждение клиенту, что заказ принят
                send_push(
                    _tokens_for_users([client_id]),
                    f"Заказ #{server_id} принят",
                    "Мы передали заказ в аптеку. "
                    "Следите за статусом в разделе «Заказы».",
                    {
                        "type": "order",
                        "event": "order_created",
                        "orderId": server_id,
                        "status": "new",
                        "screen": "orders"
                    }
                )

                send_telegram(
                    f"🛒 Новый заказ #{server_id}\n"
                    f"👤 Клиент: {client_name}\n"
                    f"📞 Телефон: {client_phone}\n"
                    f"🏥 Аптека: {data.get('pharmacyName', '')}\n"
                    f"💊 Товары: {data.get('itemsSummary', '')}\n"
                    f"💰 Сумма: {data.get('totalAmount', 0)} сом.\n"
                    f"📦 Тип: {data.get('deliveryType', 'delivery')}\n"
                    f"📍 Адрес: {data.get('deliveryAddress', '')}"
                )

                self._send_json(201, {
                    "ok": True,
                    "serverId": server_id
                })
                return


            if path == "/api/consultations":
                client = self._get_current_user()

                if not client or client.get("role") != "client":
                    self._send_json(401, {"error": "Unauthorized"})
                    return

                client_id = client["id"]

                with get_db() as conn:
                    user = conn.execute(
                        """
                        SELECT first_name, last_name, phone
                        FROM users
                        WHERE id = %s
                        """,
                        (client_id,)
                    ).fetchone()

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
                            client_id,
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

                client_name = (
                    f"{user['first_name']} {user['last_name']}"
                    if user else "Неизвестный клиент"
                )
                client_phone = user["phone"] if user else "Не указан"

                create_admin_notification(
                    event_type="consultation",
                    title=f"Новая запись к врачу #{server_id}",
                    message=(
                        f"Клиент: {client_name}\n"
                        f"Телефон: {client_phone}\n"
                        f"Врач: {data.get('doctorName', '')}\n"
                        f"Специальность: {data.get('specialty', '')}\n"
                        f"Дата: {data.get('date', '')}\n"
                        f"Время: {data.get('time', '')}"
                    ),
                    user_id=client_id,
                    user_role="client"
                )

                # Push врачу о новой записи
                send_push(
                    _tokens_for_doctor(data.get("doctorName", "")),
                    "Новая запись к врачу",
                    (
                        f"{client_name} • {data.get('date', '')} "
                        f"в {data.get('time', '')}"
                    ),
                    {
                        "type": "consultation",
                        "event": "new_consultation",
                        "consultationId": server_id,
                        "screen": "doctor_cabinet"
                    }
                )

                send_telegram(
                    f"🩺 Новая запись к врачу #{server_id}\n"
                    f"👤 Клиент: {client_name}\n"
                    f"📞 Телефон: {client_phone}\n"
                    f"👨‍⚕️ Врач: {data.get('doctorName', '')}\n"
                    f"Специальность: {data.get('specialty', '')}\n"
                    f"📅 Дата: {data.get('date', '')}\n"
                    f"🕒 Время: {data.get('time', '')}\n"
                    f"📝 Примечание: {data.get('notes', '')}"
                )

                self._send_json(201, {
                    "ok": True,
                    "serverId": server_id
                })
                return

            # ── Смена статуса заказа (админ или аптека) ──────────────
            if path.startswith("/api/orders/") and path.endswith("/status"):
                staff = self._get_current_user()

                if not staff or staff.get("role") not in ("admin", "pharmacy"):
                    self._send_json(403, {"error": "Staff access required"})
                    return

                parts = path.strip("/").split("/")

                try:
                    order_id = int(parts[2])
                except (ValueError, IndexError):
                    self._send_json(400, {"error": "Invalid order ID"})
                    return

                new_status = str(data.get("status", "")).strip()
                allowed_statuses = {
                    "new", "pending", "confirmed", "assembling",
                    "courier", "delivering", "ready", "completed",
                    "delivered", "cancelled"
                }

                if new_status not in allowed_statuses:
                    self._send_json(400, {"error": "Invalid status"})
                    return

                with get_db() as conn:
                    existing = conn.execute(
                        """
                        SELECT user_id, pharmacy_name
                        FROM orders
                        WHERE id = %s
                        """,
                        (order_id,)
                    ).fetchone()

                    if not existing:
                        self._send_json(404, {"error": "Order not found"})
                        return

                    if staff.get("role") == "pharmacy":
                        own = conn.execute(
                            "SELECT name FROM pharmacies WHERE user_id = %s",
                            (staff["id"],)
                        ).fetchone()

                        if (
                            own and own["name"]
                            and existing["pharmacy_name"]
                            and own["name"] != existing["pharmacy_name"]
                        ):
                            self._send_json(403, {
                                "error": "Order belongs to another pharmacy"
                            })
                            return

                    conn.execute(
                        "UPDATE orders SET status = %s WHERE id = %s",
                        (new_status, order_id)
                    )

                row = existing

                order_push = {
                    "new": (
                        "Заказ обновлён",
                        f"Статус заказа #{order_id} изменён."
                    ),
                    "pending": (
                        "Заказ в обработке",
                        f"Аптека начала обработку заказа #{order_id}."
                    ),
                    "confirmed": (
                        "Заказ подтверждён",
                        f"Аптека подтвердила заказ #{order_id}. "
                        "Мы сообщим, когда он будет готов."
                    ),
                    "assembling": (
                        "Заказ собирается",
                        f"Аптека собирает ваш заказ #{order_id}."
                    ),
                    "courier": (
                        "Заказ передан курьеру",
                        f"Курьер уже везёт заказ #{order_id}."
                    ),
                    "delivering": (
                        "Заказ в пути",
                        f"Курьер уже везёт заказ #{order_id}."
                    ),
                    "ready": (
                        "Заказ готов",
                        f"Заказ #{order_id} готов к выдаче."
                    ),
                    "completed": (
                        "Заказ выполнен",
                        f"Заказ #{order_id} выполнен. "
                        "Спасибо, что выбрали SALOMATI!"
                    ),
                    "delivered": (
                        "Заказ доставлен",
                        f"Заказ #{order_id} доставлен. "
                        "Спасибо, что выбрали SALOMATI!"
                    ),
                    "cancelled": (
                        "Заказ отменён",
                        f"К сожалению, заказ #{order_id} отменён. "
                        "Свяжитесь с аптекой, если нужна помощь."
                    ),
                }

                title, body = order_push[new_status]

                send_push(
                    _tokens_for_users([row["user_id"]]),
                    title,
                    body,
                    {
                        "type": "order",
                        "event": "order_status",
                        "orderId": order_id,
                        "status": new_status,
                        "screen": "orders"
                    }
                )

                self._send_json(200, {
                    "ok": True,
                    "orderId": order_id,
                    "status": new_status
                })
                return

            # ── Смена статуса записи к врачу (админ или врач) ────────
            if path.startswith("/api/consultations/") and path.endswith("/status"):
                staff = self._get_current_user()

                if not staff or staff.get("role") not in ("admin", "doctor"):
                    self._send_json(403, {"error": "Staff access required"})
                    return

                parts = path.strip("/").split("/")

                try:
                    consultation_id = int(parts[2])
                except (ValueError, IndexError):
                    self._send_json(400, {"error": "Invalid consultation ID"})
                    return

                new_status = str(data.get("status", "")).strip()
                allowed_statuses = {"pending", "confirmed", "completed", "cancelled"}

                if new_status not in allowed_statuses:
                    self._send_json(400, {"error": "Invalid status"})
                    return

                with get_db() as conn:
                    existing = conn.execute(
                        """
                        SELECT user_id, date, time, doctor_name
                        FROM consultations
                        WHERE id = %s
                        """,
                        (consultation_id,)
                    ).fetchone()

                    if not existing:
                        self._send_json(404, {
                            "error": "Consultation not found"
                        })
                        return

                    if staff.get("role") == "doctor":
                        own = conn.execute(
                            "SELECT full_name FROM doctors WHERE user_id = %s",
                            (staff["id"],)
                        ).fetchone()

                        if (
                            own and own["full_name"]
                            and existing["doctor_name"]
                            and own["full_name"] != existing["doctor_name"]
                        ):
                            self._send_json(403, {
                                "error": "Consultation belongs to another doctor"
                            })
                            return

                    conn.execute(
                        """
                        UPDATE consultations
                        SET status = %s
                        WHERE id = %s
                        """,
                        (new_status, consultation_id)
                    )

                row = existing

                date = row["date"] or ""
                time_value = row["time"] or ""
                doctor_name = row["doctor_name"] or "врач"

                consultation_push = {
                    "pending": (
                        "Запись обновлена",
                        f"Ваша запись к {doctor_name} на {date} в {time_value} "
                        "ожидает подтверждения."
                    ),
                    "confirmed": (
                        "Запись к врачу подтверждена",
                        f"Ваш приём у {doctor_name} {date} в {time_value} "
                        "подтверждён."
                    ),
                    "completed": (
                        "Приём завершён",
                        f"Приём у {doctor_name} {date} завершён. "
                        "Спасибо, что выбрали SALOMATI!"
                    ),
                    "cancelled": (
                        "Запись к врачу отменена",
                        f"Запись к {doctor_name} на {date} в {time_value} "
                        "отменена."
                    ),
                }

                title, body = consultation_push[new_status]

                send_push(
                    _tokens_for_users([row["user_id"]]),
                    title,
                    body,
                    {
                        "type": "consultation",
                        "event": "consultation_status",
                        "consultationId": consultation_id,
                        "status": new_status,
                        "screen": "consultations"
                    }
                )

                self._send_json(200, {
                    "ok": True,
                    "consultationId": consultation_id,
                    "status": new_status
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
