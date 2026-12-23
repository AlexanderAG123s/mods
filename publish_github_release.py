#!/usr/bin/env python3
"""
Genera manifest.json para PeraUpdater apuntando a GitHub Releases
(https://github.com/AlexanderAG123s/mods/releases/download/<version>/...)
y opcionalmente crea/sube el Release usando GitHub CLI (`gh`).

Uso:
  python publish_github_release.py --version v1.0.1
  python publish_github_release.py --version v1.0.1 --upload
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import List, Set
from urllib.parse import quote

REPO = "AlexanderAG123s/mods"
DEFAULT_CLIENT_MODS = Path(r"C:\Users\USER\AppData\Roaming\.minecraft\versions\Server\mods")
OUT_DIR = Path(__file__).resolve().parent / "release_staging"

REMOVE_LIST = [
    "ColdSweat-2.4.4.jar",
    "health_and_disease-1.4.2-forge-1.20.1.jar",
    "epic-fight-20.14.17-mc1.20.1-forge.jar",
    "EpicFight_X_L_Enders_Cataclysm-1.0.jar",
    "puffish_skills-0.19.2-1.20-forge.jar",
    "skill_tree-forge-1.6.2+1.20.1.jar",
    "skill_tree-forge-1.6.2%2B1.20.1.jar",
    "aigf-0.17-quick-fix-update.jar",
    "cloth-config-11.1.136-forge.jar",
    "geckolib-forge-1.20.1-4.8.4.jar",
]


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def mod_id_from_filename(filename: str) -> str:
    stem = filename[:-4] if filename.lower().endswith(".jar") else filename
    stem = re.sub(r"[-_]?(\d+\..*)$", "", stem)
    return re.sub(r"[^a-zA-Z0-9_-]", "", stem).lower() or filename.lower()


def main() -> None:
    parser = argparse.ArgumentParser(description="Prepara y publica un Release de mods para PeraUpdater en GitHub.")
    parser.add_argument("--version", default="v1.0.1", help="Tag del release en GitHub (ej. v1.0.1)")
    parser.add_argument("--mods-dir", default=str(DEFAULT_CLIENT_MODS))
    parser.add_argument("--changelog", default="Actualización de mods del servidor.")
    parser.add_argument("--mandatory", action="store_true")
    parser.add_argument("--upload", action="store_true", help="Sube el release y archivos usando `gh release create`")
    args = parser.parse_args()

    mods_dir = Path(args.mods_dir).resolve()
    if not mods_dir.is_dir():
        print(f"[ERROR] No existe {mods_dir}")
        sys.exit(1)

    base_url = f"https://github.com/{REPO}/releases/download/{args.version}"
    jars: List[Path] = sorted((p for p in mods_dir.iterdir() if p.is_file() and p.suffix.lower() == ".jar"), key=lambda p: p.name.lower())

    entries = []
    for p in jars:
        entries.append({
            "id": mod_id_from_filename(p.name),
            "file": p.name,
            "url": f"{base_url}/{quote(p.name)}",
            "sha256": sha256_file(p),
            "replaces": [],
        })

    manifest = {
        "packVersion": args.version.lstrip("v"),
        "changelog": args.changelog,
        "mandatory": bool(args.mandatory),
        "mods": entries,
        "remove": REMOVE_LIST,
    }

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    manifest_path = OUT_DIR / "manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False), encoding="utf-8")

    print(f"[OK] Generado {manifest_path} ({len(entries)} mods)")
    print(f"     URL para PeraUpdater: {base_url}/manifest.json")

    if not args.upload:
        print("\nPara subirlo con GitHub CLI:")
        print(f"  gh auth login")
        print(f"  python publish_github_release.py --version {args.version} --upload")
        return

    gh = shutil.which("gh")
    if not gh:
        print("[ERROR] GitHub CLI (`gh`) no encontrado.")
        sys.exit(1)

    # 1. Crear el release (o verificar si ya existe) solo con manifest.json primero
    check = subprocess.run([gh, "release", "view", args.version, "--repo", REPO, "--json", "assets"], capture_output=True, text=True)
    existing_assets: Set[str] = set()
    if check.returncode == 0:
        try:
            existing_assets = {a["name"] for a in json.loads(check.stdout).get("assets", [])}
        except Exception:
            pass
        print(f"[+] Release {args.version} ya existe ({len(existing_assets)} archivos ya subidos). Actualizando manifest.json...")
        subprocess.run([gh, "release", "upload", args.version, str(manifest_path), "--repo", REPO, "--clobber"], check=True)
    else:
        print(f"[+] Creando release {args.version} en {REPO}...")
        subprocess.run([
            gh, "release", "create", args.version, str(manifest_path),
            "--repo", REPO, "--title", f"Mods {args.version}", "--notes", args.changelog,
        ], check=True)

    # 2. Subir los .jar faltantes en paralelo (6 hilos) para ir mucho mas rapido
    pending = [p for p in jars if p.name not in existing_assets]
    if not pending:
        print("[OK] Todos los .jar ya estaban en el release.")
    else:
        print(f"[+] Subiendo {len(pending)} .jar en paralelo (6 conexiones)...")
        done = 0
        failed: List[str] = []

        def upload_one(jar_path: Path) -> str:
            r = subprocess.run(
                [gh, "release", "upload", args.version, str(jar_path), "--repo", REPO, "--clobber"],
                capture_output=True,
                text=True,
            )
            if r.returncode != 0:
                raise RuntimeError(r.stderr.strip() or f"exit {r.returncode}")
            return jar_path.name

        with ThreadPoolExecutor(max_workers=6) as pool:
            futs = {pool.submit(upload_one, p): p for p in pending}
            for fut in as_completed(futs):
                done += 1
                p = futs[fut]
                try:
                    name = fut.result()
                    print(f"  [{done}/{len(pending)}] {name}")
                except Exception as exc:
                    print(f"  [ERR] {p.name}: {exc}")
                    failed.append(p.name)

        if failed:
            print(f"\n[!] Fallaron {len(failed)} archivos. Vuelve a correr el mismo comando para reanudar solo los faltantes.")
            sys.exit(1)

    print(f"\n[OK] Release publicado! En Minecraft ejecuta:")
    print(f"     /peraupdate seturl {base_url}/manifest.json")
    print(f"     /peraupdate push")


if __name__ == "__main__":
    main()
