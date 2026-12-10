"""ARG67-REF: the Argentine referee pool is built from the fold's match facts and people records."""
import csv
import glob
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import build_arg_referees as b  # noqa: E402


def test_build_is_idempotent_and_stable():
    assert b.build() == b.build()


def test_ids_are_people_records_and_each_has_a_facts_row():
    people = json.load(open(b.PEOPLE, encoding="utf8"))
    people = people if isinstance(people, list) else people["people"]
    pids = {p["id"] for p in people}
    used = set()
    for f in glob.glob(b.FACTS):
        with open(f, encoding="utf8", newline="") as fh:
            used |= {r["refereeId"].strip() for r in csv.DictReader(fh) if r["refereeId"].strip()}
    refs = b.build()
    ids = [r["id"] for r in refs]
    assert len(ids) == len(set(ids)) > 0
    assert set(ids) == used
    assert set(ids) <= pids
    for r in refs:
        assert r["from"] <= r["until"] and 30 <= r["strictness"] <= 70 and 30 <= r["eye"] <= 70


def test_pool_file_holds_the_built_men():
    pool = json.load(open(b.POOL, encoding="utf8"))
    in_file = {o["id"] for o in pool["referees"]}
    assert {r["id"] for r in b.build()} <= in_file
