#!/usr/bin/env python3
"""Importera konton från en VFU 3.1-databas till en förberedd PostgreSQL."""

import argparse
from pathlib import Path
import sqlite3
import subprocess


ACCOUNT_QUERIES = (
    ("ADMIN", "SELECT email, hashed_password FROM admin ORDER BY rowid LIMIT 1"),
    ("STUDENT", "SELECT email, hashed_password FROM student_data"),
    ("VFU_SAMORDNARE", "SELECT email, hashed_password FROM vfu_sam"),
    ("HANDLEDARE", "SELECT email, hashed_password FROM handledare"),
)


def copy_field(value):
    if value is None:
        return r"\N"
    return value.replace("\\", r"\\").replace("\t", r"\t").replace("\n", r"\n").replace("\r", r"\r")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("sqlite_file", type=Path)
    parser.add_argument("psql_command", nargs=argparse.REMAINDER, help="psql-kommandot med destinationsdatabas")
    args = parser.parse_args()
    if not args.psql_command:
        parser.error("Ange ett psql-kommando efter SQLite-filens sökväg.")

    source = args.sqlite_file.resolve(strict=True).as_uri() + "?mode=ro"
    with sqlite3.connect(source, uri=True) as sqlite:
        rows = [
            (email, role, password_hash)
            for role, query in ACCOUNT_QUERIES
            for email, password_hash in sqlite.execute(query)
        ]

    sql = [
        "BEGIN;",
        "CREATE TEMP TABLE vfu_account_import (email text, role text, password_hash text) ON COMMIT DROP;",
        "COPY vfu_account_import (email, role, password_hash) FROM STDIN;",
        *("\t".join(map(copy_field, row)) for row in rows),
        r"\.",
        "INSERT INTO portal_accounts (email, role, password_hash)",
        "SELECT email, role, password_hash FROM vfu_account_import",
        "ON CONFLICT (email, role) DO NOTHING;",
        "COMMIT;",
        "",
    ]
    subprocess.run([*args.psql_command, "-X", "-v", "ON_ERROR_STOP=1"],
                   input="\n".join(sql), encoding="utf-8", check=True)


if __name__ == "__main__":
    main()
