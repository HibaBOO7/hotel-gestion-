import os
import calendar
import reports
import tempfile
from datetime import date, timedelta
from pathlib import Path
import tkinter as tk
from tkinter import ttk, messagebox, filedialog, simpledialog
from decimal import InvalidOperation
import pymysql
from hotel import Hotel, FIELDS, connect, totals, require, pdf

from design import NAVY, BLUE, BG, label, button, style, login_view, sidebar, metrics

PAGES = {
    "Tableau de bord": "stats",
    "Réservations": "dossier",
    "Planning": "planning",
    "Clients": "client",
    "Chambres": "chambre",
    "Séjours": "sejour",
    "Consommations": "consommation",
    "Services": "service",
    "Factures": "facture",
    "Paiements": "paiement",
    "Catégories": "categorie_chambre",
    "Tarifs": "tarif_saisonnier",
    "Maintenance": "maintenance",
    "Équipe": "utilisateur",
    "Paramètres": "parametre",
}
OPTIONS = {
    "actif": ["1", "0"],
    "etat": ["PRETE", "NETTOYAGE"],
    "role": ["RECEPTIONNISTE", "ADMINISTRATEUR"],
    "categorie": ["RESTAURANT", "SPA", "BLANCHISSERIE", "AUTRES"],
    "statut": ["CONFIRMEE", "EN_ATTENTE"],
    "mode": ["CARTE", "ESPECES", "VIREMENT"],
}
EMAIL = Path.home() / ".hotelia-email"


def title(k):
    return {
        "id": "N°",
        "client_id": "Client",
        "categorie_id": "Catégorie",
        "chambre_id": "Chambre",
        "date_arrivee": "Arrivée",
        "date_depart": "Départ",
        "cin_passeport": "CIN / Passeport",
        "numero": "Numéro",
        "prenom": "Prénom",
        "telephone": "Téléphone",
        "email": "Courriel",
        "reference": "Référence",
        "quantite": "Quantité",
        "capacite": "Capacité",
        "etat": "État",
        "etage": "Étage",
        "nuits": "Nuitées",
        "verse": "Versé",
        "disponibilite": "Disponibilité",
        "prevu": "Prévu",
        "occupe": "Occupé",
        "mot_de_passe": "Mot de passe",
        "date_debut": "Début",
        "date_fin": "Fin",
        "nombre_personnes": "Voyageurs",
        "prix_base": "Tarif de base",
        "prix_nuit": "Tarif par nuit",
    }.get(k, k.replace("_", " ").capitalize())


class App:
    def __init__(self, root, port=3306):
        self.root = root
        self.port = port
        self.h = None
        root.title("Hôtélia   •   Gestion hôtelière")
        root.geometry("1160x720")
        root.minsize(860, 580)
        root.configure(bg=BG)
        root.report_callback_exception = self.error
        root.protocol("WM_DELETE_WINDOW", self.close)
        style(root)
        self.login_screen()

    def error(self, kind, exc, tb):
        if isinstance(exc, pymysql.MySQLError):
            code = exc.args[0] if exc.args else 0
            text = {
                1045: "MySQL refuse le compte hotelia. Vérifiez son mot de passe dans Workbench.",
                1062: "Cette valeur existe déjà.",
                1451: "Fiche utilisée dans un autre dossier.",
                2003: "Vérifiez le service MySQL80.",
                2006: "Connexion interrompue. Reconnectez-vous.",
                2013: "Connexion interrompue. Reconnectez-vous.",
            }.get(code, f"Erreur MySQL {code} : vérifiez la saisie et les droits.")
        elif isinstance(exc, (InvalidOperation, OverflowError)):
            text = "Nombre invalide"
        else:
            text = str(exc)
        messagebox.showerror(
            "Hôtélia", text, parent=self.root.grab_current() or self.root
        )

    def close(self):
        if self.h and self.h.db.open:
            self.h.db.close()
        self.root.destroy()

    def clear(self):
        for w in self.root.winfo_children():
            w.destroy()

    def login_screen(self):
        self.clear()
        if self.h and self.h.db.open:
            self.h.db.close()
        self.h = None
        login_view(self, EMAIL.read_text(encoding="utf8") if EMAIL.exists() else "")

    def login(self):
        password, email, pin = [e.get() for e in self.inputs]
        db = connect(password, self.port)
        try:
            h = Hotel(db)
            u = h.login(email, pin)
        except Exception:
            db.close()
            raise
        self.h = h
        if self.port == 3306:
            if self.remember.get():
                EMAIL.write_text(email, encoding="utf8")
            else:
                EMAIL.unlink(missing_ok=True)
        self.clear()
        self.admin = u["role"] == "ADMINISTRATEUR"
        self.day = date.today()
        self.monthly = False
        sidebar(self, PAGES, u["prenom"])
        self.show("Tableau de bord" if self.admin else "Réservations")

    def form(self, name, fields, defaults=None, choices=None):
        defaults = defaults or {}
        choices = choices or {}
        box = tk.Toplevel(self.root, bg="white", padx=20, pady=12)
        box.title(name)
        box.transient(self.root)
        box.grab_set()
        box.resizable(False, False)
        box.geometry(
            f"+{self.root.winfo_rootx()+max(0,(self.root.winfo_width()-550)//2)}+{self.root.winfo_rooty()+45}"
        )
        result = {}
        widgets = {}
        label(box, name, size=14, weight="bold").grid(
            row=0, columnspan=2, sticky="w", pady=8
        )
        for i, k in enumerate(fields, 1):
            label(
                box,
                title(k)
                + (
                    " (AAAA-MM-JJ)"
                    if k.startswith("date_") or k == "mise_en_service"
                    else ""
                ),
            ).grid(row=i, column=0, sticky="w", padx=5, pady=6)
            opts = choices.get(k, OPTIONS.get(k))
            val = defaults.get(k)
            if opts is not None:
                keys = list(opts)
                w = ttk.Combobox(
                    box,
                    state="readonly",
                    width=36,
                    values=list(opts.values()) if isinstance(opts, dict) else opts,
                )
                if keys:
                    w.current(
                        keys.index(val)
                        if val in keys
                        else keys.index(str(val)) if str(val) in keys else 0
                    )
            else:
                w = ttk.Entry(box, width=39, show="*" if k == "mot_de_passe" else "")
                if val is not None:
                    w.insert(0, str(val))
            widgets[k] = (w, opts)
            w.grid(row=i, column=1, pady=5)

        def accept():
            for k, (w, opts) in widgets.items():
                if isinstance(opts, dict):
                    require(w.current() >= 0, "Aucune option disponible")
                    result[k] = list(opts)[w.current()]
                else:
                    result[k] = w.get()
            box.destroy()

        button(box, "Annuler", box.destroy).grid(
            row=len(fields) + 1, column=0, sticky="w"
        )
        button(box, "Continuer", accept, True).grid(
            row=len(fields) + 1, column=1, pady=10, sticky="e"
        )
        box.bind("<Escape>", lambda e: box.destroy())
        box.wait_window()
        return result or None

    def show(self, name):
        h = self.h
        t = PAGES[name]
        h.access(t in ("stats", "utilisateur", "parametre"))
        for child in self.body.winfo_children():
            child.destroy()
        self.page = name
        for page, b in self.nav.items():
            b.configure(
                bg=BLUE if page == name else NAVY,
                font=("Segoe UI Semibold" if page == name else "Segoe UI", -14),
            )
        top = tk.Frame(self.body, bg=BG)
        top.pack(fill="x")
        label(top, name, size=19, weight="bold").pack(side="left")
        button(top, "Actualiser", self.refresh).pack(side="right")
        search = ttk.Entry(top, width=19)
        search.pack(side="right", padx=8)
        label(top, "Recherche").pack(side="right")

        def toolbar():
            bar = tk.Frame(self.body, bg=BG)
            bar.pack(fill="x", pady=4)
            return bar

        bar = toolbar()

        def add(txt, cmd):
            button(bar, txt, cmd, txt in ("Ajouter", "Réserver", "Encaisser")).pack(
                side="left", padx=(0, 4)
            )

        if t in ("stats", "planning"):

            def move(n):
                self.day = (
                    (
                        self.day.replace(day=1) + timedelta(days=32 if n > 0 else -1)
                    ).replace(day=1)
                    if t == "stats" or self.monthly
                    else self.day + timedelta(days=n * 7)
                )
                self.refresh()

            add("‹", lambda: move(-1))
            label(
                bar,
                self.day.strftime(
                    "%m / %Y" if t == "stats" or self.monthly else "%d / %m / %Y"
                ),
                weight="bold",
            ).pack(side="left", padx=8)
            add("›", lambda: move(1))
            if t == "stats":
                rows = h.month(self.day)
                supply = sum(x["offre"] for x in rows)
                rates = [
                    100 * sum(x[k] for x in rows) / max(1, supply)
                    for k in ("occupe", "prevu")
                ]
                sales = sum(x["ventes"] for x in rows)
                currency = h.one("SELECT devise FROM parametre")["devise"]
                metrics(self.body, rates, sales, currency)
                add("Activité et graphiques", lambda: reports.dashboard(self, rows))
            else:

                def toggle():
                    self.monthly = not self.monthly
                    self.refresh()

                add("Semaine" if self.monthly else "Mois", toggle)
                start = self.day.replace(day=1) if self.monthly else self.day
                span = (
                    calendar.monthrange(start.year, start.month)[1]
                    if self.monthly
                    else 7
                )
                rooms = h.rows("SELECT id,numero FROM chambre ORDER BY numero")
                bookings = h.rows(
                    "SELECT id,reference,client,statut,chambre_id,date_arrivee,date_depart FROM dossier WHERE statut<>'ANNULEE' ORDER BY statut='TERMINEE'"
                )
                repairs = h.rows("SELECT * FROM maintenance")
                rows = []
                for room in rooms:
                    row = {"chambre": room["numero"]}
                    for j in range(span):
                        d = start + timedelta(days=j)
                        cell = next(
                            (
                                x["reference"]
                                for x in bookings
                                if x["chambre_id"] == room["id"]
                                and x["date_arrivee"] <= d < x["date_depart"]
                            ),
                            "Libre",
                        )
                        if any(
                            x["chambre_id"] == room["id"]
                            and x["date_debut"] <= d < x["date_fin"]
                            for x in repairs
                        ):
                            cell = "Maintenance"
                        row[d.strftime("%d/%m")] = cell
                    rows.append(row)
        elif t in FIELDS:
            cols = FIELDS[t].replace(" mot_de_passe", "").replace(" ", ",")
            rows = h.rows(
                "SELECT * FROM parc ORDER BY numero"
                if t == "chambre"
                else f"SELECT id,{cols} FROM {t} ORDER BY id DESC"
            )
            if self.admin or t == "client":
                if t != "parametre":
                    add("Ajouter", lambda: self.edit(t, {}))
                add("Modifier", lambda: self.edit(t, self.selected()))
                if t != "parametre":
                    add("Retirer", lambda: self.remove(t))
            if t == "client":
                add("Historique", lambda: reports.history(self))
            if t == "chambre":
                add("Cartes", lambda: reports.cards(self))
                add(
                    "Nettoyage terminé",
                    lambda: self.perform(h.clean, self.selected()["id"]),
                )
        else:
            if t == "dossier":
                rows = h.rows(
                    "SELECT id,reference,client,numero,date_arrivee,date_depart,statut,nuits,prestations,verse,devise,observations FROM dossier ORDER BY id DESC"
                )
                add("Réserver", lambda: self.book(0))
                add("Modifier", lambda: self.book(self.selected()["id"]))
                for action, txt in [
                    ("annuler", "Annuler"),
                    ("arriver", "Arrivée"),
                    ("service", "Service"),
                    ("partir", "Départ"),
                ]:
                    add(txt, lambda a=action: self.operation(a))
                bar = toolbar()
            else:
                rows = h.rows(reports.LISTS[t])
                if t in ("sejour", "consommation"):
                    add("Service", lambda: self.operation("service"))
                if t == "sejour":
                    add("Départ", lambda: self.operation("partir"))
                    bar = toolbar()
            if t not in ("paiement", "consommation"):
                add("Encaisser", lambda: self.operation("payer"))
            add("Détail", self.detail)
            add("PDF", lambda: self.export(False))
            add("Imprimer", lambda: self.export(True))
        frame = tk.Frame(self.body)
        frame.pack(expand=True, fill="both")
        columns = list(rows[0]) if rows else ["Aucun résultat"]
        grid = ttk.Treeview(
            frame, columns=columns, show="headings", selectmode="browse"
        )
        self.grid = grid
        if t == "planning":
            lookup = {x["reference"]: x for x in bookings}
            hint = label(
                self.body,
                "Survolez une réservation pour voir le client. Cliquez pour ouvrir la note.",
            )
            hint.pack(anchor="w")

            def inspect(event, open_note=False):
                item = grid.identify_row(event.y)
                col = grid.identify_column(event.x)
                if not item or col in ("", "#0", "#1"):
                    return
                record = lookup.get(grid.set(item, col))
                hint.configure(
                    text=record["client"] + " · " + record["statut"] if record else " "
                )
                if open_note and record:
                    self.detail(record["id"])

            grid.bind("<Motion>", inspect)
            grid.bind("<ButtonRelease-1>", lambda e: inspect(e, True))
        elif t in reports.LISTS or t == "dossier":
            grid.bind(
                "<Double-1>", lambda e: self.detail() if grid.selection() else None
            )
        elif t in FIELDS and (self.admin or t == "client"):
            grid.bind(
                "<Double-1>",
                lambda e: self.edit(t, self.selected()) if grid.selection() else None,
            )
        grid.tag_configure("alt", background="#f3f8f5")
        grid.tag_configure("plain", background="white")

        def stripes():
            for index, item in enumerate(grid.get_children()):
                grid.item(item, tags=("alt" if index % 2 else "plain",))

        def sort(column, reverse=False):
            ids = list(grid.get_children())
            ids.sort(
                key=lambda item: (
                    rows[int(item)][column] is None,
                    rows[int(item)][column],
                ),
                reverse=reverse,
            )
            for index, item in enumerate(ids):
                grid.move(item, "", index)
            for key in columns:
                grid.heading(key, text=title(key), command=lambda col=key: sort(col))
            grid.heading(
                column,
                text=title(column) + (" ↓" if reverse else " ↑"),
                command=lambda: sort(column, not reverse),
            )
            stripes()

        for k in columns:
            grid.heading(k, text=title(k), command=lambda col=k: sort(col))
            width = max([len(title(k)) + 2] + [len(str(r[k])) for r in rows[:80]])
            grid.column(k, width=min(310, max(76, width * 8 + 28)), anchor="w")
        for axis, side, fill in [("x", "bottom", "x"), ("y", "right", "y")]:
            scroll = ttk.Scrollbar(
                frame,
                orient="horizontal" if axis == "x" else "vertical",
                command=getattr(grid, axis + "view"),
            )
            scroll.pack(side=side, fill=fill)
            grid.configure(**{axis + "scrollcommand": scroll.set})
        grid.pack(fill="both", expand=True)
        self.records = rows
        count = label(self.body, "")
        count.pack(anchor="w")

        def render(event=None):
            grid.delete(*grid.get_children())
            q = search.get().casefold()
            for i, r in enumerate(rows):
                values = ["" if x is None else str(x) for x in r.values()]
                if q in " ".join(values).casefold():
                    grid.insert("", "end", iid=str(i), values=values)
            stripes()
            count.configure(text=f"{len(grid.get_children())} résultat(s)")

        search.bind("<KeyRelease>", render)
        render()

    def selected(self):
        selected = self.grid.selection()
        require(selected, "Sélectionnez une ligne")
        return self.records[int(selected[0])]

    def refresh(self):
        self.show(self.page)

    def perform(self, fn, *args, **kw):
        fn(*args, **kw)
        self.refresh()

    def edit(self, t, row):
        choices = {}
        for k, table, col in [
            ("categorie_id", "categorie_chambre", "nom"),
            ("chambre_id", "chambre", "numero"),
        ]:
            if k in FIELDS[t]:
                choices[k] = {
                    r["id"]: r[col]
                    for r in self.h.rows(f"SELECT id,{col} FROM {table}")
                }
        v = self.form(
            title(t),
            FIELDS[t].split(),
            row or {"mise_en_service": date.today()},
            choices,
        )
        if v:
            self.perform(self.h.save, t, v, row.get("id", 0))

    def remove(self, t):
        key = self.selected()["id"]
        if messagebox.askyesno("Retirer", f"Retirer {t} nº {key} ?"):
            self.perform(self.h.save, t, {}, key, True)

    def book(self, key):
        h = self.h
        r = (
            h.dossier(key)
            if key
            else dict(
                date_arrivee=date.today(),
                date_depart=date.today() + timedelta(days=1),
                nombre_personnes=1,
            )
        )
        if key:
            require(
                r["statut"] in ("CONFIRMEE", "EN_ATTENTE"), "Réservation non modifiable"
            )
        clients = {
            x["id"]: f"{x['nom']} {x['prenom']} · {x['cin_passeport']}"
            for x in h.rows("SELECT * FROM client WHERE actif ORDER BY nom")
        }
        v = self.form(
            "Réservation",
            [
                "client_id",
                "categorie_id",
                "date_arrivee",
                "date_depart",
                "nombre_personnes",
                "statut",
                "observations",
            ],
            r,
            {
                "client_id": clients,
                "categorie_id": {
                    0: "Toutes les catégories",
                    **{
                        x["id"]: x["nom"]
                        for x in h.rows("SELECT id,nom FROM categorie_chambre")
                    },
                },
            },
        )
        if not v:
            return
        a, b, n = (
            date.fromisoformat(v["date_arrivee"]),
            date.fromisoformat(v["date_depart"]),
            int(v["nombre_personnes"]),
        )
        rooms = {
            x["id"]: f"{x['numero']} · {x['nom']} · {x['prix_base']} de base"
            for x in h.available(a, b, n, key)
            if not v["categorie_id"] or x["categorie_id"] == v["categorie_id"]
        }
        require(rooms, "Aucune chambre disponible")
        w = self.form(
            "Chambres disponibles",
            ["chambre_id", "acompte", "mode"],
            dict(chambre_id=r.get("chambre_id"), acompte=0),
            {"chambre_id": rooms},
        )
        if not w:
            return
        args = (a, b, n, w["chambre_id"])
        q = h.quote(*args, key)
        tax, total, due = totals(q[1])
        if reports.confirm_quote(
            self.root,
            q[0],
            f"{len(q[0])} nuitées · taxes {tax}\nTotal {total} {q[1]['devise']} · reste avant acompte {due}\nConfirmer ?",
        ):
            self.perform(
                h.book,
                *args,
                v["client_id"],
                v["statut"],
                v["observations"],
                w["acompte"],
                w["mode"],
                q,
                key,
            )

    def key(self):
        row = self.selected()
        return row.get("reservation_id", row.get("id"))

    def operation(self, action):
        key = self.key()
        h = self.h
        r = h.dossier(key)
        if action == "service":
            services = h.rows("SELECT * FROM service WHERE actif")
            opts = {
                (
                    "new",
                    s["id"],
                    s["prix_unitaire"],
                ): f"+ {s['nom']} · {s['prix_unitaire']}"
                for s in services
            }
            for s in h.rows(
                "SELECT * FROM consommation WHERE sejour_id=%s", r["sejour_id"]
            ):
                opts["edit", s["id"], None] = (
                    f"Modifier #{s['id']} {s['libelle']} × {s['quantite']}"
                )
            v = self.form(
                "Service · 0 pour retirer",
                ["service", "quantite"],
                (
                    {
                        "quantite": self.selected()["quantite"],
                        "service": ("edit", self.selected()["id"], None),
                    }
                    if self.page == "Consommations"
                    else {"quantite": 1}
                ),
                {"service": opts},
            )
            if not v:
                return
            kind, i, price = v["service"]
            self.perform(
                h.act,
                key,
                action,
                service=i,
                quantity=int(v["quantite"]),
                correction=i if kind == "edit" else None,
                expected=price,
            )
            return
        if action == "arriver":
            if messagebox.askyesno("Arrivée", r["client"] + " · Confirmer ?"):
                self.perform(h.act, key, action)
            return
        due = totals(r)[2]
        cancel = action == "annuler"
        v = self.form(
            (
                f"Annuler et rembourser {r['verse']} ?"
                if cancel
                else f"{title(action)} · reste {due} {r['devise']}"
            ),
            ["mode"] if cancel else ["montant", "mode"],
            {"montant": due},
        )
        if v:
            self.perform(h.act, key, action, v.get("montant", 0), v["mode"], expected=r)

    def detail(self, key=None):
        box = tk.Toplevel(self.root)
        box.title("Détail du dossier")
        text = tk.Text(box, width=94, height=26, padx=18, pady=18)
        text.pack()
        text.insert("end", "\n".join(self.h.note(key or self.key())))
        text.configure(state="disabled")

    def export(self, printing):
        key = self.key()
        r = self.h.dossier(key)
        require(r["facture_id"], "Clôturez le séjour avant de créer la facture")
        path = (
            tempfile.NamedTemporaryFile(suffix=".pdf", delete=False).name
            if printing
            else filedialog.asksaveasfilename(
                defaultextension=".pdf", initialfile=r["numero_facture"] + ".pdf"
            )
        )
        if path:
            pdf(path, self.h.note(key))
            if printing:
                os.startfile(path, "print")


if __name__ == "__main__":
    root = tk.Tk()
    App(root)
    root.mainloop()
