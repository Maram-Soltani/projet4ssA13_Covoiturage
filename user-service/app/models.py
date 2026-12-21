import enum
from datetime import datetime

from sqlalchemy import Boolean, Column, DateTime, Enum, ForeignKey, Integer, String
from sqlalchemy.orm import relationship

from .database import Base


class Role(str, enum.Enum):
    """<<enumeration>> Role du diagramme."""
    PASSAGER = "PASSAGER"
    CONDUCTEUR = "CONDUCTEUR"
    ADMIN = "ADMIN"


class Utilisateur(Base):
    __tablename__ = "utilisateurs"

    id = Column(Integer, primary_key=True, index=True)
    nom = Column(String(100), nullable=False)
    prenom = Column(String(100), nullable=False)
    email = Column(String(150), unique=True, nullable=False)
    mot_de_passe_hash = Column(String(255), nullable=False)
    telephone = Column(String(30))
    role = Column(Enum(Role), nullable=False, default=Role.PASSAGER)
    actif = Column(Boolean, nullable=False, default=True)
    date_creation = Column(DateTime, nullable=False, default=datetime.now)

    # Composition 1 --> 0..1 : la preference n'existe pas sans l'utilisateur
    preference = relationship(
        "PreferenceVoyage",
        back_populates="utilisateur",
        uselist=False,
        cascade="all, delete-orphan",
    )

    # + peutConduire() : boolean
    def peut_conduire(self) -> bool:
        return self.actif and self.role == Role.CONDUCTEUR


class PreferenceVoyage(Base):
    __tablename__ = "preferences_voyage"

    id = Column(Integer, primary_key=True, index=True)
    fumeur = Column(Boolean, nullable=False, default=False)
    animaux = Column(Boolean, nullable=False, default=False)
    musique = Column(Boolean, nullable=False, default=False)
    bavardage = Column(Boolean, nullable=False, default=False)
    utilisateur_id = Column(
        Integer, ForeignKey("utilisateurs.id"), nullable=False, unique=True
    )

    utilisateur = relationship("Utilisateur", back_populates="preference")

    # + modifier() : void
    def modifier(self, fumeur: bool, animaux: bool, musique: bool, bavardage: bool):
        self.fumeur, self.animaux = fumeur, animaux
        self.musique, self.bavardage = musique, bavardage
