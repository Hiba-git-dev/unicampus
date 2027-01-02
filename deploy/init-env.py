"""Crée un .env local sans afficher ni écraser les secrets existants."""
import secrets
from pathlib import Path

root = Path(__file__).resolve().parent.parent
with (root / ".env").open("x", encoding="utf8") as cible:
    for ligne in (root / ".env.example").read_text(encoding="utf8").splitlines():
        cle, valeur = ligne.split("=", 1)
        if valeur.startswith("changez-moi"):
            valeur = secrets.token_hex(24)
        print(f"{cle}={valeur}", file=cible)
