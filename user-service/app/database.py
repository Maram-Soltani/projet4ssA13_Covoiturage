from sqlalchemy import create_engine
from sqlalchemy.orm import declarative_base, sessionmaker

# SQLite : aucun serveur a installer (fichier userdb.sqlite cree automatiquement).
DATABASE_URL = "sqlite:///./userdb.sqlite"
engine = create_engine(DATABASE_URL, connect_args={"check_same_thread": False})

# --- Variante MySQL (XAMPP) : pip install pymysql, puis ---
# DATABASE_URL = "mysql+pymysql://root:@localhost:3306/userdb"
# engine = create_engine(DATABASE_URL)   (creer la base userdb dans phpMyAdmin)

SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False)
Base = declarative_base()


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
