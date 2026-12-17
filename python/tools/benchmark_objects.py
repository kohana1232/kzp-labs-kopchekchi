"""Compare memory required to load equivalent dictionary and object records."""

import argparse
import csv
import gc
import platform
import tempfile
import time
import tracemalloc
from collections.abc import Callable
from pathlib import Path
from typing import TypeVar

from kzp_lab06.analysis import make_summary as legacy_summary
from kzp_lab06.loader import FIELDS
from kzp_lab06.loader import load_records as legacy_load
from kzp_lab06.reporting import format_report as legacy_report
from kzp_lab07.analysis import make_summary
from kzp_lab07.loader import load_records
from kzp_lab07.reporting import format_report

T = TypeVar("T")


def measure(operation: Callable[[], T]) -> tuple[T, float, float]:
    """Return result, elapsed seconds and peak traced memory in MiB."""
    gc.collect()
    tracemalloc.start()
    start = time.perf_counter()
    try:
        result = operation()
        return result, time.perf_counter() - start, tracemalloc.get_traced_memory()[1] / 2**20
    finally:
        tracemalloc.stop()


def main() -> int:
    """Measure loading separately; compare both full reports outside measurement."""
    parser = argparse.ArgumentParser()
    parser.add_argument("--rows", type=int, default=30000)
    args = parser.parse_args()
    if args.rows <= 0:
        parser.error("--rows must be positive")
    with tempfile.TemporaryDirectory() as tmp:
        path = Path(tmp) / "large.csv"
        with path.open("w", encoding="utf-8", newline="") as target:
            writer = csv.writer(target, lineterminator="\n")
            writer.writerow(FIELDS)
            writer.writerows(
                (f"Препарат {i}", f"Форма {i % 5}", i % 100 / 2, i % 365, str(i % 2 == 0).lower())
                for i in range(args.rows)
            )
        dictionaries, old_t, old_m = measure(lambda: legacy_load(path))
        objects, new_t, new_m = measure(lambda: load_records(path))
        if legacy_report(legacy_summary(dictionaries)) != format_report(make_summary(objects)):
            raise RuntimeError("report mismatch")
    print(f"Python {platform.python_version()} {platform.system()}, rows={args.rows}")
    print(f"dict load: {old_t:.3f} s; traced peak {old_m:.3f} MiB")
    print(f"object load: {new_t:.3f} s; traced peak {new_m:.3f} MiB")
    print("Report equality: true")
    print("One controlled load-only measurement; tracemalloc measures Python memory, not RSS.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
