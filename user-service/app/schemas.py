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


class PreferenceVoyageOut(PreferenceVoyageIn):
    model_config = ConfigDict(from_attributes=True)
    id: int


class UtilisateurCreate(BaseModel):
    nom: str = Field(min_length=1, max_length=100)
    prenom: str = Field(min_length=1, max_length=100)
    email: str = Field(pattern=EMAIL_PATTERN)
    mot_de_passe: str = Field(min_length=6)
    telephone: Optional[str] = None
    role: Role = Role.PASSAGER
    preference: Optional[PreferenceVoyageIn] = None


class UtilisateurUpdate(BaseModel):
    nom: str = Field(min_length=1, max_length=100)
    prenom: str = Field(min_length=1, max_length=100)
    email: str = Field(pattern=EMAIL_PATTERN)
    telephone: Optional[str] = None
    role: Role = Role.PASSAGER
    actif: bool = True
    # Optionnel : si absent, le mot de passe actuel est conserve
    mot_de_passe: Optional[str] = Field(default=None, min_length=6)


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
    date_creation: datetime
    preference: Optional[PreferenceVoyageOut] = None


class LoginRequest(BaseModel):
    email: str
    mot_de_passe: str
