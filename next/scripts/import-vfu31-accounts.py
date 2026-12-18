#!/usr/bin/env python3
"""Importera konton och valfri studentgrunddata från VFU 3.1 till PostgreSQL."""

import argparse
from contextlib import closing
from pathlib import Path
import sqlite3
import subprocess


ACCOUNT_QUERIES = (
    ("ADMIN", "SELECT email, hashed_password FROM admin ORDER BY rowid LIMIT 1"),
    ("STUDENT", "SELECT email, hashed_password FROM student_data"),
    ("VFU_SAMORDNARE", "SELECT email, hashed_password FROM vfu_sam"),
    ("HANDLEDARE", "SELECT email, hashed_password FROM handledare"),
)

STUDENT_DATA = (
    (
        "profiles", "email text, full_name text, birth_year smallint, phone_number text",
        "SELECT email, name, dob, phone_number FROM student_data",
        """
        INSERT INTO student_profiles (email, full_name, birth_year, phone_number)
        SELECT source.email, source.full_name, source.birth_year, btrim(source.phone_number)
        FROM import_profiles source
        WHERE NOT EXISTS (SELECT 1 FROM student_profiles target WHERE target.email = source.email)
        ON CONFLICT (email) DO NOTHING;
        """,
    ),
    (
        "regions", "name text", "SELECT name FROM region WHERE name <> 'no_region'",
        """
        INSERT INTO study_regions (name) SELECT name FROM import_regions ON CONFLICT DO NOTHING;
        """,
    ),
    (
        "municipalities", "name text", "SELECT name FROM municipality",
        """
        INSERT INTO municipalities (name) SELECT name FROM import_municipalities ON CONFLICT DO NOTHING;
        """,
    ),
    (
        "region_links", "region text, municipality text",
        "SELECT region, municipality FROM region_muni WHERE region <> 'no_region'",
        """
        INSERT INTO region_municipalities (region_id, municipality_id)
        SELECT r.id, m.id FROM import_region_links l
        JOIN study_regions r ON r.name = l.region JOIN municipalities m ON m.name = l.municipality
        ON CONFLICT DO NOTHING;
        """,
    ),
    (
        "units", "legacy_id bigint, name text, municipality text, description text",
        "SELECT id, name, municipality, COALESCE(info, '') FROM unit",
        """
        INSERT INTO units (legacy_id, name, municipality_id, description)
        SELECT u.legacy_id, u.name, m.id, u.description FROM import_units u
        JOIN municipalities m ON m.name = u.municipality
        ON CONFLICT (legacy_id) DO NOTHING;
        """,
    ),
    (
        "places", "legacy_id bigint, unit_id bigint, reserved boolean",
        "SELECT id, unit, CASE WHEN reserved OR NULLIF(student, '') IS NOT NULL THEN 1 ELSE 0 END FROM place",
        """
        INSERT INTO places (legacy_id, unit_id, reserved)
        SELECT p.legacy_id, u.id, p.reserved FROM import_places p
        JOIN units u ON u.legacy_id = p.unit_id
        ON CONFLICT (legacy_id) DO NOTHING;
        """,
    ),
)


def copy_field(value):
    if value is None:
        return r"\N"
    return str(value).replace("\\", r"\\").replace("\t", r"\t").replace("\n", r"\n").replace("\r", r"\r")


def student_data_sql(sqlite):
    for name, columns, query, insert in STUDENT_DATA:
        yield f"CREATE TEMP TABLE import_{name} ({columns}) ON COMMIT DROP;"
        yield f"COPY import_{name} FROM STDIN;"
        for row in sqlite.execute(query):
            yield "\t".join(map(copy_field, row))
        yield r"\."
        yield insert


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--student-data", action="store_true", help="Importera även profiler och VFU-utbud (kräver V2).")
    parser.add_argument("sqlite_file", type=Path)
    parser.add_argument("psql_command", nargs=argparse.REMAINDER, help="psql-kommandot med destinationsdatabas")
    args = parser.parse_args()
    if not args.psql_command:
        parser.error("Ange ett psql-kommando efter SQLite-filens sökväg.")

    source = args.sqlite_file.resolve(strict=True).as_uri() + "?mode=ro"
    with closing(sqlite3.connect(source, uri=True)) as sqlite:
        rows = [
            (email, role, password_hash)
            for role, query in ACCOUNT_QUERIES
            for email, password_hash in sqlite.execute(query)
        ]
        student_sql = list(student_data_sql(sqlite)) if args.student_data else []

    sql = [
        "BEGIN;",
        "CREATE TEMP TABLE vfu_account_import (email text, role text, password_hash text) ON COMMIT DROP;",
        "COPY vfu_account_import (email, role, password_hash) FROM STDIN;",
        *("\t".join(map(copy_field, row)) for row in rows),
        r"\.",
        "INSERT INTO portal_accounts (email, role, password_hash)",
        "SELECT email, role, password_hash FROM vfu_account_import",
        "ON CONFLICT (email, role) DO NOTHING;",
        *student_sql,
        "COMMIT;",
        "",
    ]
    subprocess.run([*args.psql_command, "-X", "-v", "ON_ERROR_STOP=1"],
                   input="\n".join(sql), encoding="utf-8", check=True)


if __name__ == "__main__":
    main()
