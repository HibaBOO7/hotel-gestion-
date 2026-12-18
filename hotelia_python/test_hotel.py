"""Integration tests against a new disposable MySQL data directory only."""

from pathlib import Path
from contextlib import contextmanager
import subprocess, tempfile, secrets, time, socket, os
from concurrent.futures import ThreadPoolExecutor
from datetime import date, timedelta
from unittest.mock import patch
import tkinter as tk
import pymysql
from hotel import Hotel, connect, totals, pdf
from app import App, PAGES
import reports

ROOT = Path(__file__).resolve().parents[1]


@contextmanager
def isolated():
    server = Path(
        os.environ.get(
            "MYSQLD", r"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe"
        )
    )
    with tempfile.TemporaryDirectory(prefix="hotelia-") as folder:
        base = [
            str(server),
            "--no-defaults",
            "--basedir=" + str(server.parent.parent),
            "--datadir=" + folder,
            "--mysqlx=0",
            "--console",
        ]
        with socket.socket() as s:
            s.bind(("127.0.0.1", 0))
            port = s.getsockname()[1]
        subprocess.run(base + ["--initialize-insecure"], check=True, timeout=90)
        pw = secrets.token_hex(20) + "Z!"
        rootpw = secrets.token_hex(20) + "X!"
        init = Path(folder) / "init.sql"
        init.write_text(
            f"ALTER USER 'root'@'localhost' IDENTIFIED BY '{rootpw}';\n",
            encoding="ascii",
        )
        proc = subprocess.Popen(
            base
            + ["--bind-address=127.0.0.1", f"--port={port}", "--init-file=" + str(init)]
        )
        db = None
        try:
            for _ in range(120):
                if proc.poll() != None:
                    raise RuntimeError("Test server failed")
                try:
                    db = pymysql.connect(
                        host="127.0.0.1",
                        port=port,
                        user="root",
                        password=rootpw,
                        autocommit=True,
                        charset="utf8mb4",
                    )
                    break
                except pymysql.OperationalError:
                    time.sleep(0.25)
            assert db
            with db.cursor() as c:
                c.execute("SELECT @@datadir")
                assert Path(c.fetchone()[0]).resolve() == Path(folder).resolve()
                for name in ("schema", "seed"):
                    for sql in (
                        (ROOT / "database" / f"{name}.sql")
                        .read_text(encoding="utf-8-sig")
                        .split(";")
                    ):
                        if sql.strip():
                            c.execute(sql)
                c.execute("CREATE USER 'hotelia'@'localhost' IDENTIFIED BY %s", (pw,))
                c.execute(
                    "GRANT SELECT, INSERT, UPDATE, DELETE ON hotel_management.* TO 'hotelia'@'localhost'"
                )
            yield port, pw, Path(folder)
        finally:
            if db:
                try:
                    db.query("SHUTDOWN")
                except pymysql.Error:
                    pass
                db.close()
            try:
                proc.wait(timeout=10)
            except subprocess.TimeoutExpired:
                proc.terminate()
                proc.wait()


def reject(fn, *args, **kwargs):
    try:
        fn(*args, **kwargs)
    except ValueError:
        return
    raise AssertionError("Expected refusal")


def run(port, pw, tmp):
    h = Hotel(connect(pw, port))
    reject(h.login, "admin@hotelia.ma", "incorrect")
    h.login("accueil@hotelia.ma", "Hotelia!2026")
    reject(h.save, "parametre", {}, 1)
    reject(h.month, date.today())
    h.login("admin@hotelia.ma", "Hotelia!2026")
    assert [
        len(h.rows("SELECT id FROM " + t)) for t in ["reservation", "parc", "facture"]
    ] == [60, 30, 30]
    print("PASS login, permissions, demo counts")
    a = date.today()
    b = a + timedelta(days=1)
    client = dict(
        cin_passeport="TEST123",
        nom="Test",
        prenom="Alice",
        telephone="0600000000",
        actif=1,
    )
    cid = h.save("client", client)
    h.save("client", dict(client, prenom="Anne"), cid)
    room = next(
        x["id"]
        for x in h.available(a, b, 1)
        if h.one("SELECT disponibilite FROM parc WHERE id=%s", x["id"])["disponibilite"]
        == "Disponible"
    )
    from decimal import Decimal

    leap = date((a.year // 4 + 1) * 4, 2, 28)
    assert len(h.month(leap)) == 29
    reject(h.available, a, a, 1)
    reject(h.quote, a, b, 1000, room)
    cat = h.save(
        "categorie_chambre", dict(nom="Test saison", capacite=2, prix_base=450)
    )
    extra = h.save(
        "chambre",
        dict(
            numero="TEST99", etage=1, mise_en_service=a, etat="PRETE", categorie_id=cat
        ),
    )
    day = timedelta(days=1)
    rate = h.save(
        "tarif_saisonnier",
        dict(
            categorie_id=cat,
            nom_saison="Test",
            date_debut=leap + day,
            date_fin=leap + 2 * day,
            prix_nuit="562.50",
        ),
    )
    maintenance = h.save(
        "maintenance",
        dict(
            chambre_id=extra,
            date_debut=leap + 2 * day,
            date_fin=leap + 3 * day,
            motif="Test",
        ),
    )
    nights, info = h.quote(leap, leap + 2 * day, 2, extra)
    assert len(nights) == 2 and info["nuits"] == Decimal("1012.50")
    assert totals(dict(info, prestations=150, verse=300)) == (
        Decimal("116.25"),
        Decimal("1278.75"),
        Decimal("978.75"),
    )
    reject(h.quote, leap, leap + 3 * day, 1, extra)
    assert h.month(leap + 2 * day)[0]["offre"] == h.month(leap)[-1]["offre"] - 1
    for t, k in [
        ("maintenance", maintenance),
        ("tarif_saisonnier", rate),
        ("chambre", extra),
        ("categorie_chambre", cat),
    ]:
        h.save(t, {}, k, True)
    print(
        "PASS seasonal quote, adjacent dates, capacity, leap month, maintenance and tax"
    )
    args = (a, b, 1, room)
    q = h.quote(*args)
    book = (*args, cid, "CONFIRMEE", "", 10, "CARTE", q)
    key = h.book(*book)
    reject(h.book, *book)
    reject(
        h.save,
        "maintenance",
        dict(chambre_id=room, date_debut=a, date_fin=b, motif="Test"),
    )
    h.act(key, "arriver")
    reject(h.act, key, "arriver")
    reject(h.act, key, "annuler")
    h.act(key, "service", service=1, expected=75, quantity=2)
    line = h.one(
        "SELECT id FROM consommation WHERE sejour_id=%s", h.dossier(key)["sejour_id"]
    )
    h.act(key, "service", correction=line["id"], quantity=1)
    r = h.dossier(key)
    assert r["prestations"] == 75
    due = totals(r)[2]
    reject(h.act, key, "partir", due + 1, expected=r)
    assert h.dossier(key) == r
    h.act(key, "partir", due - 1, expected=r)
    h.act(key, "payer", 1)
    assert (
        h.one("SELECT statut FROM facture WHERE sejour_id=%s", r["sejour_id"])["statut"]
        == "PAYEE"
    )
    h.clean(room)
    path = tmp / "invoice.pdf"
    pdf(path, h.note(key))
    assert path.read_bytes().startswith(b"%PDF") and path.stat().st_size > 1000
    print("PASS stay, services, overpayment rollback, checkout, payment, PDF")
    future = (a + timedelta(days=80), a + timedelta(days=82), 1, room)
    q = h.quote(*future)

    def attempt(_):
        other = Hotel(connect(pw, port))
        try:
            other.login("admin@hotelia.ma", "Hotelia!2026")
            return other.book(*future, cid, "EN_ATTENTE", "", 10, "CARTE", q)
        except ValueError:
            return 0
        finally:
            other.db.close()

    with ThreadPoolExecutor(2) as pool:
        ids = list(pool.map(attempt, range(2)))
    assert ids.count(0) == 1
    key = max(ids)
    h.book(*future, cid, "CONFIRMEE", "", 0, "CARTE", h.quote(*future, key), key)
    h.act(key, "annuler")
    assert not h.dossier(key)["verse"]
    h.save("client", {}, cid, True)
    print("PASS concurrent booking, edit, refund, archive")
    h.db.close()
    root = tk.Tk()
    root.withdraw()
    app = App(root, port)
    try:
        for email in ("admin", "accueil"):
            for field, value in zip(
                app.inputs, [pw, email + "@hotelia.ma", "Hotelia!2026"]
            ):
                field.delete(0, "end")
                field.insert(0, value)
            app.login()
            for page in PAGES:
                if not app.admin and page in (
                    "Tableau de bord",
                    "Équipe",
                    "Paramètres",
                ):
                    continue
                app.show(page)
                root.update()
                if page == "Tableau de bord":
                    reports.dashboard(app, app.h.month(date.today())).destroy()
                if page in ("Clients", "Chambres"):
                    app.grid.selection_set("0")
                    (reports.cards if page == "Chambres" else reports.history)(app)
                    root.update()
                    for win in root.winfo_children():
                        if isinstance(win, tk.Toplevel):
                            win.destroy()
                if page == "Planning":
                    app.monthly = True
                    app.show(page)
                    assert len(app.grid["columns"]) >= 29
                if page in ("Séjours", "Consommations", "Paiements"):
                    app.grid.selection_set("0")
                    assert app.h.note(app.key())
                assert app.grid.get_children() or page in ("Maintenance", "Tarifs")
            app.show("Factures")
            app.grid.selection_set("0")
            with patch(
                "app.filedialog.asksaveasfilename", return_value=str(tmp / "gui.pdf")
            ):
                app.export(False)
            assert (tmp / "gui.pdf").exists()
            app.login_screen()
        print(
            "PASS Tk login, all permitted pages, invoice export and logout for both roles"
        )
    finally:
        app.close()


if __name__ == "__main__":
    with isolated() as settings:
        run(*settings)
    print("ALL PASSED - temporary MySQL removed")
