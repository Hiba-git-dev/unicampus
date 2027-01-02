"""D-08. Génère le fichier autonome sans résoudre les secrets de .env."""
from pathlib import Path
import re
import sys

racine = Path(__file__).resolve().parent.parent
source = (racine / "docker-compose.yml").read_text(encoding="utf8")
sortie = racine / "docker-compose.prod.yml"
modele = r"^  ([a-z-]+):\n    build:(?: ./core\n|\n      context: ./microservices\n      dockerfile: [^\n]+\n)"
texte, nombre = re.subn(modele, r"  \1:\n    image: ghcr.io/hiba-git-dev/unicampus/\1:${VERSION:?Indiquer un tag ou SHA publie}\n",
                        source, flags=re.MULTILINE)
assert nombre == 9 and "build:" not in texte
texte = "# Généré par deploy/compose-prod.py. Ne pas modifier directement.\n" + texte
if "--check" in sys.argv:
    if texte != sortie.read_text(encoding="utf8"):
        sys.exit("Relancer python deploy/compose-prod.py")
else:
    sortie.write_text(texte, encoding="utf8")
