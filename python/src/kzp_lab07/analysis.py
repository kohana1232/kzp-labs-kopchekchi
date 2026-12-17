"""Analyze the structural contract, independently of concrete medicine classes."""

from collections.abc import Iterable

from .models import MedicineLike, ReportSummary


def _validate_threshold(maximum_days: int) -> None:
    if isinstance(maximum_days, bool) or not isinstance(maximum_days, int) or maximum_days < 0:
        raise ValueError("maximum_days must be a non-negative integer")


def near_expiry(records: Iterable[MedicineLike], maximum_days: int = 30) -> list[MedicineLike]:
    """Select records up to and including the expiry threshold."""
    _validate_threshold(maximum_days)
    return [record for record in records if record.days_left <= maximum_days]


def rank_expiring(records: Iterable[MedicineLike], maximum_days: int = 30) -> list[MedicineLike]:
    """Order by nearest expiry, then decreasing score and lexical name/form."""
    return sorted(
        near_expiry(records, maximum_days),
        key=lambda record: (
            record.days_left,
            -record.availability_score(),
            record.name,
            record.form,
        ),
    )


def make_summary(records: Iterable[MedicineLike], maximum_days: int = 30) -> ReportSummary:
    """Compute legacy statistics and the polymorphic score in one pass."""
    _validate_threshold(maximum_days)
    counts: dict[str, int] = {}
    count = selected_count = 0
    nearest = None
    price_total = selected_price = selected_score = 0.0
    for record in records:
        count += 1
        counts[record.form] = counts.get(record.form, 0) + 1
        nearest = record.days_left if nearest is None else min(nearest, record.days_left)
        price_total += record.price
        if record.days_left <= maximum_days:
            selected_count += 1
            selected_price += record.price
            selected_score += record.availability_score()
    return ReportSummary(
        count=count,
        expiring_count=selected_count,
        counts_by_form=tuple(sorted(counts.items())),
        forms=frozenset(counts),
        nearest_expiry=nearest,
        average_price=price_total / count if count else None,
        selected_price_total=selected_price,
        maximum_days=maximum_days,
        selected_score_total=selected_score,
    )
