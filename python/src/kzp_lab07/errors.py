"""Expected domain and file errors."""


class DataError(ValueError):
    """Invalid input or file operation at the application boundary."""


class FieldValueError(ValueError):
    """An invalid domain value, with its field name."""

    def __init__(self, field: str, message: str) -> None:
        super().__init__(message)
        self.field = field
