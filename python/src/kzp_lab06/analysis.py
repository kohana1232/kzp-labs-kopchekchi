"""Pure collection-based analysis and a bounded-memory streaming alternative."""

from collections.abc import Iterable
from itertools import islice

from .models import Medicine, Summary

METRICS = {"price", "days_left"}


def _validate_threshold(maximum_days: int) -> None:
    if maximum_days < 0:
        raise ValueError("maximum_days cannot be negative")


def filter_expiring(records: list[Medicine], maximum_days: int = 30) -> list[Medicine]:
    """Return records with at most maximum_days left; include the boundary."""
    _validate_threshold(maximum_days)
    return [record for record in records if record["days_left"] <= maximum_days]


def unique_forms(records: list[Medicine]) -> set[str]:
    """Return all unique pharmaceutical forms."""
    return {record["form"] for record in records}


def count_by_form(records: list[Medicine]) -> dict[str, int]:
    """Count records, including duplicates, in each form."""
    counts = {form: 0 for form in sorted(unique_forms(records))}
    for record in records:
        counts[record["form"]] += 1
    return counts


def _sum_metric(records: Iterable[Medicine], metric: str) -> float:
    # Identical ordered accumulation in the baseline and streaming algorithms.
    total = 0.0
    for record in records:
        total += float(record[metric])
    return total


def summarize_metrics(
    records: list[Medicine], *metrics: str, maximum_days: int = 30, **labels: str
) -> dict[str, int | float]:
    """Sum selected numeric metrics; labels rename their result keys."""
    if len(set(metrics)) != len(metrics) or set(metrics) - METRICS:
        raise ValueError("unknown or repeated metric")
    if set(labels) - set(metrics):
        raise ValueError("label without corresponding metric")
    names = [labels.get(metric, metric) for metric in metrics]
    if len(set(names)) != len(names) or "count" in names or any(not n for n in names):
        raise ValueError("duplicate, empty or reserved label")
    selected = filter_expiring(records, maximum_days)
    result: dict[str, int | float] = {"count": len(selected)}
    for metric, name in zip(metrics, names, strict=True):
        result[name] = _sum_metric(selected, metric)
    return result


def make_summary(records: list[Medicine], maximum_days: int = 30) -> Summary:
    """Calculate filter, group counts, set, minimum and average."""
    selected = filter_expiring(records, maximum_days)
    return Summary(
        count=len(records),
        expiring_count=len(selected),
        counts_by_form=count_by_form(records),
        forms=unique_forms(records),
        nearest_expiry=min((record["days_left"] for record in records), default=None),
        average_price=_sum_metric(records, "price") / len(records) if records else None,
        selected_price_total=float(
            summarize_metrics(records, "price", maximum_days=maximum_days)["price"]
        ),
        maximum_days=maximum_days,
    )


def make_stream_summary(
    records: Iterable[Medicine], maximum_days: int = 30, batch_size: int = 256
) -> Summary:
    """Analyze batches from an iterator without storing the input list."""
    _validate_threshold(maximum_days)
    if batch_size <= 0:
        raise ValueError("batch_size must be positive")
    iterator = iter(records)
    counts: dict[str, int] = {}
    nearest = None
    count = selected_count = 0
    price_total = selected_total = 0.0
    while batch := list(islice(iterator, batch_size)):
        for record in batch:
            count += 1
            form = record["form"]
            counts[form] = counts.get(form, 0) + 1
            days = record["days_left"]
            nearest = days if nearest is None else min(nearest, days)
            price_total += record["price"]
            if days <= maximum_days:
                selected_count += 1
                selected_total += record["price"]
    return Summary(
        count=count,
        expiring_count=selected_count,
        counts_by_form=dict(sorted(counts.items())),
        forms=set(counts),
        nearest_expiry=nearest,
        average_price=price_total / count if count else None,
        selected_price_total=selected_total,
        maximum_days=maximum_days,
    )
