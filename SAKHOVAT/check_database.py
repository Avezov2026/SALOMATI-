
import sqlite3

db = r"C:\Users\user\Desktop\sakhovat_database"

connection = sqlite3.connect(db)
cursor = connection.cursor()

cursor.execute("""
    SELECT id, firstName, lastName, phone, role
    FROM users
""")

print("\n=== АККАУНТЫ SALOMATI ===")

for user in cursor.fetchall():
    print(user)

connection.close()
