"""Reception and management views for Hôtélia."""

import tkinter as tk
from tkinter import ttk
from collections import Counter
from design import BLUE, BG, NAVY, button, label

LISTS = {
    "sejour": """SELECT id,reference,client,numero,date_checkin,date_depart,date_checkout,statut,prestations,verse,devise
FROM dossier WHERE sejour_id IS NOT NULL ORDER BY date_checkout IS NULL DESC,date_checkin DESC""",
    "consommation": """SELECT x.id,d.reference,d.numero,x.libelle,x.quantite,x.prix_unitaire_applique,
x.quantite*x.prix_unitaire_applique sous_total,x.date_consommation,d.statut,d.id reservation_id
FROM consommation x JOIN dossier d ON d.sejour_id=x.sejour_id ORDER BY x.id DESC""",
    "facture": """SELECT d.id reservation_id,f.numero_facture,f.identite,f.numero_chambre,f.date_facture,f.montant_total,
d.verse,f.montant_total-d.verse reste,d.devise,f.statut,f.montant_nuitees,f.montant_services,f.montant_taxes
FROM facture f JOIN dossier d ON d.facture_id=f.id ORDER BY f.id DESC""",
    "paiement": """SELECT p.id,p.reference,d.reference dossier,d.client,d.numero_facture,p.date_paiement,p.type_paiement,
p.mode_paiement,p.montant,d.devise,p.reservation_id FROM paiement p JOIN dossier d ON d.id=p.reservation_id ORDER BY p.id DESC""",
}
SUMMARY = "SELECT id,reference,client,numero,date_arrivee,date_depart,statut,date_checkin,date_checkout FROM dossier "


def dossiers(app, parent, rows):
    frame = tk.Frame(parent, bg=BG)
    cols = SUMMARY.split(" FROM")[0].split(",")[1:]
    grid = ttk.Treeview(frame, show="headings", columns=cols, height=6)
    for k in cols:
        grid.heading(k, text=k.replace("_", " ").capitalize())
        grid.column(
            k, width=200 if k in ("client", "date_checkin", "date_checkout") else 120
        )
    for row in rows:
        grid.insert("", "end", iid=str(row["id"]), values=[row[k] or "—" for k in cols])
    for axis, side, fill in [("x", "bottom", "x"), ("y", "right", "y")]:
        bar = ttk.Scrollbar(
            frame,
            orient="horizontal" if axis == "x" else "vertical",
            command=getattr(grid, axis + "view"),
        )
        bar.pack(side=side, fill=fill)
        grid.configure(**{axis + "scrollcommand": bar.set})
    grid.pack(fill="both", expand=True)
    grid.bind(
        "<Double-1>",
        lambda e: app.detail(int(grid.selection()[0])) if grid.selection() else None,
    )
    return frame


def history(app):
    key = app.selected()["id"]
    app.h.access()
    rows = app.h.rows(SUMMARY + "WHERE client_id=%s ORDER BY date_arrivee DESC", key)
    win = tk.Toplevel(app.root)
    win.title("Historique du client")
    win.geometry("840x380")
    dossiers(app, win, rows).pack(fill="both", expand=True)


def cards(app):
    app.h.access()
    win = tk.Toplevel(app.root, bg=BG)
    win.title("Chambres")
    canvas = tk.Canvas(win, width=720, height=460, bg=BG)
    scroll = ttk.Scrollbar(win, command=canvas.yview)
    scroll.pack(side="right", fill="y")
    canvas.configure(yscrollcommand=scroll.set)
    canvas.pack(fill="both", expand=True)
    frame = tk.Frame(canvas, bg=BG)
    canvas.create_window(0, 0, window=frame, anchor="nw")
    frame.bind(
        "<Configure>", lambda e: canvas.configure(scrollregion=canvas.bbox("all"))
    )

    def select(item):
        app.grid.selection_set(item)
        app.grid.see(item)
        win.destroy()

    for i, item in enumerate(app.grid.get_children()):
        r = app.records[int(item)]
        b = button(
            frame,
            f"{r['numero']} · {r['categorie']}\n{r['disponibilite']}",
            lambda k=item: select(k),
            r["disponibilite"] == "Disponible",
        )
        b.configure(wraplength=145, width=17, pady=14)
        b.grid(row=i // 4, column=i % 4, padx=4, pady=4)
    win.transient(app.root)
    win.grab_set()


def dashboard(app, days):
    h = app.h
    h.access(True)
    states = Counter(
        r["disponibilite"] for r in h.rows("SELECT disponibilite FROM parc")
    )
    today = h.one(
        "SELECT count(*) n FROM reservation WHERE DATE(date_reservation)=CURRENT_DATE AND statut<>'ANNULEE'"
    )["n"]
    win = tk.Toplevel(app.root, bg=BG)
    win.title("Activité de l’établissement")
    label(
        win,
        f"Aujourd’hui   •   {sum(states.values())} chambres   •   {today} nouvelles réservations",
        weight="bold",
    ).pack(pady=10)
    chart = tk.Canvas(win, width=810, height=220, bg="white", highlightthickness=0)
    chart.pack(padx=12)
    peak = max(1, max(d["ventes"] for d in days))
    for i, d in enumerate(days):
        x = 24 + i * 15
        height = float(d["ventes"] / peak) * 82
        if height:
            chart.create_rectangle(
                x - 4, 196 - height, x + 4, 196, fill=BLUE, outline=""
            )
        if i % 5 == 0:
            chart.create_text(x, 207, text=i + 1, fill=NAVY)
    for key, color in [("occupe", BLUE), ("prevu", "#bb642e")]:
        points = [
            (24 + i * 15, 100 - 72 * r[key] / max(1, r["offre"]))
            for i, r in enumerate(days)
        ]
        if len(points) > 1:
            chart.create_line(*points, width=2, fill=color)
    chart.create_text(20, 13, text="Occupation (%)", anchor="w", fill=BLUE)
    chart.create_text(155, 13, text="Prévision (%)", anchor="w", fill="#bb642e")
    chart.create_text(
        20, 110, text=f"Ventes par jour · maximum {peak}", anchor="w", fill=NAVY
    )
    start = 0
    for i, (state, count) in enumerate(sorted(states.items())):
        color = ["#13776c", "#dc9956", "#ae534c", "#44668c", "#795b88"][i % 5]
        arc = 360 * count / sum(states.values())
        chart.create_arc(
            505,
            52,
            615,
            162,
            start=start,
            extent=min(359.99, arc),
            fill=color,
            outline="white",
        )
        chart.create_text(
            625, 46 + i * 28, text=f"{count}  {state}", fill=color, anchor="w"
        )
        start += arc
    tabs = ttk.Notebook(win)
    tabs.pack(fill="both", expand=True, padx=12, pady=12)
    for name, suffix in [
        ("Récentes", "ORDER BY id DESC LIMIT 12"),
        ("Arrivées du jour", "WHERE date_arrivee=CURRENT_DATE AND statut='CONFIRMEE'"),
        ("Départs du jour", "WHERE date_depart=CURRENT_DATE AND statut='EN_COURS'"),
    ]:
        rows = h.rows(SUMMARY + suffix)
        tabs.add(dossiers(app, tabs, rows), text=f"{name} ({len(rows)})")
    win.geometry("846x550")
    return win


def confirm_quote(root, nights, summary):
    win = tk.Toplevel(root, bg=BG, padx=14, pady=14)
    win.title("Devis")
    win.transient(root)
    win.grab_set()
    grid = ttk.Treeview(
        win,
        columns=("jour", "saison", "prix"),
        show="headings",
        height=min(10, len(nights)),
    )
    for col in grid["columns"]:
        grid.heading(col, text=col.capitalize())
    for day, price, season in nights:
        grid.insert("", "end", values=(day, season, price))
    scroll = ttk.Scrollbar(win, command=grid.yview)
    grid.configure(yscrollcommand=scroll.set)
    scroll.pack(side="right", fill="y")
    grid.pack()
    label(win, summary).pack(pady=8)
    result = False

    def accept():
        nonlocal result
        result = True
        win.destroy()

    button(win, "Confirmer", accept, True).pack(side="right")
    button(win, "Annuler", win.destroy).pack(side="left")
    win.wait_window()
    return result
