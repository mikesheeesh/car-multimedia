"""Φτιάχνει νέο splash για το Redmi 7A (pine) αλλάζοντας ΜΟΝΟ τις δύο εικόνες «Redmi».

Χρήση: python make_splash.py splash_orig.img logo.rle24 splash_new.img

Η μορφή του splash είναι Qualcomm «SPLASH!!»: κεφαλίδα 512 bytes
(magic, πλάτος, ύψος, τύπος 1 = RLE24, πλήθος blocks των 512 bytes) και μετά τα δεδομένα.
Στο pine υπάρχουν 4 εικόνες: 1024 (Redmi), 102400 (Fastboot),
716800 (Redmi με ανοιχτή κλειδαριά), 819200 (σφάλμα συστήματος).
"""
import struct
import sys

W, H = 720, 1440
TARGETS = (1024, 716800)  # οι δύο εικόνες «Redmi»


def offsets(img):
    out, i = [], img.find(b"SPLASH!!")
    while i >= 0:
        out.append(i)
        i = img.find(b"SPLASH!!", i + 8)
    return out


def decode(buf, npix):
    out, i = bytearray(), 0
    while len(out) < npix * 3:
        c = buf[i]
        i += 1
        n = (c & 0x7F) + 1
        if c & 0x80:
            out += buf[i:i + 3] * n
            i += 3
        else:
            out += buf[i:i + 3 * n]
            i += 3 * n
    return bytes(out[:npix * 3])


def main():
    orig = open(sys.argv[1], "rb").read()
    rle = open(sys.argv[2], "rb").read()
    offs = offsets(orig)
    if offs != [1024, 102400, 716800, 819200]:
        sys.exit("Απρόσμενη δομή splash: %r. Σταματάω." % offs)
    for o in offs:
        _, w, h, typ, _ = struct.unpack_from("<8sIIII", orig, o)
        if (w, h, typ) != (W, H, 1):
            sys.exit("Απρόσμενη εικόνα στο %d: %dx%d τύπος %d. Σταματάω." % (o, w, h, typ))

    expected = decode(rle, W * H)  # ελέγχει και ότι τα δεδομένα αποσυμπιέζονται πλήρως
    blocks = (len(rle) + 511) // 512
    header = struct.pack("<8sIIII", b"SPLASH!!", W, H, 1, blocks).ljust(512, b"\x00")
    payload = header + rle.ljust(blocks * 512, b"\x00")

    new = bytearray(orig)
    for o in TARGETS:
        end = offs[offs.index(o) + 1]
        if len(payload) > end - o:
            sys.exit("Το νέο logo δεν χωράει στο %d (%d > %d)." % (o, len(payload), end - o))
        new[o:end] = payload.ljust(end - o, b"\x00")

    # Έλεγχοι: ίδιο μέγεθος, ίδια bytes εκτός των δύο περιοχών, σωστή αποσυμπίεση.
    assert len(new) == len(orig)
    changed = [(o, offs[offs.index(o) + 1]) for o in TARGETS]
    outside = bytes(orig[:changed[0][0]]) + bytes(orig[changed[0][1]:changed[1][0]]) + bytes(orig[changed[1][1]:])
    outside_new = bytes(new[:changed[0][0]]) + bytes(new[changed[0][1]:changed[1][0]]) + bytes(new[changed[1][1]:])
    assert outside == outside_new, "άλλαξαν bytes εκτός των δύο εικόνων"
    for o in TARGETS:
        _, w, h, typ, b = struct.unpack_from("<8sIIII", new, o)
        assert (w, h, typ, b) == (W, H, 1, blocks)
        assert decode(bytes(new[o + 512:o + 512 + b * 512]), W * H) == expected
    open(sys.argv[3], "wb").write(new)
    print("OK: νέο splash %d bytes, logo %d bytes (%d blocks) στα %s" % (len(new), len(rle), blocks, TARGETS))


if __name__ == "__main__":
    main()
