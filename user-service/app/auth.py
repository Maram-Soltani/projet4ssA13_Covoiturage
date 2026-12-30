import os
import jwt
from fastapi import Depends, HTTPException, Request
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

ISSUER = os.getenv("KEYCLOAK_ISSUER_URI", "http://localhost:8180/realms/covoiturage")
JWKS_URI = os.getenv("KEYCLOAK_JWK_URI", ISSUER + "/protocol/openid-connect/certs")
PUBLIC = {("GET", "/health"), ("GET", "/info"), ("POST", "/users"), ("POST", "/users/login")}
bearer = HTTPBearer(auto_error=False)
jwks = jwt.PyJWKClient(JWKS_URI)

def securiser(request: Request, cred: HTTPAuthorizationCredentials = Depends(bearer)):
    if (request.method, request.url.path) in PUBLIC:
        return
    if cred is None:
        raise HTTPException(401, "Jeton manquant")
    try:
        cle = jwks.get_signing_key_from_jwt(cred.credentials).key
        claims = jwt.decode(cred.credentials, cle, algorithms=["RS256"], issuer=ISSUER,
                            options={"require": ["exp", "iss"], "verify_aud": False})
    except jwt.PyJWTError:
        raise HTTPException(401, "Jeton invalide")
    roles = claims.get("realm_access", {}).get("roles", [])
    if request.method == "DELETE" and not request.url.path.endswith("/preference") and "ADMIN" not in roles:
        raise HTTPException(403, "Role ADMIN requis")
