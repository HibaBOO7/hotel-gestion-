import re
from contextlib import contextmanager
from datetime import date, timedelta
from decimal import Decimal as D, ROUND_HALF_UP
from uuid import uuid4
import bcrypt
import pymysql

FIELDS = {
    "client": "cin_passeport nom prenom telephone email adresse nationalite actif",
    "chambre": "numero etage mise_en_service etat categorie_id",
    "categorie_chambre": "nom description capacite prix_base equipements",
    "tarif_saisonnier": "categorie_id nom_saison date_debut date_fin prix_nuit",
    "maintenance": "chambre_id date_debut date_fin motif",
    "service": "nom categorie description prix_unitaire actif",
    "utilisateur": "nom prenom email role actif mot_de_passe",
    "parametre": "nom contact devise taxe",
}
OPEN = "('EN_ATTENTE','CONFIRMEE','EN_COURS')"


def require(ok, message):
    if not ok:
        raise ValueError(message)


def ref(prefix):
    return prefix + "-" + uuid4().hex[:14].upper()


def money(value):
    amount = D(str(value).replace(",", "."))
    require(
        amount.is_finite() and amount >= 0 and amount == amount.quantize(D(".01")),
        "Montant invalide",
    )
    return amount


def totals(r):
    base = r["nuits"] + r["prestations"]
    tax = (base * r["taxe"] / 100).quantize(D(".01"), ROUND_HALF_UP)
    return tax, base + tax, base + tax - r["verse"]


def connect(password, port=3306):
    return pymysql.connect(
        host="127.0.0.1",
        port=port,
        user="hotelia",
        password=password,
        database="hotel_management",
        charset="utf8mb4",
        cursorclass=pymysql.cursors.DictCursor,
        autocommit=True,
        connect_timeout=4,
        read_timeout=15,
        init_command="SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED",
    )


class Hotel:
    def __init__(self, db):
        self.db = db
        self.uid = None

    def rows(self, sql, *args):
        with self.db.cursor() as c:
            c.execute(sql, args or None)
            return list(c.fetchall())

    def one(self, sql, *args):
        rows = self.rows(sql, *args)
        require(len(rows) == 1, "Fiche absente ou inactive")
        return rows[0]

    def write(self, sql, *args):
        with self.db.cursor() as c:
            c.execute(sql, args)
            return c.lastrowid

    def login(self, email, password):
        self.uid = None
        users = self.rows(
            "SELECT * FROM utilisateur WHERE email=%s AND actif", email.strip()
        )
        require(
            users
            and len(password.encode()) <= 72
            and bcrypt.checkpw(password.encode(), users[0]["mot_de_passe"].encode()),
            "Identifiants incorrects",
        )
        self.uid = users[0]["id"]
        self.role = users[0]["role"]
        return self.access()

    def access(self, admin=False):
        u = self.one(
            "SELECT prenom,role FROM utilisateur WHERE id=%s AND actif", self.uid
        )
        require(
            not admin or u["role"] == "ADMINISTRATEUR", "Accès réservé à la direction"
        )
        require(u["role"] == self.role, "Vos droits ont changé. Reconnectez-vous.")
        return u

    @contextmanager
    def transaction(self, admin=False):
        self.db.begin()
        try:
            # Serialize hotel writes, including quotes and changes to seasonal prices.
            self.one("SELECT id FROM parametre WHERE id=1 FOR UPDATE")
            self.access(admin)
            yield
            self.db.commit()
        except BaseException:
            self.db.rollback()
            raise

    def save(self, t, data, key=0, remove=False):
        fields = FIELDS[t].split()
        with self.transaction(t != "client"):
            old = (
                self.one(f"SELECT * FROM {t} WHERE id=%s FOR UPDATE", key)
                if key
                else {}
            )
            if remove:
                require(
                    key
                    and t != "parametre"
                    and not (t == "utilisateur" and key == self.uid),
                    "Suppression interdite",
                )
                if t == "maintenance":
                    require(old["date_debut"] >= date.today(), "Période passée")
                action = (
                    f"UPDATE {t} SET actif=0"
                    if "actif" in fields
                    else f"DELETE FROM {t}"
                )
                return self.write(action + " WHERE id=%s", key)
            v = {}
            for k in fields:
                x = data.get(k)
                if k == "mot_de_passe":
                    if key and not x:
                        continue
                    require(
                        x and len(x) >= 8 and len(x.encode()) <= 72,
                        "Mot de passe de 8 caractères minimum et 72 octets maximum",
                    )
                    x = bcrypt.hashpw(x.encode(), bcrypt.gensalt()).decode()
                elif isinstance(x, str):
                    x = x.strip() or None
                require(
                    x is not None
                    or k in ("adresse", "nationalite", "description", "equipements")
                    or (t == "client" and k == "email"),
                    f"Champ requis : {k}",
                )
                if k in ("prix_base", "prix_nuit", "prix_unitaire", "taxe"):
                    x = money(x)
                v[k] = x
            if v.get("email"):
                require(
                    re.fullmatch(r"[^ @]+@[^ @]+[.][^ @]+", v["email"]),
                    "Courriel invalide",
                )
            if t == "client":
                require(
                    re.fullmatch(r"[+0-9 ()-]{7,25}", v["telephone"]),
                    "Téléphone invalide",
                )
            if t == "parametre":
                require(
                    key == 1 and re.fullmatch("[A-Z]{3}", v["devise"]),
                    "Devise invalide",
                )
                require(
                    not self.rows(
                        f"SELECT id FROM reservation WHERE devise<>%s AND statut IN {OPEN}",
                        v["devise"],
                    ),
                    "Clôturez les dossiers ouverts",
                )
            if t == "utilisateur" and key == self.uid:
                require(
                    v["role"] == old["role"] and int(v["actif"]) == 1,
                    "Conservez vos droits",
                )
            if t in ("maintenance", "tarif_saisonnier"):
                a, b = [
                    date.fromisoformat(str(v[k])) for k in ("date_debut", "date_fin")
                ]
                fk = fields[0]
                require(
                    a < b
                    and not self.rows(
                        f"SELECT id FROM {t} WHERE {fk}=%s AND id<>%s AND date_debut<%s AND date_fin>%s",
                        v[fk],
                        key,
                        b,
                        a,
                    ),
                    "Période invalide ou déjà utilisée",
                )
                if t == "maintenance":
                    require(
                        not self.rows(
                            f"SELECT id FROM reservation WHERE chambre_id=%s AND statut IN {OPEN} AND date_arrivee<%s AND date_depart>%s",
                            v[fk],
                            b,
                            a,
                        ),
                        "Chambre réservée",
                    )
            if t == "categorie_chambre" and key:
                require(
                    not self.rows(
                        f"SELECT r.id FROM reservation r JOIN chambre h ON h.id=r.chambre_id WHERE h.categorie_id=%s AND r.statut IN {OPEN} AND nombre_personnes>%s",
                        key,
                        v["capacite"],
                    ),
                    "Capacité insuffisante",
                )
            if t == "chambre" and key:
                require(
                    not self.rows(
                        f"SELECT id FROM reservation WHERE chambre_id=%s AND statut IN {OPEN} AND (statut='EN_COURS' OR date_arrivee<%s OR %s<>%s)",
                        key,
                        v["mise_en_service"],
                        old["categorie_id"],
                        v["categorie_id"],
                    ),
                    "Chambre occupée ou réservée",
                )
            if key:
                self.write(
                    f"UPDATE {t} SET "
                    + ",".join(k + "=%s" for k in v)
                    + " WHERE id=%s",
                    *v.values(),
                    key,
                )
                return key
            return self.write(
                f"INSERT INTO {t} ("
                + ",".join(v)
                + ") VALUES ("
                + ",".join(["%s"] * len(v))
                + ")",
                *v.values(),
            )

    def available(self, a, b, n, key=0):
        self.access()
        require(
            date.today() <= a < b and n > 0, "Vérifiez dates et nombre de personnes"
        )
        return self.rows(
            f"""SELECT h.id,h.numero,c.nom,c.capacite,c.prix_base,c.id categorie_id FROM chambre h JOIN categorie_chambre c ON c.id=h.categorie_id
        WHERE h.mise_en_service<=%s AND c.capacite>=%s
        AND NOT EXISTS(SELECT 1 FROM maintenance WHERE chambre_id=h.id AND date_debut<%s AND date_fin>%s)
        AND NOT EXISTS(SELECT 1 FROM reservation WHERE chambre_id=h.id AND id<>%s AND statut IN {OPEN} AND date_arrivee<%s AND date_depart>%s)
        ORDER BY h.numero""",
            a,
            n,
            b,
            a,
            key,
            b,
            a,
        )

    def dossier(self, key):
        self.access()
        return self.one("SELECT * FROM dossier WHERE id=%s", key)

    def quote(self, a, b, n, room, key=0):
        h = next((h for h in self.available(a, b, n, key) if h["id"] == room), None)
        require(h, "Chambre indisponible ou capacité insuffisante")
        prices = self.rows(
            "SELECT * FROM tarif_saisonnier WHERE categorie_id=%s", h["categorie_id"]
        )
        nights = []
        while a < b:
            rate = next(
                (
                    (s["prix_nuit"], s["nom_saison"])
                    for s in prices
                    if s["date_debut"] <= a < s["date_fin"]
                ),
                (h["prix_base"], "Base"),
            )
            nights.append((a, *rate))
            a += timedelta(days=1)
        info = self.one("SELECT taxe,devise FROM parametre")
        info.update(
            nuits=sum(x[1] for x in nights),
            prestations=0,
            verse=self.dossier(key)["verse"] if key else 0,
        )
        return nights, info

    def book(
        self, a, b, n, room, client, status, notes, advance, mode, expected, key=0
    ):
        with self.transaction():
            self.one("SELECT id FROM chambre WHERE id=%s FOR UPDATE", room)
            self.one("SELECT id FROM client WHERE id=%s AND actif", client)
            require(status in ("CONFIRMEE", "EN_ATTENTE"), "Statut invalide")
            if key:
                old = self.dossier(key)
                require(
                    old["statut"] == "EN_ATTENTE"
                    or old["statut"] == status == "CONFIRMEE",
                    "Modification interdite",
                )
                require(
                    not old["verse"] or old["client_id"] == client, "Acompte déjà versé"
                )
            nights, p = self.quote(a, b, n, room, key)
            require(
                (nights, p) == expected and totals(p)[2] >= 0,
                "Actualisez le devis ou vérifiez les acomptes",
            )
            values = (client, room, a, b, n, status, notes, p["taxe"], p["devise"])
            if key:
                self.write(
                    "UPDATE reservation SET client_id=%s,chambre_id=%s,date_arrivee=%s,date_depart=%s,nombre_personnes=%s,statut=%s,observations=%s,taxe=%s,devise=%s WHERE id=%s",
                    *values,
                    key,
                )
                self.write("DELETE FROM nuitee WHERE reservation_id=%s", key)
            else:
                key = self.write(
                    "INSERT INTO reservation(reference,client_id,chambre_id,date_arrivee,date_depart,nombre_personnes,statut,observations,taxe,devise) VALUES(%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
                    ref("R"),
                    *values,
                )
            with self.db.cursor() as c:
                c.executemany(
                    "INSERT INTO nuitee VALUES(%s,%s,%s,%s)",
                    [(key, *x) for x in nights],
                )
            if money(advance):
                self._pay(key, money(advance), mode)
            return key

    def _pay(self, key, amount, mode):
        r = self.dossier(key)
        due = totals(r)[2]
        require(
            r["statut"] != "ANNULEE" and 0 < amount <= due,
            "Montant hors solde ou dossier annulé",
        )
        kind = (
            "ACOMPTE" if not r["sejour_id"] else "SOLDE" if amount == due else "PARTIEL"
        )
        self.write(
            "INSERT INTO paiement(reservation_id,facture_id,montant,type_paiement,mode_paiement,reference) VALUES(%s,%s,%s,%s,%s,%s)",
            key,
            r["facture_id"],
            amount,
            kind,
            mode,
            ref("P"),
        )
        if r["facture_id"]:
            self.write(
                "UPDATE facture SET statut=%s WHERE id=%s",
                "PAYEE" if amount == due else "PARTIELLEMENT_PAYEE",
                r["facture_id"],
            )

    def act(
        self,
        key,
        action,
        amount=0,
        mode="CARTE",
        service=None,
        quantity=1,
        correction=None,
        expected=None,
    ):
        with self.transaction():
            self.one("SELECT id FROM reservation WHERE id=%s FOR UPDATE", key)
            r = self.dossier(key)
            status = r["statut"]
            room = r["chambre_id"]
            stay = r["sejour_id"]
            amount = money(amount)
            if action == "payer":
                return self._pay(key, amount, mode)
            if action == "annuler":
                require(status in ("EN_ATTENTE", "CONFIRMEE"), "Annulation impossible")
                if r["verse"]:
                    self.write(
                        "INSERT INTO paiement(reservation_id,montant,type_paiement,mode_paiement,reference) VALUES(%s,%s,'REMBOURSEMENT',%s,%s)",
                        key,
                        r["verse"],
                        mode,
                        ref("A"),
                    )
                self.write("UPDATE reservation SET statut='ANNULEE' WHERE id=%s", key)
                return
            if action == "arriver":
                require(
                    status == "CONFIRMEE" and r["date_arrivee"] == date.today(),
                    "Confirmez la réservation pour aujourd’hui",
                )
                self.one(
                    "SELECT id FROM parc WHERE id=%s AND disponibilite='Réservée'", room
                )
                self.write(
                    "INSERT INTO sejour(reservation_id,statut) VALUES(%s,'EN_COURS')",
                    key,
                )
                self.write("UPDATE reservation SET statut='EN_COURS' WHERE id=%s", key)
                return
            require(status == "EN_COURS", "Séjour non ouvert")
            if action == "service":
                require(quantity >= 0, "Quantité invalide")
                if correction:
                    self.one(
                        "SELECT id FROM consommation WHERE id=%s AND sejour_id=%s",
                        correction,
                        stay,
                    )
                    if quantity:
                        self.write(
                            "UPDATE consommation SET quantite=%s WHERE id=%s",
                            quantity,
                            correction,
                        )
                    else:
                        self.write("DELETE FROM consommation WHERE id=%s", correction)
                    require(totals(self.dossier(key))[2] >= 0, "Trop perçu")
                else:
                    s = self.one("SELECT * FROM service WHERE id=%s AND actif", service)
                    require(
                        quantity > 0 and s["prix_unitaire"] == expected,
                        "Vérifiez quantité et prix",
                    )
                    self.write(
                        "INSERT INTO consommation(sejour_id,service_id,quantite,prix_unitaire_applique,libelle) VALUES(%s,%s,%s,%s,%s)",
                        stay,
                        service,
                        quantity,
                        expected,
                        s["nom"],
                    )
                return
            tax, total, due = totals(r)
            require(action == "partir" and expected == r, "Actualisez le dossier")
            p = self.one("SELECT * FROM parametre")
            state = (
                "PAYEE"
                if not due
                else "PARTIELLEMENT_PAYEE" if r["verse"] else "NON_PAYEE"
            )
            self.write(
                "INSERT INTO facture(numero_facture,sejour_id,montant_nuitees,montant_services,montant_taxes,montant_total,statut,entete,identite,numero_chambre) VALUES(%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)",
                ref("F"),
                stay,
                r["nuits"],
                r["prestations"],
                tax,
                total,
                state,
                p["nom"] + " | " + p["contact"],
                r["client"],
                r["numero"],
            )
            if amount:
                self._pay(key, amount, mode)
            self.write(
                "UPDATE sejour SET statut='TERMINE',date_checkout=NOW() WHERE id=%s",
                stay,
            )
            self.write("UPDATE reservation SET statut='TERMINEE' WHERE id=%s", key)
            self.write("UPDATE chambre SET etat='NETTOYAGE' WHERE id=%s", room)

    def clean(self, key):
        with self.transaction():
            self.write(
                "UPDATE chambre SET etat='PRETE' WHERE id=%s AND etat='NETTOYAGE'", key
            )

    def month(self, start):
        self.access(True)
        return self.rows(
            """WITH RECURSIVE days AS (SELECT CAST(%s AS DATE) j UNION ALL SELECT j+INTERVAL 1 DAY FROM days WHERE j<LAST_DAY(j))
        SELECT j jour,
        (SELECT count(*) FROM chambre h WHERE h.mise_en_service<=j AND NOT EXISTS(SELECT 1 FROM maintenance m WHERE m.chambre_id=h.id AND m.date_debut<=j AND m.date_fin>j)) offre,
        (SELECT count(DISTINCT r.chambre_id) FROM sejour s JOIN reservation r ON r.id=s.reservation_id WHERE date(s.date_checkin)<=j AND j<coalesce(date(s.date_checkout),CURRENT_DATE)) occupe,
        (SELECT count(DISTINCT chambre_id) FROM reservation WHERE statut<>'ANNULEE' AND date_arrivee<=j AND date_depart>j) prevu,
        (SELECT coalesce(sum(f.montant_total),0) FROM facture f JOIN sejour s ON s.id=f.sejour_id JOIN reservation r ON r.id=s.reservation_id JOIN parametre p ON p.devise=r.devise WHERE date(f.date_facture)=j) ventes
        FROM days ORDER BY j""",
            start.replace(day=1),
        )

    def note(self, key):
        r = self.dossier(key)
        lines = [
            f"{r['client']}   |   Chambre {r['numero']}",
            f"{r['date_arrivee']} au {r['date_depart']}   |   {r['reference']}",
        ]
        if r["facture_id"]:
            f = self.one("SELECT * FROM facture WHERE id=%s", r["facture_id"])
            lines[0:1] = [
                f["entete"],
                f"Facture {f['numero_facture']}   |   {f['date_facture']}",
                f"{f['identite']}   |   Chambre {f['numero_chambre']}",
            ]
        for sql, arg in [
            (
                "SELECT jour,saison,prix FROM nuitee WHERE reservation_id=%s ORDER BY jour",
                key,
            ),
            (
                "SELECT id,libelle,quantite,prix_unitaire_applique FROM consommation WHERE sejour_id=%s",
                r["sejour_id"],
            ),
            (
                "SELECT date_paiement,type_paiement,mode_paiement,montant,reference FROM paiement WHERE reservation_id=%s",
                key,
            ),
        ]:
            lines += [""] + [
                "   |   ".join(map(str, row.values())) for row in self.rows(sql, arg)
            ]
        tax, total, due = totals(r)
        return lines + [
            "",
            f"Nuitées {r['nuits']}   |   Services {r['prestations']}   |   Taxes {tax}",
            (
                f"Total {total} {r['devise']}   |   Versé {r['verse']}   |   Reste {due}"
                if r["statut"] != "ANNULEE"
                else "Réservation annulée"
            ),
        ]


def pdf(path, lines):
    from reportlab.pdfgen.canvas import Canvas
    from reportlab.lib.pagesizes import A4
    from textwrap import wrap

    page = Canvas(str(path), pagesize=A4)
    y = 0
    for line in lines:
        for part in wrap(line, 85) or [""]:
            if y < 55:
                if y:
                    page.showPage()
                page.setFillColorRGB(0.06, 0.1, 0.18)
                page.rect(0, 754, 600, 90, fill=1, stroke=0)
                page.setFillColorRGB(1, 0.81, 0.32)
                page.setFont("Helvetica-Bold", 21)
                page.drawString(40, 788, "Hôtélia")
                page.setFillColorRGB(0.06, 0.1, 0.18)
                page.setFont("Helvetica", 10)
                y = 720
            page.drawString(40, y, part)
            y -= 18
    page.save()
