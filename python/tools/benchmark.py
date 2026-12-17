"""Compare list and iterator analysis on a reproducible generated CSV."""

import argparse
import csv
import platform
import tempfile
import time
import tracemalloc
from collections.abc import Callable
from pathlib import Path

from kzp_lab06.analysis import make_stream_summary, make_summary
from kzp_lab06.loader import FIELDS, iter_records, load_records
from kzp_lab06.models import Summary


def measure(operation: Callable[[], Summary]) -> tuple[Summary, float, float]:
    """Return summary, elapsed seconds and peak traced Python MiB."""
    tracemalloc.start()
    start = time.perf_counter()
    try:
        result = operation()
        elapsed = time.perf_counter() - start
        _, peak = tracemalloc.get_traced_memory()
        return result, elapsed, peak / (1024 * 1024)
    finally:
        tracemalloc.stop()


def main() -> int:
    """Generate rows outside measurement and compare equivalent results."""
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
                (f"Препарат {i}", f"Форма {i % 5}", i % 100 / 2, i % 365, "false")
                for i in range(args.rows)
            )
        ordinary, seconds_list, memory_list = measure(lambda: make_summary(load_records(path)))
        streaming, seconds_stream, memory_stream = measure(
            lambda: make_stream_summary(iter_records(path))
        )
        if ordinary != streaming:
            raise RuntimeError("summary mismatch")
    print(f"Python {platform.python_version()} {platform.system()}, rows={args.rows}")
    print(f"list: {seconds_list:.3f} s; traced peak {memory_list:.3f} MiB")
    print(f"stream: {seconds_stream:.3f} s; traced peak {memory_stream:.3f} MiB")
    print("Summary equality: true")
    print("tracemalloc measures Python allocations, not total process RSS; one controlled run.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
