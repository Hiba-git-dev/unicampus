"""Parcours OIDC sur les comptes fictifs d'une pile de test locale."""
import os
from playwright.sync_api import sync_playwright, expect

base = "https://localhost:8443/core/"
with sync_playwright() as p:
    navigateur = p.chromium.launch(channel="chrome", headless=True)
    page = navigateur.new_page(ignore_https_errors=True, locale="fr-FR")
    # Conserver uniquement le statut et le chemin, sans code, état ou jeton OIDC.
    from urllib.parse import urlsplit
    def navigation(response):
        if response.request.resource_type == "document":
            print(response.status, urlsplit(response.url).path, flush=True)
    page.on("response", navigation)
    page.goto(base)
    page.wait_for_url("http://localhost:8180/realms/unicampus/**")
    page.locator("#username").fill("etudiant1@unicampus.test")
    page.locator("#password").fill(os.environ["DEMO_PASSWORD"])
    page.locator("#kc-login").click()
    page.wait_for_url(base + "**")
    expect(page.locator("main")).to_contain_text("etudiant1@unicampus.test")
    # Une session de navigation ne remplace jamais le Bearer des API.
    assert page.request.get(base + "api/v1/etudiants/1", max_redirects=0).status == 401
    assert page.request.post(base + "deconnexion", max_redirects=0).status == 403
    assert page.request.get(base + "notes?etudiantId=2").status == 403
    dossier = page.request.get(base + "dossier?etudiantId=1", max_redirects=0)
    assert dossier.status == 200, f"Dossier personnel HTTP {dossier.status}"
    assert page.request.get(base + "interne/metrics", max_redirects=0).status == 403
    assert "frame-ancestors 'none'" in dossier.headers["content-security-policy"]
    assert "nosniff" in dossier.headers["x-content-type-options"].lower()
    assert "DENY" in dossier.headers["x-frame-options"].upper()
    assert "max-age=31536000" in dossier.headers["strict-transport-security"]
    cookies = {c["name"]: c for c in page.context.cookies(base)}
    for nom in ("JSESSIONID", "SESSION"):
        assert cookies[nom]["secure"] and cookies[nom]["httpOnly"]
        assert cookies[nom]["sameSite"] in ("Lax", "Strict")
    page.locator('form[action$="/deconnexion"] button').click()
    # Keycloak peut demander une confirmation en l'absence de id_token_hint.
    if page.locator("#kc-logout").count():
        page.locator("#kc-logout").click()
    page.goto(base)
    expect(page.locator("#kc-login")).to_be_visible()
    navigateur.close()
print("Connexion, rôles, route interne, en-têtes, cookies, CSRF et déconnexion vérifiés.")
