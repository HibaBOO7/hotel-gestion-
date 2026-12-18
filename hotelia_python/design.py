"""Tk presentation components for the French desktop application."""

import tkinter as tk
from tkinter import ttk
from math import sin, cos, pi
from random import Random

NAVY = "#103b39"
BLUE = "#116960"
BG = "#f4f5f1"
GOLD = "#f4c785"
MUTED = "#526d69"
IVORY = "#fffdf8"


def label(parent, text, **kw):
    size = kw.pop("size", 10)
    return tk.Label(
        parent,
        text=text,
        bg=parent["bg"],
        fg=kw.pop("fg", NAVY),
        font=(
            "Georgia" if size >= 18 else "Segoe UI",
            -round(size * 1.4),
            kw.pop("weight", "normal"),
        ),
        **kw,
    )


def button(parent, text, cmd, primary=False):
    base = BLUE if primary else "white"
    hover = NAVY if primary else "#dcece6"
    b = tk.Button(
        parent,
        text=text,
        command=cmd,
        bg=base,
        activebackground=hover,
        activeforeground="white" if primary else NAVY,
        fg=(
            "white"
            if primary
            else "#a83e30" if text in ("Retirer", "Annuler") else NAVY
        ),
        relief="flat",
        bd=0,
        highlightthickness=0,
        font=("Segoe UI Semibold", -14),
        padx=11,
        pady=8,
        cursor="hand2",
    )
    b.bind("<Enter>", lambda e: b.configure(bg=hover))
    b.bind("<Leave>", lambda e: b.configure(bg=base))
    return b


def style(root):
    s = ttk.Style(root)
    s.theme_use("clam")
    root.option_add("*TCombobox*Listbox.font", "{Segoe UI} -14")
    for k in ("TEntry", "TCombobox"):
        s.configure(
            k,
            padding=7,
            fieldbackground="white",
            foreground=NAVY,
            bordercolor="#cbdad5",
            lightcolor="white",
            darkcolor="white",
            arrowsize=14,
        )
        s.map(k, bordercolor=[("focus", BLUE)], fieldbackground=[("readonly", "white")])
    s.configure(
        "Treeview",
        rowheight=38,
        font=("Segoe UI", -14),
        background="white",
        fieldbackground="white",
        borderwidth=0,
        foreground=NAVY,
    )
    s.configure(
        "Treeview.Heading",
        background="#e1ebe6",
        foreground=NAVY,
        font=("Segoe UI Semibold", -13),
        padding=9,
        relief="flat",
    )
    s.map(
        "Treeview", background=[("selected", BLUE)], foreground=[("selected", "white")]
    )
    s.configure(
        "TScrollbar", background="#c2d6cf", troughcolor=BG, arrowsize=13, borderwidth=0
    )


def riad(c):
    # All coordinates use a 500 x 720 design grid.
    w, h = c.winfo_width(), c.winfo_height()
    c.delete("all")

    def poly(color, *coords):
        c.create_polygon(
            *[v * (w / 500 if i % 2 == 0 else h / 720) for i, v in enumerate(coords)],
            fill=color,
            outline="",
        )

    def rect(color, x, y, u, v):
        poly(color, x, y, u, y, u, v, x, v)

    def arch(color, x, y, r, b):
        points = [x - r, b]
        for i in range(41):
            angle = pi * i / 40
            points.extend(
                (
                    x - r * cos(angle),
                    y + r * (1 - sin(angle)) - 0.25 * r * (1 - abs(cos(angle))) ** 4,
                )
            )
        poly(color, *points, x + r, b)

    def text(y, t, font, size, color):
        c.create_text(
            w / 2,
            y * h / 720,
            text=t,
            font=(font, -int(size * min(w / 500, h / 720))),
            fill=color,
        )

    text(78, "Hôtélia", "Georgia", 50, IVORY)
    text(130, "M A R R A K E C H    •    M A R O C", "Segoe UI Semibold", 12, GOLD)
    rect("#f8c08c", 0, 160, 500, 580)
    for i in range(60):
        rect(
            "#%02x%02x%02x" % (246 + i // 8, 165 + i, 121 + i),
            0,
            160 + i * 4,
            500,
            164 + i * 4,
        )
    radius = min(w / 500, h / 720) * 43
    x, y = w * 0.60, h * 0.424
    c.create_oval(
        x - radius, y - radius, x + radius, y + radius, fill="#fff2c3", outline=""
    )
    poly(
        "#d78063",
        0,
        384,
        130,
        329,
        165,
        350,
        212,
        327,
        264,
        360,
        348,
        312,
        500,
        370,
        500,
        520,
        0,
        520,
    )
    poly(
        "#b65f4d",
        0,
        360,
        144,
        383,
        203,
        352,
        299,
        390,
        415,
        344,
        500,
        380,
        500,
        520,
        0,
        520,
    )
    rect("#df8661", 0, 390, 500, 514)
    rect("#f9bd89", 0, 386, 500, 393)
    for x in range(10, 501, 60):
        arch("#ffcc95", x, 416, 26, 512)
        arch("#924a3d", x, 420, 23, 512)
        arch("#583c37", x + 3, 425, 19, 512)
    rect("#f5b885", 0, 512, 500, 580)
    poly("#ffdaa5", 177, 520, 323, 520, 452, 582, 48, 582)
    poly("#39857c", 181, 524, 319, 524, 423, 582, 77, 582)
    rng = Random(4)
    for i in range(50):
        y = rng.randrange(525, 580)
        x = 250 + rng.uniform(-1, 1) * (y - 468)
        rect(
            rng.choice(["#92beb0", "#66a79b", "#e8c28f"]),
            x,
            y,
            x + rng.randint(5, 32),
            y + 1,
        )
    for x, y, r in [(135, 347, 87), (386, 383, 65)]:
        poly("#393d31", x - 7, 524, x - 4, y, x + 2, y, x + 7, 524)
        for i in range(12):
            dx = r * cos(i * pi / 6)
            dy = r * sin(i * pi / 6) * 0.68
            poly(
                "#22473a" if i % 2 else "#39604b",
                x,
                y,
                x + dx * 0.43 - 7,
                y + dy * 0.43 - 23,
                x + dx * 0.75,
                y + dy * 0.75 - 17,
                x + dx,
                y + dy,
                x + dx * 0.53 + 6,
                y + dy * 0.52 - 9,
            )
    # Surround the courtyard with a pointed arch.
    for side in (-1, 1):
        for radius, color in [
            (200, NAVY),
            (207, GOLD),
            (209, NAVY),
            (218, "#46716a"),
            (220, NAVY),
        ]:
            edge = 250 + side * radius
            coords = [250, 144, 250 + side * 250, 144, 250 + side * 250, 582, edge, 582]
            for i in range(51):
                angle = i * pi / 100
                coords.extend(
                    [
                        250 + side * radius * cos(angle),
                        413 - radius * sin(angle) - 29 * (1 - cos(angle)) ** 5,
                    ]
                )
            poly(color, *coords)
    rect(GOLD, 30, 580, 470, 582)
    text(633, "La maison des voyageurs", "Georgia", 25, IVORY)
    text(674, "R É C E P T I O N    /    G E S T I O N", "Segoe UI", 12, GOLD)


def login_view(app, email):
    panel = tk.Canvas(app.root, bg=NAVY, highlightthickness=0)
    panel.place(relwidth=0.43, relheight=1)
    panel.bind("<Configure>", lambda e: riad(panel))
    right = tk.Frame(app.root, bg=IVORY)
    right.place(relx=0.43, relwidth=0.57, relheight=1)
    box = tk.Frame(right, bg=IVORY)
    box.place(relx=0.5, rely=0.5, anchor="center")
    right.bind(
        "<Configure>", lambda e: box.place_configure(width=min(436, e.width - 64))
    )
    label(box, "ESPACE  DU  PERSONNEL", fg=BLUE, weight="bold", size=9).pack(anchor="w")
    label(box, "Bienvenue", size=25).pack(anchor="w", pady=(7, 0))
    label(box, "Connectez-vous pour ouvrir votre espace de travail.", fg=MUTED).pack(
        anchor="w", pady=(2, 18)
    )
    app.inputs = [None] * 3

    def field(i, caption):
        label(box, caption, weight="bold", size=10).pack(anchor="w", pady=(6, 4))
        row = tk.Frame(
            box, bg="white", highlightthickness=1, highlightbackground="#bdcfc7"
        )
        row.pack(fill="x", pady=(0, 6))
        e = tk.Entry(
            row,
            relief="flat",
            bg="white",
            fg=NAVY,
            insertbackground=BLUE,
            font=("Segoe UI", -16),
            show="" if i == 1 else "•",
        )
        if i != 1:

            def toggle():
                shown = bool(e["show"])
                e.configure(show="" if shown else "•")
                b.configure(text="Masquer" if shown else "Afficher")
                e.focus_set()

            b = button(row, "Afficher", toggle)
            b.configure(fg=BLUE, font=("Segoe UI Semibold", -12))
            b.pack(side="right")
        e.pack(side="left", fill="x", expand=True, padx=12, ipady=10)
        e.bind("<FocusIn>", lambda ev: row.configure(highlightbackground=BLUE))
        e.bind("<FocusOut>", lambda ev: row.configure(highlightbackground="#bdcfc7"))
        e.bind("<Return>", lambda ev: app.login())
        app.inputs[i] = e

    field(1, "Adresse électronique")
    field(2, "Mot de passe Hôtélia")
    app.remember = tk.BooleanVar(value=bool(email))
    tk.Checkbutton(
        box,
        text="Mémoriser mon adresse",
        variable=app.remember,
        bg=IVORY,
        activebackground=IVORY,
        fg=MUTED,
        font=("Segoe UI", -13),
        cursor="hand2",
    ).pack(anchor="w", pady=(1, 10))
    tk.Frame(box, bg="#dae2da", height=1).pack(fill="x", pady=4)
    field(0, "Accès MySQL")
    label(box, "Mot de passe du compte local « hotelia ».", size=9, fg=MUTED).pack(
        anchor="w"
    )
    submit = button(box, "Se connecter     →", app.login, True)
    submit.configure(pady=12, font=("Segoe UI Semibold", -16))
    submit.pack(fill="x", pady=(20, 4))
    app.inputs[1].insert(0, email)
    app.inputs[2 if email else 1].focus_set()


def sidebar(app, pages, user):
    side = tk.Frame(app.root, bg=NAVY, width=192)
    side.pack(side="left", fill="y")
    side.pack_propagate(False)
    label(side, "Hôtélia", size=20, fg=IVORY).pack(anchor="w", padx=18, pady=(8, 0))
    label(side, user, fg=GOLD).pack(anchor="w", padx=18, pady=(0, 6))
    button(side, "Déconnexion", app.login_screen).pack(
        side="bottom", padx=14, pady=10, fill="x"
    )
    app.nav = {}
    for name, t in pages.items():
        if not app.admin and t in ("stats", "utilisateur", "parametre"):
            continue
        b = tk.Button(
            side,
            text=name,
            pady=0,
            bg=NAVY,
            fg="#e6f2ec",
            activebackground=BLUE,
            activeforeground="white",
            anchor="w",
            relief="flat",
            bd=0,
            font=("Segoe UI", -14),
            padx=14,
            cursor="hand2",
            command=lambda n=name: app.show(n),
        )
        b.pack(fill="both", expand=True, padx=8, pady=1)
        app.nav[name] = b
    app.body = tk.Frame(app.root, bg=BG, padx=20, pady=16)
    app.body.pack(side="left", fill="both", expand=True)


def metrics(parent, rates, sales, currency):
    area = tk.Frame(parent, bg=BG)
    area.pack(fill="x", pady=(4, 14))
    for i, (txt, value, color) in enumerate(
        [
            ("Occupation réalisée", f"{rates[0]:.1f} %", BLUE),
            ("Occupation prévue", f"{rates[1]:.1f} %", "#a35336"),
            ("Ventes · " + currency, f"{sales:,.2f}".replace(",", " "), NAVY),
        ]
    ):
        area.columnconfigure(i, weight=3 if i == 2 else 2, uniform="card")
        card = tk.Frame(area, bg="white", padx=12, pady=10)
        card.grid(row=0, column=i, sticky="nsew", padx=(0, 7 if i < 2 else 0))
        label(card, txt, fg=MUTED, size=9).pack(anchor="w")
        label(card, value, fg=color, size=16, weight="bold").pack(anchor="w")
