from db import get_connection

def init_db():
    with open("schema.sql", encoding="utf-8") as f:
        sql = f.read()
    with get_connection() as conn:
        with conn.cursor() as cur:
            cur.execute(sql)
    print("Tables créées")
    pass

if __name__ == "__main__":
    init_db()
