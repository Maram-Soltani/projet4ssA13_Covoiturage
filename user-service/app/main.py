import logging
import os
from contextlib import asynccontextmanager
from typing import List

import py_eureka_client.eureka_client as eureka_client
from fastapi import Depends, FastAPI, HTTPException, Response
from fastapi.responses import JSONResponse
from sqlalchemy import text
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from . import models, schemas
from .database import Base, engine, get_db
from .security import hasher, verifier

APP_NAME = "user-service"
APP_VERSION = "1.0.0"
# Configurable pour lancer plusieurs instances : python run.py 8087 / python run.py 8088
PORT = int(os.getenv("PORT", "8087"))
HOST = os.getenv("HOST", "localhost")  # IP de la machine si les autres l'appellent
# Les DEUX instances Eureka (mettre l'IP de l'hebergeur si autre machine)
EUREKA_SERVERS = os.getenv(
    "EUREKA_SERVERS", "http://localhost:8761/eureka/,http://localhost:8762/eureka/"
)
EUREKA_ENABLED = os.getenv("EUREKA_ENABLED", "true").lower() == "true"

log = logging.getLogger("user-service")
logging.basicConfig(level=logging.INFO)
Base.metadata.create_all(bind=engine)


@asynccontextmanager
async def lifespan(app: FastAPI):
    if EUREKA_ENABLED:
        try:
            await eureka_client.init_async(
                eureka_server=EUREKA_SERVERS,
                app_name=APP_NAME,
                # instance_id unique par instance, sinon la 2e ecrase la 1re
                instance_id=f"{HOST}:{APP_NAME}:{PORT}",
                instance_host=HOST,
                instance_port=PORT,
                health_check_url=f"http://{HOST}:{PORT}/health",
                status_page_url=f"http://{HOST}:{PORT}/info",
                home_page_url=f"http://{HOST}:{PORT}/",
            )
            log.info("Enregistre dans Eureka (port %s)", PORT)
        except Exception as e:  # le service demarre meme si Eureka est arrete
            log.warning("Eureka indisponible : %s", e)
    yield
    if EUREKA_ENABLED:
        try:
            await eureka_client.stop_async()
        except Exception:
            pass


app = FastAPI(title="user-service", lifespan=lifespan)


# ------------------------- sante / info -------------------------
@app.get("/health")
def health(db: Session = Depends(get_db)):
    """Meme format que Spring Actuator : statut global + composants."""
    try:
        db.execute(text("SELECT 1"))
        db_status = {"status": "UP"}
    except Exception as e:
        db_status = {"status": "DOWN", "details": {"error": str(e)}}
    global_status = "UP" if db_status["status"] == "UP" else "DOWN"
    body = {"status": global_status, "components": {"db": db_status, "ping": {"status": "UP"}}}
    return JSONResponse(body, status_code=200 if global_status == "UP" else 503)


@app.get("/info")
def info():
    return {
        "app": {
            "name": APP_NAME,
            "version": APP_VERSION,
            "description": "Microservice de gestion des utilisateurs",
            "port": PORT,
            "team": "Nom de votre equipe",
        }
    }


# ------------------------- helpers -------------------------
def _get_user(db: Session, user_id: int) -> models.Utilisateur:
    user = db.get(models.Utilisateur, user_id)
    if not user:
        raise HTTPException(404, f"Utilisateur introuvable : {user_id}")
    return user


def _commit_email_unique(db: Session):
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(400, "Email deja utilise")


# ------------------------- Utilisateurs (CRUD) -------------------------
# inscrire() : void
@app.post("/users", response_model=schemas.UtilisateurOut, status_code=201)
def inscrire(data: schemas.UtilisateurCreate, db: Session = Depends(get_db)):
    user = models.Utilisateur(
        nom=data.nom,
        prenom=data.prenom,
        email=data.email,
        mot_de_passe_hash=hasher(data.mot_de_passe),
        telephone=data.telephone,
        role=data.role,
    )
    if data.preference:
        user.preference = models.PreferenceVoyage(**data.preference.model_dump())
    db.add(user)
    _commit_email_unique(db)
    db.refresh(user)
    return user


@app.get("/users", response_model=List[schemas.UtilisateurOut])
def lister_utilisateurs(db: Session = Depends(get_db)):
    return db.query(models.Utilisateur).all()


@app.get("/users/{user_id}", response_model=schemas.UtilisateurOut)
def consulter_utilisateur(user_id: int, db: Session = Depends(get_db)):
    return _get_user(db, user_id)


@app.put("/users/{user_id}", response_model=schemas.UtilisateurOut)
def modifier_utilisateur(
    user_id: int, data: schemas.UtilisateurUpdate, db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)
    user.nom, user.prenom = data.nom, data.prenom
    user.email, user.telephone = data.email, data.telephone
    user.role, user.actif = data.role, data.actif
    if data.mot_de_passe:
        user.mot_de_passe_hash = hasher(data.mot_de_passe)
    _commit_email_unique(db)
    db.refresh(user)
    return user


@app.delete("/users/{user_id}", status_code=204)
def supprimer_utilisateur(user_id: int, db: Session = Depends(get_db)):
    db.delete(_get_user(db, user_id))  # supprime aussi sa preference (composition)
    db.commit()
    return Response(status_code=204)


# ------------------------- methodes du diagramme -------------------------
# seConnecter() : String
@app.post("/users/login")
def se_connecter(data: schemas.LoginRequest, db: Session = Depends(get_db)):
    user = db.query(models.Utilisateur).filter_by(email=data.email).first()
    if not user or not verifier(data.mot_de_passe, user.mot_de_passe_hash):
        raise HTTPException(401, "Email ou mot de passe incorrect")
    if not user.actif:
        raise HTTPException(403, "Compte desactive")
    return {"message": "Connexion reussie", "utilisateurId": user.id, "role": user.role}


# desactiver() : void
@app.put("/users/{user_id}/desactiver", response_model=schemas.UtilisateurOut)
def desactiver(user_id: int, db: Session = Depends(get_db)):
    user = _get_user(db, user_id)
    user.actif = False
    db.commit()
    db.refresh(user)
    return user


# peutConduire() : boolean  (appele par les autres services, ex. Vehicule)
@app.get("/users/{user_id}/peut-conduire")
def peut_conduire(user_id: int, db: Session = Depends(get_db)):
    return {"utilisateurId": user_id, "peutConduire": _get_user(db, user_id).peut_conduire()}


# ------------------------- PreferenceVoyage -------------------------
@app.get("/users/{user_id}/preference", response_model=schemas.PreferenceVoyageOut)
def consulter_preference(user_id: int, db: Session = Depends(get_db)):
    user = _get_user(db, user_id)
    if not user.preference:
        raise HTTPException(404, "Cet utilisateur n'a pas de preference de voyage")
    return user.preference


# modifier() : void  (cree la preference si elle n'existe pas encore : 0..1)
@app.put("/users/{user_id}/preference", response_model=schemas.PreferenceVoyageOut)
def modifier_preference(
    user_id: int, data: schemas.PreferenceVoyageIn, db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)
    if user.preference:
        user.preference.modifier(**data.model_dump())
    else:
        user.preference = models.PreferenceVoyage(**data.model_dump())
    db.commit()
    db.refresh(user)
    return user.preference


@app.delete("/users/{user_id}/preference", status_code=204)
def supprimer_preference(user_id: int, db: Session = Depends(get_db)):
    user = _get_user(db, user_id)
    if not user.preference:
        raise HTTPException(404, "Cet utilisateur n'a pas de preference de voyage")
    user.preference = None  # delete-orphan
    db.commit()
    return Response(status_code=204)
