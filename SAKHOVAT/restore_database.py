
import subprocess
import sqlite3
from pathlib import Path

adb = str(Path.home() / "AppData/Local/Android/Sdk/platform-tools/adb.exe")
package = "com.sakhovat.pharmacy"

source = Path.home() / "Desktop" / "sakhovat_database"

# Удаляем старые временные файлы базы на телефоне
subprocess.run([
    adb, "shell", "run-as", package,
    "rm", "-f",
    "databases/sakhovat_database-wal",
    "databases/sakhovat_database-shm"
], check=True)

# Передаём проверенную базу на телефон
result = subprocess.run(
    [adb, "exec-in", "run-as", package,
     "sh", "-c", "cat > databases/sakhovat_database"],
    input=source.read_bytes(),
    capture_output=True
)

if result.returncode != 0:
    print("Ошибка переноса:", result.stderr.decode(errors="replace"))
    raise SystemExit(1)

# Проверяем базу непосредственно на телефоне
check = subprocess.run(
    [adb, "exec-out", "run-as", package,
     "cat", "databases/sakhovat_database"],
    capture_output=True,
    check=True
)

test_db = Path(__file__).with_name("phone_database_check.sqlite")
test_db.write_bytes(check.stdout)

connection = sqlite3.connect(test_db)
user = connection.execute(
    "SELECT phone, role FROM users WHERE id = 1"
).fetchone()

integrity = connection.execute("PRAGMA integrity_check").fetchone()[0]
connection.close()
test_db.unlink()

print("Проверка базы телефона:", integrity)
print("Аккаунт:", user)

if integrity == "ok" and user == ("+992988098881", "admin"):
    print("УСПЕХ! Администратор восстановлен на телефоне.")
else:
    print("Проверка не пройдена. Не запускай приложение.")
