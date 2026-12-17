"""Install the wheel without dev dependencies and verify both entry points."""

import os
import subprocess
import tempfile
import venv
from pathlib import Path


def main() -> int:
    """Create an isolated environment, install one wheel and check CLI codes."""
    base = Path(__file__).resolve().parents[1]
    wheels = list((base / "dist").glob("kzp_lab07-7.0.0-*.whl"))
    if len(wheels) != 1:
        raise RuntimeError(f"Expected exactly one Lab 7 wheel, found {len(wheels)}")
    environment = base / ".venv-wheel07"
    venv.EnvBuilder(with_pip=True, clear=True).create(environment)
    folder = environment / ("Scripts" if os.name == "nt" else "bin")
    python = folder / ("python.exe" if os.name == "nt" else "python")
    command = folder / ("kzp-lab07.exe" if os.name == "nt" else "kzp-lab07")
    env = os.environ.copy()
    env.pop("PYTHONPATH", None)
    env["PYTHONUTF8"] = "1"

    def run(args: list[str]) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            args, cwd=base, env=env, capture_output=True, encoding="utf-8", check=False
        )

    def require_success(args: list[str]) -> None:
        result = run(args)
        if result.returncode:
            raise RuntimeError(f"{args}: {result.returncode}\n{result.stdout}\n{result.stderr}")

    require_success([str(python), "-m", "pip", "install", "--no-deps", str(wheels[0])])
    require_success(
        [
            str(python),
            "-I",
            "-c",
            "import kzp_lab07, kzp_lab06, importlib.util; assert kzp_lab07.__version__ == '7.0.0'; assert kzp_lab06.__version__ == '6.0.0'; "
            "assert importlib.util.find_spec('pytest') is None; print(kzp_lab06.__file__)",
        ]
    )
    expected = (base / "reports/expected-summary.txt").read_text(encoding="utf-8")
    require_success(
        [
            str(python),
            "-I",
            "-m",
            "kzp_lab07.cli",
            "data/input.csv",
            "reports/lab07-wheel-summary.txt",
        ]
    )
    require_success(
        [str(command), "data/input.csv", "reports/lab07-entrypoint-summary.txt", "--stream"]
    )
    require_success(
        [
            str(python),
            "-I",
            "-m",
            "kzp_lab06.cli",
            "data/input.csv",
            "reports/lab07-legacy-wheel.txt",
        ]
    )
    for name in (
        "lab07-wheel-summary.txt",
        "lab07-entrypoint-summary.txt",
        "lab07-legacy-wheel.txt",
    ):
        path = base / "reports" / name
        if path.read_text(encoding="utf-8") != expected or b"\r" in path.read_bytes():
            raise RuntimeError(f"Report differs from expected UTF-8 LF: {name}")
    with tempfile.TemporaryDirectory() as tmp:
        failed_output = Path(tmp) / "must-not-exist.txt"
        failure = run([str(command), "data/invalid.csv", str(failed_output)])
        if failure.returncode != 1 or "price" not in failure.stderr or failed_output.exists():
            raise RuntimeError(f"Expected CLI code 1: {failure.stderr}")
    print(f"Wheel: {wheels[0].name}")
    print("Installed without dev dependencies; module and console-script CLI: 0")
    print("Malformed CSV CLI: 1; no incorrect report created")
    print("All three UTF-8 LF reports match expected-summary.txt")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
