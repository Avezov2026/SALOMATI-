
import sqlite3
from pathlib import Path

db = Path.home() / "Desktop" / "sakhovat_database"
backup = Path.home() / "Desktop" / "sakhovat_database_backup.sqlite"

phone = "+992988098881"

connection = sqlite3.connect(db)

# Создаём резервную копию базы со всеми актуальными данными
backup_connection = sqlite3.connect(backup)
connection.backup(backup_connection)
backup_connection.close()

# Назначаем администратором только твой аккаунт
cursor = connection.execute(
    "UPDATE users SET role = ? WHERE phone = ?",
    ("admin", phone)
)

connection.commit()

# Проверяем результат
user = connection.execute(
    "SELECT id, firstName, lastName, phone, role FROM users WHERE phone = ?",
    (phone,)
).fetchone()

print("Изменено строк:", cursor.rowcount)
print("Аккаунт:", user)
print("Резервная копия:", backup)

# Сохраняем изменения из WAL в основной файл
connection.execute("PRAGMA wal_checkpoint(TRUNCATE)")
connection.close()
