# Genera los sonidos propios de Chamos (originales, cuerdas pulsadas tipo cuatro). Uso: python3 generar.py
import numpy as np, subprocess, wave, os
SR = 44100
def cuerda(f, dur, brillo=0.996):
    n = int(SR * dur); p = int(SR / f)
    buf = np.random.RandomState(int(f)).uniform(-1, 1, p)
    out = np.zeros(n)
    for i in range(n):
        out[i] = buf[i % p]
        buf[i % p] = brillo * 0.5 * (buf[i % p] + buf[(i + 1) % p])
    return out * np.linspace(1, 0.0, n) ** 0.6
def mezcla(notas, total):
    y = np.zeros(int(SR * total))
    for t, f, d, g in notas:
        s = cuerda(f, d); i = int(SR * t); y[i:i + len(s)] += g * s[: len(y) - i]
    y /= max(1e-6, np.abs(y).max()); return (y * 0.85)
def guardar(y, nombre):
    w = nombre + ".wav"
    with wave.open(w, "wb") as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((y * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", w, "-codec:a", "libmp3lame", "-b:a", "96k", nombre + ".mp3"], check=True)
    os.remove(w)
# Mensaje: dos notas que suben (Mi5 - La5), corto y alegre
guardar(mezcla([(0.0, 659.25, 0.9, 1.0), (0.16, 880.0, 1.1, 1.0)], 1.3), "message")
# Suave (la opción "fade"): una sola nota con su quinta
guardar(mezcla([(0.0, 523.25, 1.2, 1.0), (0.05, 783.99, 1.2, 0.5)], 1.4), "chamos_suave")
# Llamada: joropo corto repetido (6 notas) durante unos 4 s; Android lo repite mientras suena
frase = [(0.00, 392.0), (0.18, 493.88), (0.36, 587.33), (0.54, 783.99), (0.90, 587.33), (1.08, 783.99)]
notas = []
for rep in (0.0, 2.0):
    notas += [(rep + t, f, 0.8, 1.0) for t, f in frase]
guardar(mezcla(notas, 4.0), "chamos_llamada")
