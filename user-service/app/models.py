import enum
from datetime import datetime

from sqlalchemy import Boolean, Column, DateTime, Enum, ForeignKey, Integer, String
from sqlalchemy.orm import relationship

from .database import Base


class Role(str, enum.Enum):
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
    # F7 : reputation du conducteur
    reputation = Column(Integer, nullable=False, default=100, server_default="100")
    date_creation = Column(DateTime, nullable=False, default=datetime.now)

    preference = relationship(
        "PreferenceVoyage",
        back_populates="utilisateur",
        uselist=False,
        cascade="all, delete-orphan",
    )

    def peut_conduire(self) -> bool:
        return self.actif and self.role == Role.CONDUCTEUR


class PreferenceVoyage(Base):
    __tablename__ = "preferences_voyage"

    id = Column(Integer, primary_key=True, index=True)
    fumeur = Column(Boolean, nullable=False, default=False)
    animaux = Column(Boolean, nullable=False, default=False)
    musique = Column(Boolean, nullable=False, default=False)
    bavardage = Column(Boolean, nullable=False, default=False)
    utilisateur_id = Column(Integer, ForeignKey("utilisateurs.id"), nullable=False, unique=True)

    utilisateur = relationship("Utilisateur", back_populates="preference")

    def modifier(self, fumeur: bool, animaux: bool, musique: bool, bavardage: bool):
        self.fumeur = fumeur
        self.animaux = animaux
        self.musique = musique
        self.bavardage = bavardage


class ProcessedReputationEvent(Base):
    __tablename__ = "processed_reputation_events"

    event_id = Column(String(100), primary_key=True, nullable=False)
    conducteur_id = Column(Integer, nullable=False)
    processed_at = Column(DateTime, nullable=False, default=datetime.now)