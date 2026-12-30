from datetime import datetime
from typing import Optional

from pydantic import BaseModel, ConfigDict, Field

from .models import Role


EMAIL_PATTERN = r"^[^@\s]+@[^@\s]+\.[^@\s]+$"


class PreferenceVoyageIn(BaseModel):
    fumeur: bool = False
    animaux: bool = False
    musique: bool = False
    bavardage: bool = False


# Alias, au cas où ce nom serait encore utilisé ailleurs
PreferenceVoyageCreate = PreferenceVoyageIn


class PreferenceVoyageOut(PreferenceVoyageIn):
    model_config = ConfigDict(from_attributes=True)

    id: int


class UtilisateurBase(BaseModel):
    nom: str
    prenom: str
    email: str = Field(pattern=EMAIL_PATTERN)
    telephone: Optional[str] = None
    role: Role


class UtilisateurCreate(UtilisateurBase):
    mot_de_passe: str = Field(min_length=6)


class UtilisateurUpdate(BaseModel):
    nom: Optional[str] = None
    prenom: Optional[str] = None
    email: Optional[str] = Field(default=None, pattern=EMAIL_PATTERN)
    telephone: Optional[str] = None
    actif: Optional[bool] = None


class UtilisateurOut(BaseModel):
    """Le hash du mot de passe n'est JAMAIS renvoye."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    nom: str
    prenom: str
    email: str
    telephone: Optional[str] = None
    role: Role
    actif: bool
    reputation: int = 100
    date_creation: datetime
    preference: Optional[PreferenceVoyageOut] = None


class LoginRequest(BaseModel):
    email: str
    mot_de_passe: str


class LoginResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"
    utilisateur: UtilisateurOut