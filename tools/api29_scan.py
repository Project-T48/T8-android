"""Which calls of our code would fail on Android 10 (API 29)?

Reads the API 29 android.jar (members and hierarchy), the class files of our code (T8, T7, T6, globalModel,
globalEncrypt-vector, globalEncrypt-core) and the dex files of the built APK. A reference is reported when it does not
resolve in API 29 AND it is still present in the APK's dex (D8 rewrites what it backports, so a backported call no
longer appears there with its JDK owner).

usage: api29_scan.py ANDROID_JAR APK OUT_TXT JAR_OR_DIR...
"""
import struct
import sys
import zipfile
from collections import defaultdict
from pathlib import Path

PLATFORM = ('java/', 'javax/', 'android/', 'dalvik/', 'org/json/', 'org/w3c/', 'org/xml/', 'sun/', 'libcore/')
POLYMORPHIC = {'java/lang/invoke/MethodHandle', 'java/lang/invoke/VarHandle'}


# ------------------------------------------------------------------ class files

def parse_class(data):
    if data[:4] != b'\xca\xfe\xba\xbe':
        return None
    pos = 8
    count = struct.unpack('>H', data[pos:pos + 2])[0]
    pos += 2
    cp = [None] * count
    i = 1
    while i < count:
        tag = data[pos]
        pos += 1
        if tag == 1:
            ln = struct.unpack('>H', data[pos:pos + 2])[0]
            cp[i] = ('utf8', data[pos + 2:pos + 2 + ln].decode('utf-8', 'replace'))
            pos += 2 + ln
        elif tag in (3, 4):
            pos += 4
        elif tag in (5, 6):
            pos += 8
            i += 1
        elif tag == 7:
            cp[i] = ('class', struct.unpack('>H', data[pos:pos + 2])[0])
            pos += 2
        elif tag in (8, 16, 19, 20):
            pos += 2
        elif tag in (9, 10, 11):
            a, b = struct.unpack('>HH', data[pos:pos + 4])
            cp[i] = ({9: 'field', 10: 'method', 11: 'imethod'}[tag], a, b)
            pos += 4
        elif tag == 12:
            a, b = struct.unpack('>HH', data[pos:pos + 4])
            cp[i] = ('nat', a, b)
            pos += 4
        elif tag == 15:
            pos += 3
        elif tag in (17, 18):
            pos += 4
        else:
            raise ValueError(f'bad tag {tag}')
        i += 1

    def utf(k):
        return cp[k][1]

    def cls(k):
        return utf(cp[k][1])

    access, this, sup = struct.unpack('>HHH', data[pos:pos + 6])
    pos += 6
    n_if = struct.unpack('>H', data[pos:pos + 2])[0]
    pos += 2
    interfaces = [cls(struct.unpack('>H', data[pos + 2 * j:pos + 2 * j + 2])[0]) for j in range(n_if)]
    pos += 2 * n_if
    members = set()
    for kind in ('F', 'M'):
        n = struct.unpack('>H', data[pos:pos + 2])[0]
        pos += 2
        for _ in range(n):
            _, name, desc, attrs = struct.unpack('>HHHH', data[pos:pos + 8])
            pos += 8
            members.add((kind, utf(name), utf(desc)))
            for _ in range(attrs):
                ln = struct.unpack('>I', data[pos + 2:pos + 6])[0]
                pos += 6 + ln
    refs = set()
    for entry in cp:
        if entry and entry[0] in ('field', 'method', 'imethod'):
            owner = cls(entry[1])
            nat = cp[entry[2]]
            refs.add(('F' if entry[0] == 'field' else 'M', owner, utf(nat[1]), utf(nat[2])))
    return {'name': cls(this), 'super': cls(sup) if sup else None, 'interfaces': interfaces, 'members': members,
            'refs': refs}


def classes_of(path):
    path = Path(path)
    if path.is_dir():
        for f in path.rglob('*.class'):
            yield f.read_bytes()
    else:
        with zipfile.ZipFile(path) as z:
            for n in z.namelist():
                if n.endswith('.class') and not n.startswith('META-INF/versions/'):
                    yield z.read(n)


# ------------------------------------------------------------------ dex

def uleb(data, pos):
    result = shift = 0
    while True:
        b = data[pos]
        pos += 1
        result |= (b & 0x7f) << shift
        if b < 0x80:
            return result, pos
        shift += 7


def dex_refs(data):
    def u32(o):
        return struct.unpack('<I', data[o:o + 4])[0]
    string_ids_size, string_ids_off = u32(56), u32(60)
    type_ids_size, type_ids_off = u32(64), u32(68)
    proto_ids_off = u32(76)
    field_ids_size, field_ids_off = u32(80), u32(84)
    method_ids_size, method_ids_off = u32(88), u32(92)

    def string(k):
        off = u32(string_ids_off + 4 * k)
        _, p = uleb(data, off)
        end = data.index(b'\x00', p)
        return data[p:end].decode('utf-8', 'replace')

    def typ(k):
        return string(u32(type_ids_off + 4 * k))

    def type_list(off):
        if off == 0:
            return []
        n = u32(off)
        return [typ(struct.unpack('<H', data[off + 4 + 2 * j:off + 6 + 2 * j])[0]) for j in range(n)]

    def proto(k):
        base = proto_ids_off + 12 * k
        ret = typ(u32(base + 4))
        params = type_list(u32(base + 8))
        return '(' + ''.join(params) + ')' + ret

    def binname(t):
        return t[1:-1] if t.startswith('L') else t

    refs = set()
    for k in range(method_ids_size):
        base = method_ids_off + 8 * k
        c, p = struct.unpack('<HH', data[base:base + 4])
        refs.add(('M', binname(typ(c)), string(u32(base + 4)), proto(p)))
    for k in range(field_ids_size):
        base = field_ids_off + 8 * k
        c, t = struct.unpack('<HH', data[base:base + 4])
        refs.add(('F', binname(typ(c)), string(u32(base + 4)), typ(t)))
    return refs


# ------------------------------------------------------------------ resolution

def main():
    android_jar, apk, out = sys.argv[1], sys.argv[2], sys.argv[3]
    platform = {}
    for data in classes_of(android_jar):
        c = parse_class(data)
        if c:
            platform[c['name']] = c
    ours = {}
    origin = {}
    for src in sys.argv[4:]:
        for data in classes_of(src):
            c = parse_class(data)
            if c:
                ours[c['name']] = c
                origin[c['name']] = Path(src).name
    in_dex = set()
    with zipfile.ZipFile(apk) as z:
        for n in z.namelist():
            if n.endswith('.dex'):
                in_dex |= dex_refs(z.read(n))

    memo = {}

    def resolves(kind, owner, name, desc, seen=None):
        key = (kind, owner, name, desc)
        if key in memo:
            return memo[key]
        seen = seen or set()
        if owner in seen:
            return False
        seen.add(owner)
        c = platform.get(owner) or ours.get(owner)
        if c is None:
            memo[key] = None  # unknown class
            return None
        if kind == 'M' and owner in POLYMORPHIC and any(m[1] == name for m in c['members'] if m[0] == 'M'):
            memo[key] = True
            return True
        if (kind, name, desc) in c['members']:
            memo[key] = True
            return True
        if kind == 'M' and name == '<init>':
            memo[key] = False
            return False
        parents = ([c['super']] if c['super'] else []) + c['interfaces']
        unknown = False
        for p in parents:
            r = resolves(kind, p, name, desc, seen)
            if r:
                memo[key] = True
                return True
            if r is None:
                unknown = True
        memo[key] = None if unknown else False
        return memo[key]

    missing = defaultdict(set)
    unknown = defaultdict(set)
    for cname, c in ours.items():
        for ref in c['refs']:
            kind, owner, name, desc = ref
            if owner in ours and not owner.startswith(PLATFORM):
                # our own class: only interesting when the member comes from a platform parent
                r = resolves(kind, owner, name, desc)
            elif owner.startswith(PLATFORM):
                if owner not in platform:
                    if ref in in_dex:
                        missing[f'CLASSE ABSENTE {owner}'].add(f'{origin[cname]} {cname}')
                    continue
                r = resolves(kind, owner, name, desc)
            else:
                continue
            if r is False and ref in in_dex:
                missing[f'{owner}.{name}{desc}'].add(f'{origin[cname]} {cname}')
            elif r is None and owner.startswith(PLATFORM) and ref in in_dex:
                unknown[f'{owner}.{name}{desc}'].add(f'{origin[cname]} {cname}')

    lines = [f'# Absent at API 29 and still in the APK dex: {len(missing)}']
    for k in sorted(missing):
        lines.append(k)
        for who in sorted(missing[k]):
            lines.append('    ' + who)
    lines.append(f'# Unresolved hierarchy (parent outside android.jar): {len(unknown)}')
    for k in sorted(unknown):
        lines.append(k + '   <- ' + ', '.join(sorted(unknown[k])[:3]))
    Path(out).write_text('\n'.join(lines) + '\n', encoding='utf-8')
    print(f'platform classes {len(platform)}, our classes {len(ours)}, dex refs {len(in_dex)}, '
          f'missing {len(missing)}, unresolved {len(unknown)}')


if __name__ == '__main__':
    main()
