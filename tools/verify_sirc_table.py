#!/usr/bin/env python3
"""Cross-checks the BRAVIA code table in SonyCommandRepository.kt.

For every code it decodes the Sony command/device fields from the transmitted bit order and
builds the exact ConsumerIrManager timing pattern the app sends, then checks it against SIRC rules.
"""
import re, sys, pathlib

src = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/java/app/sonyir/remote/ir/SonyCommandRepository.kt"
table = re.findall(r"SonyCommand\.(\w+) to SonyCode\((0x[0-9A-Fa-f]+), (\d+)\)", src.read_text())

def bits_on_air(data, n): return [(data >> (n - 1 - k)) & 1 for k in range(n)]
def command(data, n): return sum(b << k for k, b in enumerate(bits_on_air(data, n)[:7]))
def device(data, n): return sum(b << k for k, b in enumerate(bits_on_air(data, n)[7:]))
def frame(data, n):
    f = [2400, 600]
    for b in bits_on_air(data, n): f += [1200 if b else 600, 600]
    f[-1] += 45000 - sum(f)
    return f

errors = 0
print(f"{'command':14} {'hex':>7} bits  cmd  dev   mark/space count  frame µs")
for name, hx, n in table:
    data, n = int(hx, 16), int(n)
    f = frame(data, n)
    ok = n in (12, 15) and data < (1 << n) and sum(f) == 45000 and f[0] == 2400 and all(v > 0 for v in f)
    errors += not ok
    print(f"{name:14} {hx:>7} {n:4} {command(data,n):4}  0x{device(data,n):02X}  {len(f):16}  {sum(f):8} {'OK' if ok else 'FAIL'}")

# Spot checks against independent references
checks = {
    "POWER": (21, 0x01),      # classic Sony TV power command
    "POWER_ON": (0x2E, 0x01), # Sony support: SIRCS category 0x01, data 0x2E
    "VOLUME_UP": (18, 0x01), "VOLUME_DOWN": (19, 0x01), "MUTE": (20, 0x01),
    "DIGIT_1": (0, 0x01), "DIGIT_0": (9, 0x01),
}
lookup = {nm: (int(h, 16), int(b)) for nm, h, b in table}
for nm, (c, d) in checks.items():
    got = (command(*lookup[nm]), device(*lookup[nm]))
    ok = got == (c, d); errors += not ok
    print(f"reference {nm}: expected cmd {c} dev 0x{d:02X}, got cmd {got[0]} dev 0x{got[1]:02X} -> {'OK' if ok else 'FAIL'}")

print(f"\n{len(table)} codes checked, {errors} problem(s)")
sys.exit(1 if errors else 0)
