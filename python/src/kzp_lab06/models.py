"""Typed dictionary contracts for the pharmacy data and report."""

from typing import TypedDict


class Medicine(TypedDict):
    """Normalized values loaded from a single CSV record."""

    name: str
    form: str
    price: float
    days_left: int
    prescription: bool


class Summary(TypedDict):
    """Analysis results independent of file and text formatting."""

    count: int
    expiring_count: int
    counts_by_form: dict[str, int]
    forms: set[str]
    nearest_expiry: int | None
    average_price: float | None
    selected_price_total: float
    maximum_days: int
