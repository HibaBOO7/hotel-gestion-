import tkinter as tk
from app import App
from design import metrics, sidebar
from app import PAGES

root = tk.Tk()
app = App(root, 12345)
root.maxsize(2200, 1400)
for w, h in [(860, 580), (1160, 720), (1728, 950)]:
    root.geometry(f"{w}x{h}+0+0")
    root.update()
    assert (root.winfo_width(), root.winfo_height()) == (w, h)
    box = app.inputs[0].master.master
    print(w, h, box.winfo_y(), box.winfo_height(), root.winfo_height())
    assert (
        box.winfo_y() >= 0 and box.winfo_y() + box.winfo_height() <= root.winfo_height()
    )
    for e in app.inputs:
        assert e.winfo_width() > 150
    for e in app.inputs[::2]:
        b = next(x for x in e.master.winfo_children() if isinstance(x, tk.Button))
        b.invoke()
        assert not e["show"]
        b.invoke()
        assert e["show"]
app.clear()
root.geometry("860x580")
app.admin = True
sidebar(app, PAGES, "Amine")


class Sample:
    def access(self, *args):
        pass

    def rows(self, *args):
        return [{"id": 2, "numero": "200"}, {"id": 1, "numero": "100"}]

    def month(self, *args):
        return [dict(offre=20, occupe=10, prevu=15, ventes=35000)]

    def one(self, *args):
        return {"devise": "MAD"}


app.h = Sample()
from datetime import date

app.day = date.today()
for name in ("Tableau de bord", "Réservations", "Clients", "Chambres"):
    app.show(name)
    root.update()
    for b in app.nav.values():
        assert b.winfo_ismapped() and b.winfo_height() >= 20
    for bar in app.body.winfo_children():
        for b in bar.winfo_children():
            if isinstance(b, tk.Button):
                assert b.winfo_ismapped() and b.winfo_width() >= b.winfo_reqwidth(), b[
                    "text"
                ]
    if name == "Clients":
        root.tk.call(app.grid.heading("id", "command"))
        assert app.grid.get_children()[0] == "1"
print("PASS sidebar, dashboard, action buttons, sorting")
app.h = None
app.close()
print("PASS login layout and independent password controls")
