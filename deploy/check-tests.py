"""Bloquer une CI sans les rapports des intégrations Docker attendues."""
import argparse
from pathlib import Path
import xml.etree.ElementTree as ET

RACINE = Path(__file__).resolve().parents[1]
ATTENDUS = {
    "core": {"AuditPostgresIT", "PostgresSchemaIT"},
    "microservices": {"CatalogueIT", "PretIT", "NotificationIT", "FactureIT", "ConventionIT", "RM05Test"},
}


def verifier(module):
    requis = ATTENDUS[module]
    vus = set()
    total = 0
    racine = RACINE / module
    motif = "target/*-reports/TEST-*.xml" if module == "core" else "*/target/*-reports/TEST-*.xml"
    for rapport in sorted(racine.glob(motif)):
        suite = ET.parse(rapport).getroot()
        nom = suite.attrib["name"].rsplit(".", 1)[-1]
        tests = int(suite.attrib["tests"])
        if any(int(suite.attrib[cle]) for cle in ("failures", "errors", "skipped")) or tests == 0:
            raise SystemExit(f"Suite vide, ignorée ou en échec dans {rapport}")
        if nom in requis:
            vus.add(nom)
        total += tests
    if requis - vus:
        raise SystemExit("Intégrations manquantes dans " + module + " — " + ", ".join(sorted(requis - vus)))
    print(f"{module} — {total} tests réussis, dont les suites {', '.join(sorted(vus))}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("module", choices=ATTENDUS)
    verifier(parser.parse_args().module)
