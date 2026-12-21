"""Lancer une instance :  python run.py 8087   puis dans un 2e terminal :  python run.py 8088"""
import os
import sys

port = sys.argv[1] if len(sys.argv) > 1 else "8087"
os.environ["PORT"] = port  # lu par app/main.py pour s'enregistrer avec le bon port

import uvicorn  # noqa: E402

if __name__ == "__main__":
    uvicorn.run("app.main:app", host="0.0.0.0", port=int(port))
