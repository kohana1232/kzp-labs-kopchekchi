"""Pharmacy entities, structural protocol and frozen analysis value."""

import math
from abc import ABC, abstractmethod
from dataclasses import dataclass
from typing import Protocol, runtime_checkable

from .errors import FieldValueError


@runtime_checkable
class MedicineLike(Protocol):
    """Read-only properties and operations required by the analysis."""

    @property
    def name(self) -> str: ...
    @property
    def form(self) -> str: ...
    @property
    def price(self) -> float: ...
    @property
    def days_left(self) -> int: ...
    @property
    def prescription(self) -> bool: ...
    def availability_score(self) -> float: ...


class Medicine(ABC):
    """Shared pharmacy state; only validated prices and expiry days can change."""

    __slots__ = ("_name", "_form", "_price", "_days_left")

    def __init__(self, name: str, form: str, price: float, days_left: int) -> None:
        self._name = self._text(name, "name")
        self._form = self._text(form, "form")
        self.price = price
        self.days_left = days_left

    @staticmethod
    def _text(value: str, field: str) -> str:
        if not isinstance(value, str) or not value.strip():
            raise FieldValueError(field, "порожнє або некоректне значення")
        return value.strip()

    @property
    def name(self) -> str:
        """Medicine name, including valid embedded CSV whitespace."""
        return self._name

    @property
    def form(self) -> str:
        """Pharmaceutical form."""
        return self._form

    @property
    def price(self) -> float:
        """Non-negative finite price in UAH."""
        return self._price

    @price.setter
    def price(self, value: float) -> None:
        if (
            isinstance(value, bool)
            or not isinstance(value, (int, float))
            or not math.isfinite(value)
            or value < 0
        ):
            raise FieldValueError("price", "ціна має бути скінченною та невід'ємною")
        self._price = float(value)

    @property
    def days_left(self) -> int:
        """Non-negative integer days until expiry."""
        return self._days_left

    @days_left.setter
    def days_left(self, value: int) -> None:
        if isinstance(value, bool) or not isinstance(value, int) or value < 0:
            raise FieldValueError("days_left", "термін має бути невід'ємним цілим числом")
        self._days_left = value

    @property
    @abstractmethod
    def prescription(self) -> bool:
        """Whether the subtype represents a prescription medicine."""

    def _expiry_factor(self) -> float:
        """Linear factor from zero days to 30 days, then capped at one."""
        return min(self.days_left, 30) / 30.0

    @abstractmethod
    def availability_score(self) -> float:
        """Return the illustrative course-specific availability score."""

    def __str__(self) -> str:
        return f"{self.name} ({self.form}): {self.price:.2f} грн, {self.days_left} дн."

    def __repr__(self) -> str:
        return (
            f"{type(self).__name__}(name={self.name!r}, form={self.form!r}, "
            f"price={self.price!r}, days_left={self.days_left!r})"
        )

    def _identity(self) -> tuple[str, str, float, int, bool]:
        return (self.name, self.form, self.price, self.days_left, self.prescription)

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, Medicine):
            return NotImplemented
        return self._identity() == other._identity()


class FreeMedicine(Medicine):
    """Non-prescription medicine with a 100-point maximum raw score."""

    __slots__ = ()

    def __init__(self, name: str, form: str, price: float, days_left: int) -> None:
        super().__init__(name, form, price, days_left)

    @property
    def prescription(self) -> bool:
        return False

    def availability_score(self) -> float:
        return max(0.0, 100.0 - 0.2 * self.price) * self._expiry_factor()


class PrescriptionMedicine(Medicine):
    """Prescription medicine with a 50-point maximum raw score."""

    __slots__ = ()

    def __init__(self, name: str, form: str, price: float, days_left: int) -> None:
        super().__init__(name, form, price, days_left)

    @property
    def prescription(self) -> bool:
        return True

    def availability_score(self) -> float:
        return max(0.0, 50.0 - 0.25 * self.price) * self._expiry_factor()


@dataclass(frozen=True, slots=True)
class ReportSummary:
    """Deeply immutable summary; baseline fields plus the selected score sum."""

    count: int
    expiring_count: int
    counts_by_form: tuple[tuple[str, int], ...]
    forms: frozenset[str]
    nearest_expiry: int | None
    average_price: float | None
    selected_price_total: float
    maximum_days: int
    selected_score_total: float

    @property
    def average_selected_score(self) -> float | None:
        """Average polymorphic score of the selected medicines, or None."""
        return self.selected_score_total / self.expiring_count if self.expiring_count else None
