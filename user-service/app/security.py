import hashlib
import hmac
import secrets


def hasher(mot_de_passe: str) -> str:
    """PBKDF2-SHA256 avec sel aleatoire. Format : sel$hash (hexa)."""
    sel = secrets.token_hex(16)
    h = hashlib.pbkdf2_hmac("sha256", mot_de_passe.encode(), bytes.fromhex(sel), 100_000)
    return f"{sel}${h.hex()}"


def verifier(mot_de_passe: str, stocke: str) -> bool:
    sel, h = stocke.split("$", 1)
    calcule = hashlib.pbkdf2_hmac(
        "sha256", mot_de_passe.encode(), bytes.fromhex(sel), 100_000
    )
    return hmac.compare_digest(calcule.hex(), h)
