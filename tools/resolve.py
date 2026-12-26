#!/usr/bin/env python3
"""Minimal Maven dependency resolver for building Android APKs on-device.

Downloads POMs, walks transitive dependencies, extracts AAR classes.jar and
JARs into a flat directory used as the compile classpath. No Gradle required.
"""
import os
import sys
import re
import json
import zipfile
import urllib.request
import xml.etree.ElementTree as ET
from urllib.parse import urlparse

REPOS = [
    "https://dl.google.com/dl/android/maven2/",
    "https://repo1.maven.org/maven2/",
]

SKIP_GROUPS = {"org.jetbrains.kotlin"}  # provided by kotlinc distribution
SKIP_ARTIFACTS = {
    "kotlin-stdlib", "kotlin-stdlib-jdk7", "kotlin-stdlib-jdk8",
    "kotlin-stdlib-common", "annotations", "collection-ktx", "lifecycle-common-java8",
}

NS = "{http://maven.apache.org/POM/4.0.0}"


def tag(elem, name):
    return elem.find(NS + name)


def clean_version(v):
    """Turn Maven ranges like [1.7.5] or [1.7.0,1.8.0) into a concrete version."""
    if not v:
        return v
    v = v.strip()
    if v.startswith("[") or v.startswith("("):
        inner = v.strip("[]()")
        parts = [p for p in inner.split(",") if p.strip()]
        if not parts:
            return ""
        return parts[0].strip()
    return v


def _vkey(v):
    out = []
    for part in re.split(r"[.\-+]", v):
        m = re.match(r"^(\d+)(.*)$", part)
        if m:
            out.append((0, int(m.group(1)), m.group(2)))
        else:
            out.append((1, 0, part))
    return out


def version_gt(a, b):
    if a == b:
        return False
    try:
        return _vkey(a) > _vkey(b)
    except Exception:
        return False


def fetch(url, dest):
    if os.path.exists(dest) and os.path.getsize(dest) > 0:
        return True
    req = urllib.request.Request(url, headers={"User-Agent": "allinonepro-build/1.0"})
    try:
        with urllib.request.urlopen(req, timeout=90) as r:
            data = r.read()
    except Exception:
        return False
    os.makedirs(os.path.dirname(dest), exist_ok=True)
    with open(dest, "wb") as f:
        f.write(data)
    return True


class Resolver:
    def __init__(self, cache):
        self.cache = cache
        os.makedirs(cache, exist_ok=True)
        self.poms = {}
        self.resolved = {}   # (group, artifact) -> version
        self.order = []
        self.packages = []   # aar files with res/ for resource merging
        self.manifests = []  # aar AndroidManifest.xml

    def path_for(self, group, artifact, version, ext):
        return os.path.join(self.cache, group, artifact, version,
                            f"{artifact}-{version}.{ext}")

    def download(self, group, artifact, version, ext):
        dest = self.path_for(group, artifact, version, ext)
        if os.path.exists(dest) and os.path.getsize(dest) > 0:
            return dest
        for repo in REPOS:
            url = f"{repo}{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}.{ext}"
            if fetch(url, dest):
                return dest
        return None

    def get_pom(self, group, artifact, version):
        key = (group, artifact, version)
        if key in self.poms:
            return self.poms[key]
        dest = self.download(group, artifact, version, "pom")
        if not dest:
            self.poms[key] = None
            return None
        try:
            root = ET.parse(dest).getroot()
        except Exception:
            self.poms[key] = None
            return None
        self.poms[key] = root
        return root

    def props(self, root, extra=None):
        p = {"project.version": "", "project.groupId": "", "project.artifactId": ""}
        parent = tag(root, "parent")
        if parent is not None:
            for k, v in (("version", "project.parent.version"),
                         ("groupId", "project.parent.groupId")):
                e = tag(parent, k)
                if e is not None and e.text:
                    p[v] = e.text
        for k, v in (("version", "project.version"), ("groupId", "project.groupId"),
                     ("artifactId", "project.artifactId")):
            e = tag(root, k)
            if e is not None and e.text:
                p[v] = e.text
        pr = tag(root, "properties")
        if pr is not None:
            for c in pr:
                name = c.tag.replace(NS, "")
                p[name] = (c.text or "").strip()
        if extra:
            p.update(extra)
        return p

    def interp(self, value, props):
        if not value:
            return value
        for _ in range(4):
            m = re.findall(r"\$\{([^}]+)\}", value)
            if not m:
                break
            for k in m:
                value = value.replace("${" + k + "}", props.get(k, ""))
        return value.strip()

    def deps_of(self, root, props):
        managed = {}
        dm = tag(root, "dependencyManagement")
        if dm is not None:
            for d in dm.iter(NS + "dependency"):
                g = self.interp((tag(d, "groupId").text if tag(d, "groupId") is not None else ""), props)
                a = self.interp((tag(d, "artifactId").text if tag(d, "artifactId") is not None else ""), props)
                v = self.interp((tag(d, "version").text if tag(d, "version") is not None else ""), props)
                if g and a and v:
                    managed[(g, a)] = v
        out = []
        deps = tag(root, "dependencies")
        if deps is None:
            return out
        for d in deps.findall(NS + "dependency"):
            g = self.interp(tag(d, "groupId").text or "", props) if tag(d, "groupId") is not None else ""
            a = self.interp(tag(d, "artifactId").text or "", props) if tag(d, "artifactId") is not None else ""
            v = self.interp(tag(d, "version").text or "", props) if tag(d, "version") is not None else ""
            scope = (tag(d, "scope").text or "compile") if tag(d, "scope") is not None else "compile"
            opt = (tag(d, "optional").text or "false") if tag(d, "optional") is not None else "false"
            typ = (tag(d, "type").text or "") if tag(d, "type") is not None else ""
            if not v:
                v = managed.get((g, a), "")
            if scope in ("test", "provided", "system") or opt == "true":
                continue
            if typ in ("pom", "module"):
                continue
            if not g or not a or not v:
                continue
            out.append((g, a, v))
        return out

    def resolve(self, coords, depth=0):
        pinned = {(g, a): v for (g, a, v) in coords}
        chosen = dict(pinned)
        for _ in range(6):
            queue = [(g, a, chosen.get((g, a), v)) for (g, a, v) in coords]
            seen = set()
            changed = False
            while queue:
                g, a, v = queue.pop(0)
                if g in SKIP_GROUPS or a in SKIP_ARTIFACTS:
                    continue
                if (g, a) in seen:
                    continue
                seen.add((g, a))
                cur = chosen.get((g, a))
                if cur is None:
                    chosen[(g, a)] = v
                    changed = True
                    cur = v
                elif (g, a) not in pinned and version_gt(v, cur):
                    chosen[(g, a)] = v
                    changed = True
                    cur = v
                root = self.get_pom(g, a, cur)
                if root is None:
                    continue
                props = self.props(root)
                for dg, da, dv in self.deps_of(root, props):
                    dv = clean_version(dv)
                    if not dv:
                        continue
                    if (dg, da) not in chosen:
                        queue.append((dg, da, dv))
                    elif (dg, da) not in pinned and version_gt(dv, chosen[(dg, da)]):
                        queue.append((dg, da, dv))
            if not changed:
                break
        # drop KMP root artifacts that have a platform variant (avoid duplicate classes)
        names = set(a for (g, a) in chosen)
        for (g, a) in list(chosen.keys()):
            if (g, a + "-android") in chosen or (g, a + "-jvm") in chosen:
                del chosen[(g, a)]
        self.resolved = chosen
        self.order = []
        for (g, a), v in sorted(chosen.items()):
            root = self.get_pom(g, a, v)
            packaging = "jar"
            if root is not None:
                p = tag(root, "packaging")
                packaging = p.text if p is not None and p.text else "jar"
            self.order.append((g, a, v, packaging))
        return self.order

    def extract(self, outdir):
        os.makedirs(outdir, exist_ok=True)
        jars = []
        for g, a, v, packaging in self.order:
            if packaging == "aar":
                p = self.download(g, a, v, "aar")
                if not p:
                    continue
                with zipfile.ZipFile(p) as z:
                    names = z.namelist()
                    if "classes.jar" in names:
                        dest = os.path.join(outdir, f"{a}-{v}.jar")
                        with open(dest, "wb") as f:
                            f.write(z.read("classes.jar"))
                        jars.append((g, a, v, dest))
                    if any(n.startswith("res/") for n in names):
                        self.packages.append(p)
                    if "AndroidManifest.xml" in names:
                        self.manifests.append(p)
            else:
                p = self.download(g, a, v, "jar")
                if p:
                    jars.append((g, a, v, p))

        # Merge into a single deduplicated jar. When a class exists in several
        # artifacts the highest version wins (AndroidX keeps moving -ktx code
        # into its base artifact, which otherwise breaks dexing).
        def vkey(v):
            out = []
            for part in re.split(r"[.\-+]", v):
                m = re.match(r"^(\d+)(.*)$", part)
                out.append((0, int(m.group(1)), m.group(2)) if m else (1, 0, part))
            return out

        best = {}   # entry name -> (version, jar)
        for g, a, v, p in jars:
            try:
                with zipfile.ZipFile(p) as z:
                    for n in z.namelist():
                        if n.endswith("/"):
                            continue
                        if n.startswith("META-INF/") and not (
                            n.startswith("META-INF/services/") or n.endswith(".kotlin_module")
                            or n.endswith(".version")
                        ):
                            continue
                        cur = best.get(n)
                        if cur is None or vkey(v) > vkey(cur[0]):
                            best[n] = (v, p)
            except Exception as e:
                print("skip jar", p, e)

        merged = os.path.join(outdir, "deps-merged.jar")
        with zipfile.ZipFile(merged, "w", zipfile.ZIP_DEFLATED) as out:
            seen = set()
            for n, (v, p) in best.items():
                if n in seen:
                    continue
                seen.add(n)
                with zipfile.ZipFile(p) as z:
                    out.writestr(n, z.read(n))
        print(f"merged {len(seen)} entries from {len(jars)} jars")
        return [merged]


def main():
    here = os.path.dirname(os.path.abspath(__file__))
    root = os.path.dirname(here)
    cache = os.path.join(root, "build", "m2")
    outdir = os.path.join(root, "build", "libs")
    coords_file = os.path.join(root, "tools", "deps.txt")
    coords = []
    with open(coords_file) as f:
        for line in f:
            line = line.split("#")[0].strip()
            if not line:
                continue
            g, a, v = line.split(":")
            coords.append((g, a, v))
    r = Resolver(cache)
    order = r.resolve(coords)
    jars = r.extract(outdir)
    print(f"resolved {len(order)} artifacts, {len(jars)} jars")
    with open(os.path.join(root, "build", "classpath.txt"), "w") as f:
        f.write(":".join(jars))
    with open(os.path.join(root, "build", "libres.json"), "w") as f:
        json.dump({"aars": r.packages, "manifests": r.manifests}, f, indent=1)
    for g, a, v, pkg in order:
        print(f"  {g}:{a}:{v} [{pkg}]")


if __name__ == "__main__":
    main()
