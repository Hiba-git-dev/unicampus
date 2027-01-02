"""Couverture des modules Spring, y compris les classes sans test direct."""
from pathlib import Path
import subprocess
import sys
import xml.etree.ElementTree as xml

racine = Path(__file__).resolve().parents[1] / "microservices"
modules = xml.parse(racine / "pom.xml").findall("{*}modules/{*}module")
dossiers = [racine / m.text / "target" for m in modules]
donnees = [d / "jacoco.exec" for d in dossiers if (d / "jacoco.exec").is_file()]
if not donnees:
    sys.exit("Aucune donnée JaCoCo après verify")

sortie = racine / "target/site/jacoco"
sortie.mkdir(parents=True, exist_ok=True)
rapport = sortie / "jacoco.xml"
commande = ["java", "-jar", sys.argv[1], "report", *donnees]
for dossier in dossiers:
    if not any((dossier / "classes").rglob("*.class")):
        sys.exit(f"Classes absentes pour {dossier.parent.name}")
    commande.extend(["--classfiles", dossier / "classes",
                     "--sourcefiles", dossier.parent / "src/main/java"])
subprocess.run([*commande, "--xml", rapport, "--html", sortie], check=True)
compteur = xml.parse(rapport).find("counter[@type='LINE']")
couvert = int(compteur.attrib["covered"])
total = couvert + int(compteur.attrib["missed"])
if not total:
    sys.exit("Rapport vide")
print(f"Microservices, {couvert}/{total} lignes couvertes ({couvert / total:.2%})")
if couvert * 100 < total * 60:
    sys.exit("Couverture inférieure à 60 %")
