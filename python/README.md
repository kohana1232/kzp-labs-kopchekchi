# KZP Lab 7: Apteka

Object-oriented pharmacy data analysis (variant 11). Python 3.11 or newer.
The Lab 6 package remains available for regression tests. The Lab 7 CLI preserves
the original report bytes; the optional --scores flag prints the selected
availability score to the console. Run from this directory:

    python -m pip install -e ".[dev]"
    python -m kzp_lab07.cli data/input.csv reports/summary.txt --scores
    python -m pytest
    python -m ruff check .
    python -m ruff format --check .
    python -m build --wheel

The illustrative availability score is a coursework metric, not medical advice.
