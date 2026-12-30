
import logging
import os
from contextlib import asynccontextmanager
from typing import List
from .consumer import start_consumer, stop_consumer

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

PORT = int(os.getenv("PORT", "8087"))
HOST = os.getenv("HOST", "localhost")

EUREKA_SERVERS = os.getenv(
    "EUREKA_SERVERS",
    "http://localhost:8761/eureka/"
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
                instance_id=f"{HOST}:{APP_NAME}:{PORT}",
                instance_host=HOST,
                instance_port=PORT,
                health_check_url=f"http://{HOST}:{PORT}/health",
                status_page_url=f"http://{HOST}:{PORT}/info",
                home_page_url=f"http://{HOST}:{PORT}/",
            )
            log.info("Enregistre dans Eureka (port %s)", PORT)
        except Exception as e:
            log.warning("Eureka indisponible : %s", e)

    start_consumer()
    yield
    stop_consumer()
    if EUREKA_ENABLED:
        try:
            await eureka_client.stop_async()
        except Exception:
            pass


from .auth import securiser
app = FastAPI(dependencies=[Depends(securiser)], title="user-service", lifespan=lifespan)


# -------------------------
# Sante / Info
# -------------------------

@app.get("/health")
def health(db: Session = Depends(get_db)):
    try:
        db.execute(text("SELECT 1"))
        db_status = {"status": "UP"}
    except Exception as e:
        db_status = {"status": "DOWN", "details": {"error": str(e)}}

    global_status = "UP" if db_status["status"] == "UP" else "DOWN"

    body = {
        "status": global_status,
        "components": {
            "db": db_status,
            "ping": {"status": "UP"}
        }
    }

    return JSONResponse(
        body,
        status_code=200 if global_status == "UP" else 503
    )


@app.get("/info")
def info():
    return {
        "app": {
            "name": APP_NAME,
            "version": APP_VERSION,
            "description": "Microservice de gestion des utilisateurs",
            "port": PORT,
            "team": "Nom de votre equipe"
        }
    }


# -------------------------
# Helpers
# -------------------------

def _get_user(db: Session, user_id: int) -> models.Utilisateur:
    user = db.get(models.Utilisateur, user_id)

    if not user:
        raise HTTPException(
            status_code=404,
            detail=f"Utilisateur introuvable : {user_id}"
        )

    return user


def _commit_email_unique(db: Session):
    try:
        db.commit()
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=409,
            detail="Email deja utilise"
        )


# -------------------------
# Utilisateurs CRUD
# -------------------------

@app.post(
    "/users",
    response_model=schemas.UtilisateurOut,
    status_code=201,
    tags=["Users"]
)
def inscrire(
        data: schemas.UtilisateurCreate,
        db: Session = Depends(get_db)
):
    existing_user = (
        db.query(models.Utilisateur)
        .filter(models.Utilisateur.email == data.email)
        .first()
    )

    if existing_user:
        raise HTTPException(
            status_code=409,
            detail="Email deja utilise"
        )

    user = models.Utilisateur(
        nom=data.nom,
        prenom=data.prenom,
        email=data.email,
        mot_de_passe_hash=hasher(data.mot_de_passe),
        telephone=data.telephone,
        role=data.role,
        actif=True
    )

    preference = getattr(data, "preference", None)
    if preference:
        user.preference = models.PreferenceVoyage(
            **preference.model_dump()
    )

    db.add(user)

    try:
        db.commit()
        db.refresh(user)
    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=409,
            detail="Email deja utilise"
        )

    return user


@app.get("/users", response_model=List[schemas.UtilisateurOut])
def lister_utilisateurs(db: Session = Depends(get_db)):
    return db.query(models.Utilisateur).all()


@app.get("/users/{user_id}", response_model=schemas.UtilisateurOut)
def consulter_utilisateur(
        user_id: int,
        db: Session = Depends(get_db)
):
    return _get_user(db, user_id)


@app.put("/users/{user_id}", response_model=schemas.UtilisateurOut)
def modifier_utilisateur(
        user_id: int,
        data: schemas.UtilisateurUpdate,
        db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)

    user.nom = data.nom
    user.prenom = data.prenom
    user.email = data.email
    user.telephone = data.telephone
    user.role = data.role
    user.actif = data.actif

    if data.mot_de_passe:
        user.mot_de_passe_hash = hasher(data.mot_de_passe)

    _commit_email_unique(db)
    db.refresh(user)

    return user


@app.delete("/users/{user_id}", status_code=204)
def supprimer_utilisateur(
        user_id: int,
        db: Session = Depends(get_db)
):
    db.delete(_get_user(db, user_id))
    db.commit()

    return Response(status_code=204)


# -------------------------
# Connexion
# -------------------------

@app.post("/users/login")
def se_connecter(
        data: schemas.LoginRequest,
        db: Session = Depends(get_db)
):
    user = (
        db.query(models.Utilisateur)
        .filter_by(email=data.email)
        .first()
    )

    if not user or not verifier(
            data.mot_de_passe,
            user.mot_de_passe_hash
    ):
        raise HTTPException(
            status_code=401,
            detail="Email ou mot de passe incorrect"
        )

    if not user.actif:
        raise HTTPException(
            status_code=403,
            detail="Compte desactive"
        )

    return {
        "message": "Connexion reussie",
        "utilisateurId": user.id,
        "role": user.role
    }


# -------------------------
# Desactivation
# -------------------------

@app.put(
    "/users/{user_id}/desactiver",
    response_model=schemas.UtilisateurOut
)
def desactiver(
        user_id: int,
        db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)
    user.actif = False

    db.commit()
    db.refresh(user)

    return user


# -------------------------
# Reputation conducteur
# -------------------------

@app.patch("/users/{user_id}/reputation", tags=["Users"])
def diminuer_reputation(
        user_id: int,
        db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)

    user.reputation = max(0, user.reputation - 5)

    db.commit()
    db.refresh(user)

    return {
        "utilisateurId": user.id,
        "reputation": user.reputation,
        "message": "Reputation diminuee de 5 points"
    }


# -------------------------
# Peut conduire
# -------------------------

@app.get("/users/{user_id}/peut-conduire")
def peut_conduire(
        user_id: int,
        db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)

    return {
        "utilisateurId": user_id,
        "peutConduire": user.peut_conduire()
    }


# -------------------------
# Preference Voyage
# -------------------------

@app.get(
    "/users/{user_id}/preference",
    response_model=schemas.PreferenceVoyageOut
)
def consulter_preference(
        user_id: int,
        db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)

    if not user.preference:
        raise HTTPException(
            status_code=404,
            detail="Cet utilisateur n'a pas de preference de voyage"
        )

    return user.preference


@app.put(
    "/users/{user_id}/preference",
    response_model=schemas.PreferenceVoyageOut
)
def modifier_preference(
        user_id: int,
        data: schemas.PreferenceVoyageIn,
        db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)

    if user.preference:
        user.preference.modifier(**data.model_dump())
    else:
        user.preference = models.PreferenceVoyage(
            **data.model_dump()
        )

    db.commit()
    db.refresh(user)

    return user.preference


@app.delete("/users/{user_id}/preference", status_code=204)
def supprimer_preference(
        user_id: int,
        db: Session = Depends(get_db)
):
    user = _get_user(db, user_id)

    if not user.preference:
        raise HTTPException(
            status_code=404,
            detail="Cet utilisateur n'a pas de preference de voyage"
        )

    user.preference = None
    db.commit()

    return Response(status_code=204)