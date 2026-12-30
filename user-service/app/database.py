import os

from sqlalchemy import create_engine
from sqlalchemy.orm import declarative_base, sessionmaker

# MariaDB dans Docker (DATABASE_URL), SQLite par defaut en local
DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./userdb.sqlite")
options = {"check_same_thread": False} if DATABASE_URL.startswith("sqlite") else {}
engine = create_engine(DATABASE_URL, connect_args=options)

SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False)
Base = declarative_base()


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
