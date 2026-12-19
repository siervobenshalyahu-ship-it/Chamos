# Sonidos instrumentales originales de Chamos (sintetizados): salsa baul, merengue, regueton viejo y musica llanera.
# 9 de mensajes (chamos_msg_2..10) y 9 de llamadas (chamos_llam_2..10); el 1 de cada grupo es message.mp3 / chamos_llamada.mp3.
# Uso: python3 generar_generos.py
import numpy as np, subprocess, wave, os
SR = 44100
rs = np.random.RandomState(7)
def nota_midi(m): return 440.0 * 2 ** ((m - 69) / 12)
class Mezcla:
    def __init__(s, dur): s.y = np.zeros(int(SR * dur) + SR)
    def poner(s, t, x, g=1.0):
        i = int(t * SR)
        if i < 0 or i >= len(s.y): return
        x = x[: len(s.y) - i]; s.y[i:i + len(x)] += g * x
    def salir(s, dur):
        y = s.y[: int(SR * dur)].copy()
        f = int(SR * 0.04); y[-f:] *= np.linspace(1, 0, f)
        y /= max(1e-6, np.abs(y).max()); return y * 0.85
def env(n, atk=0.005, dec=3.0):
    t = np.arange(n) / SR; a = np.minimum(1, t / max(atk, 1e-4)); return a * np.exp(-dec * t)
def cuerda(f, dur=1.0, bril=0.996):
    n = int(SR * dur); p = max(2, int(SR / f)); buf = rs.uniform(-1, 1, p); out = np.empty(n)
    for i in range(n):
        j = i % p; out[i] = buf[j]; buf[j] = bril * 0.5 * (buf[j] + buf[(j + 1) % p])
    return out * np.linspace(1, 0, n) ** 0.5
def piano(f, dur=0.7):
    n = int(SR * dur); t = np.arange(n) / SR; y = np.zeros(n)
    for h, a, d in ((1, 1, 3.5), (2, .6, 5), (3, .35, 7), (4, .2, 9), (5, .1, 11)): y += a * np.sin(2 * np.pi * f * h * t) * np.exp(-d * t)
    return y * np.minimum(1, t / 0.003)
def acordeon(f, dur=0.5, vib=5.5):
    n = int(SR * dur); t = np.arange(n) / SR; y = np.zeros(n)
    for det in (-0.004, 0.004):
        ph = 2 * np.pi * f * (1 + det) * t + 0.03 * np.sin(2 * np.pi * vib * t)
        for h in range(1, 9): y += np.sin(h * ph) / h
    return y * np.minimum(1, t / 0.02) * np.exp(-1.2 * t) * (0.8 + 0.2 * np.sin(2 * np.pi * vib * t))
def metal(f, dur=0.3):
    n = int(SR * dur); t = np.arange(n) / SR; y = np.zeros(n)
    for det in (-0.003, 0.003):
        for h in range(1, 13): y += np.sin(2 * np.pi * f * (1 + det) * h * t) / h ** 0.9
    return y * np.minimum(1, t / 0.015) * np.exp(-3 * t)
def sinte(f, dur=0.3):
    n = int(SR * dur); t = np.arange(n) / SR
    y = np.sign(np.sin(2 * np.pi * f * t)) * 0.5 + np.sin(2 * np.pi * f * 1.5 * t) * 0.3
    return y * np.minimum(1, t / 0.005) * np.exp(-4 * t)
def bajo(f, dur=0.3):
    n = int(SR * dur); t = np.arange(n) / SR
    return (np.sin(2 * np.pi * f * t) + 0.4 * np.sin(4 * np.pi * f * t)) * np.minimum(1, t / 0.005) * np.exp(-5 * t)
def conga(grave=False, dur=0.25):
    n = int(SR * dur); t = np.arange(n) / SR; f = (170 if grave else 260) * (1 + 0.5 * np.exp(-30 * t))
    return (np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-14 * t) + 0.2 * rs.uniform(-1, 1, n) * np.exp(-60 * t))
def cencerro(dur=0.25):
    n = int(SR * dur); t = np.arange(n) / SR
    return (np.sign(np.sin(2 * np.pi * 562 * t)) + np.sign(np.sin(2 * np.pi * 845 * t))) * 0.25 * np.exp(-14 * t)
def clave(dur=0.12):
    n = int(SR * dur); t = np.arange(n) / SR; return np.sin(2 * np.pi * 2400 * t) * np.exp(-60 * t)
def ruido_alto(dur, dec):
    n = int(SR * dur); r = np.diff(rs.uniform(-1, 1, n + 1)); t = np.arange(n) / SR; return r * np.exp(-dec * t)
def guira(dur=0.09): return ruido_alto(dur, 35) * 0.7
def maraca(dur=0.1): return ruido_alto(dur, 28) * 0.6
def tambora(dur=0.25):
    n = int(SR * dur); t = np.arange(n) / SR; f = 110 * (1 + 0.6 * np.exp(-25 * t))
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-12 * t) + 0.25 * rs.uniform(-1, 1, n) * np.exp(-50 * t)
def bombo(dur=0.3):
    n = int(SR * dur); t = np.arange(n) / SR; f = 45 + 90 * np.exp(-30 * t)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-9 * t)
def caja(dur=0.2):
    n = int(SR * dur); t = np.arange(n) / SR
    return (0.6 * rs.uniform(-1, 1, n) * np.exp(-22 * t) + 0.5 * np.sin(2 * np.pi * 190 * t) * np.exp(-25 * t))
def hat(dur=0.05): return ruido_alto(dur, 90) * 0.5
def arpa(m, dur=1.2): return cuerda(nota_midi(m), dur, 0.998)
def cuatro(m, dur=0.6): return cuerda(nota_midi(m), dur, 0.995)
def guardar(m, dur, nombre):
    y = m.salir(dur); w = nombre + ".wav"
    with wave.open(w, "wb") as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((y * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", w, "-codec:a", "libmp3lame", "-b:a", "80k", nombre + ".mp3"], check=True)
    os.remove(w)

# ---------------- MENSAJES (1 a 2 s) ----------------
def msg2():  # salsa baul: piano + cencerro
    m = Mezcla(2); b = 60 / 190
    for k, n in enumerate((69, 72, 76, 81)): m.poner(k * b / 2, piano(nota_midi(n)), 0.8)
    m.poner(0, cencerro(), 0.5); m.poner(b, cencerro(), 0.4); m.poner(0, conga(), 0.6); m.poner(b, conga(True), 0.6)
    guardar(m, 1.5, "chamos_msg_2")
def msg3():  # salsa baul: conga y cuerno
    m = Mezcla(2); b = 60 / 190
    for k in range(4): m.poner(k * b / 2, conga(k % 2 == 1), 0.7)
    m.poner(0, clave(), 0.8); m.poner(b * 1.5, clave(), 0.8)
    m.poner(b * 2, metal(nota_midi(76)), 0.5); m.poner(b * 2, metal(nota_midi(81)), 0.4)
    guardar(m, 1.6, "chamos_msg_3")
def msg4():  # merengue: tambora y guira
    m = Mezcla(2); b = 60 / 140
    for k in range(4): m.poner(k * b / 2, tambora(), 0.7 if k % 2 == 0 else 0.4)
    for k in range(8): m.poner(k * b / 4, guira(), 0.6)
    guardar(m, 1.3, "chamos_msg_4")
def msg5():  # merengue: acordeon
    m = Mezcla(2); b = 60 / 140
    for k, n in enumerate((67, 71, 74, 79)): m.poner(k * b / 2, acordeon(nota_midi(n), 0.4), 0.5)
    m.poner(0, tambora(), 0.6); m.poner(b, tambora(), 0.5)
    for k in range(6): m.poner(k * b / 3, guira(), 0.4)
    guardar(m, 1.5, "chamos_msg_5")
def msg6():  # regueton viejo: dembow
    m = Mezcla(2); s = 60 / 92 / 4
    for p in (0, 4, 8, 12): m.poner(p * s, bombo(), 0.9)
    for p in (3, 6, 11, 14): m.poner(p * s, caja(), 0.7)
    for p in range(16): m.poner(p * s, hat(), 0.4)
    guardar(m, 1.8, "chamos_msg_6")
def msg7():  # regueton viejo: sintetizador
    m = Mezcla(2); s = 60 / 92 / 4
    m.poner(0, bombo(), 0.9); m.poner(3 * s, caja(), 0.6); m.poner(0, bajo(nota_midi(33), 0.4), 0.8)
    for k, n in enumerate((69, 72, 76)): m.poner((4 + k * 2) * s, sinte(nota_midi(n)), 0.5)
    guardar(m, 1.6, "chamos_msg_7")
def msg8():  # llanera: arpa
    m = Mezcla(2); 
    for k, n in enumerate((60, 64, 67, 72, 76, 79, 84)): m.poner(k * 0.07, arpa(n, 1.4), 0.7)
    guardar(m, 1.8, "chamos_msg_8")
def msg9():  # llanera: cuatro y maracas
    m = Mezcla(2); b = 60 / 150
    for k in range(6):
        m.poner(k * b / 2 * 1.0, maraca(), 0.7 if k % 3 == 0 else 0.4)
    for k, n in enumerate((55, 59, 62, 67)): m.poner(k * 0.03, cuatro(n), 0.7)
    for k, n in enumerate((55, 59, 62, 67)): m.poner(b * 1.5 + k * 0.03, cuatro(n), 0.6)
    guardar(m, 1.6, "chamos_msg_9")
def msg10():  # joropo corto: arpa con maracas
    m = Mezcla(2); b = 60 / 160
    for k, n in enumerate((67, 71, 74, 79, 74, 79)): m.poner(k * b / 2, arpa(n, 0.8), 0.7)
    for k in range(6): m.poner(k * b / 2, maraca(), 0.5)
    guardar(m, 1.6, "chamos_msg_10")

# ---------------- LLAMADAS (~4 s, se repiten) ----------------
def llam2():  # salsa baul: montuno de piano
    m = Mezcla(4.2); b = 60 / 185
    prog = [(57, 60, 64), (62, 65, 69), (64, 68, 71), (57, 60, 64)]
    for c, acorde in enumerate(prog):
        for k, n in enumerate((acorde[0], acorde[1], acorde[2], acorde[1] + 12, acorde[2], acorde[1])):
            m.poner((c * 3 + k * 0.5) * b, piano(nota_midi(n + 12)), 0.7)
        m.poner(c * 3 * b, bajo(nota_midi(acorde[0] - 24), 0.5), 0.8)
    for k in range(13): m.poner(k * b, conga(k % 2 == 1), 0.5)
    guardar(m, 4.0, "chamos_llam_2")
def llam3():  # salsa baul: metales y cencerro
    m = Mezcla(4.2); b = 60 / 185
    for k in range(14): m.poner(k * b, cencerro(), 0.35 if k % 2 else 0.5)
    for p in (0, 3, 6, 10, 13): m.poner(p * b / 1.0 * 0.5 * 2 / 2, clave(), 0.7)
    for k, (t, n) in enumerate(((0, 69), (1, 72), (2, 76), (4, 81), (5, 76), (6, 72), (8, 69), (9, 76), (10, 81))): m.poner(t * b * 1.0, metal(nota_midi(n), 0.35), 0.45)
    for k in range(13): m.poner(k * b, conga(k % 2 == 1), 0.45)
    guardar(m, 4.0, "chamos_llam_3")
def llam4():  # merengue: acordeon
    m = Mezcla(4.2); b = 60 / 150
    mel = (67, 71, 74, 71, 67, 71, 74, 79, 78, 74, 71, 74)
    for k, n in enumerate(mel): m.poner(k * b / 2, acordeon(nota_midi(n), 0.3), 0.5)
    for k in range(20): m.poner(k * b / 4, guira(), 0.4)
    for k in range(10): m.poner(k * b / 2, tambora(), 0.6 if k % 2 == 0 else 0.35)
    guardar(m, 4.0, "chamos_llam_4")
def llam5():  # merengue: tambora y guira con metal
    m = Mezcla(4.2); b = 60 / 150
    for k in range(24): m.poner(k * b / 4, guira(), 0.5)
    for k in range(12): m.poner(k * b / 2, tambora(), 0.7 if k % 2 == 0 else 0.4)
    for k, n in enumerate((62, 67, 71, 67, 62, 67, 71, 74)): m.poner(k * b, metal(nota_midi(n), 0.25), 0.4)
    guardar(m, 4.0, "chamos_llam_5")
def llam6():  # regueton viejo: dembow con sinte
    m = Mezcla(4.2); s = 60 / 92 / 4
    for rep in range(3):
        o = rep * 16 * s
        for p in (0, 4, 8, 12): m.poner(o + p * s, bombo(), 0.9)
        for p in (3, 6, 11, 14): m.poner(o + p * s, caja(), 0.7)
        for p in range(16): m.poner(o + p * s, hat(), 0.35)
        for p, n in ((0, 69), (3, 72), (6, 76), (10, 72), (12, 69)): m.poner(o + p * s, sinte(nota_midi(n), 0.3), 0.4)
    guardar(m, 4.0, "chamos_llam_6")
def llam7():  # regueton viejo: bajo
    m = Mezcla(4.2); s = 60 / 92 / 4
    for rep in range(3):
        o = rep * 16 * s
        for p in (0, 4, 8, 12): m.poner(o + p * s, bombo(), 0.9)
        for p in (3, 6, 11, 14): m.poner(o + p * s, caja(), 0.6)
        for p, n in ((0, 33), (3, 33), (6, 36), (8, 38), (11, 36), (14, 31)): m.poner(o + p * s, bajo(nota_midi(n), 0.4), 0.8)
        for p in range(0, 16, 2): m.poner(o + p * s, hat(), 0.35)
    guardar(m, 4.0, "chamos_llam_7")
def llam8():  # llanera: arpa (pajarillo)
    m = Mezcla(4.2); b = 60 / 170
    prog = [(60, 64, 67, 72, 76, 79), (55, 59, 62, 67, 71, 74), (60, 64, 67, 72, 76, 79), (55, 59, 62, 67, 71, 74)]
    for c, ac in enumerate(prog):
        for k, n in enumerate(ac + ac[::-1][1:5]): m.poner((c * 5 + k * 0.5) * b * 0.8, arpa(n, 0.9), 0.6)
    guardar(m, 4.0, "chamos_llam_8")
def llam9():  # llanera: cuatro y maracas en 6/8
    m = Mezcla(4.2); b = 60 / 170
    for c in range(6):
        o = c * 3 * b
        for k in range(6): m.poner(o + k * b / 2, maraca(), 0.65 if k in (0, 3) else 0.35)
        ac = (55, 59, 62, 67) if c % 2 == 0 else (62, 66, 69, 74)
        for k, n in enumerate(ac): m.poner(o + k * 0.025, cuatro(n), 0.6)
        for k, n in enumerate(ac): m.poner(o + 1.5 * b + k * 0.025, cuatro(n), 0.5)
    guardar(m, 4.0, "chamos_llam_9")
def llam10():  # fiesta Chamos: llanero + salsa + dembow
    m = Mezcla(4.2); b = 60 / 170
    for k, n in enumerate((67, 71, 74, 79, 74, 71, 67, 71, 74, 79, 83, 79)): m.poner(k * b / 2, arpa(n, 0.7), 0.5)
    for k in range(12): m.poner(k * b / 2, conga(k % 2 == 1), 0.45)
    for p in (0, 2, 4, 6, 8, 10): m.poner(p * b / 2, bombo(), 0.6)
    for k in range(24): m.poner(k * b / 4, maraca(), 0.3)
    for k, n in enumerate((79, 83, 86)): m.poner(5 * b + k * b / 2, metal(nota_midi(n), 0.3), 0.4)
    guardar(m, 4.0, "chamos_llam_10")
for f in (msg2, msg3, msg4, msg5, msg6, msg7, msg8, msg9, msg10, llam2, llam3, llam4, llam5, llam6, llam7, llam8, llam9, llam10):
    f(); print("listo", f.__name__)
