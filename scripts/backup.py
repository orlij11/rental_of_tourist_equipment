import argparse
from pathlib import Path
import re
import subprocess


def main():
    parser = argparse.ArgumentParser(description="Back up or restore the PostgreSQL database")
    parser.add_argument("--production", action="store_true", help="use the production Compose override")
    commands = parser.add_subparsers(dest="command", required=True)
    backup = commands.add_parser("backup")
    backup.add_argument("archive", type=Path)
    restore = commands.add_parser("restore")
    restore.add_argument("archive", type=Path)
    restore.add_argument("database", help="a new database named rental_restore_...")
    args = parser.parse_args()

    compose = ["docker", "compose", "-f", "compose.yaml"]
    if args.production:
        compose += ["-f", "compose.production.yaml"]
    postgres = compose + ["exec", "-T", "db"]

    if args.command == "backup":
        args.archive.parent.mkdir(parents=True, exist_ok=True)
        archive = args.archive.open("xb")
        try:
            with archive:
                subprocess.run(postgres + ["pg_dump", "-U", "tourist", "-Fc", "tourist_equipment"],
                               stdout=archive, check=True)
            with args.archive.open("rb") as archive:
                subprocess.run(postgres + ["pg_restore", "--list"], stdin=archive,
                               stdout=subprocess.DEVNULL, check=True)
        except BaseException:
            args.archive.unlink()
            raise
        print(f"Backup saved: {args.archive}")
        return

    if not re.fullmatch(r"rental_restore_[a-z0-9_]{1,40}", args.database):
        parser.error("Name a new database rental_restore_...")
    with args.archive.open("rb") as archive:
        subprocess.run(postgres + ["pg_restore", "--list"], stdin=archive,
                       stdout=subprocess.DEVNULL, check=True)
        archive.seek(0)
        subprocess.run(postgres + ["createdb", "-U", "tourist", "-T", "template0", args.database], check=True)
        subprocess.run(postgres + ["pg_restore", "-U", "tourist", "-d", args.database,
                                   "--exit-on-error", "--single-transaction", "--no-owner", "--no-acl"],
                       stdin=archive, check=True)
    print(f"Restored to: {args.database}")


if __name__ == "__main__":
    main()
