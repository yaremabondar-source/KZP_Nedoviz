"""Тести звіту та CLI."""

from pathlib import Path

import pytest

from kzp_lab06.analysis import make_summary
from kzp_lab06.cli import EXIT_DATA_ERROR, EXIT_OK, main
from kzp_lab06.reporting import format_report, write_report

ROOT = Path(__file__).resolve().parent.parent

EXPECTED = """Звіт: доставлення посилок (варіант 15)
Вхідний файл: data/input.csv

Коректних записів: 8
Посилки «у дорозі»: 4 – RG-001, RG-003, RG-005, RG-006
Кількість за містом:
  Івано-Франківськ: 1
  Київ: 2
  Київ, Оболонь: 1
  Львів: 2
  Одеса: 1
  Тернопіль: 1
Унікальних міст: 6 – Івано-Франківськ; Київ; Київ, Оболонь; Львів; Одеса; Тернопіль
Середня вага: 3.69 кг
Найдовша доставка: RG-005 – 7 дн. (Тернопіль)
Загальна вага, кг: 29.50
"""


def test_cli_writes_full_expected_report(tmp_path: Path, monkeypatch, capsys) -> None:
    monkeypatch.chdir(ROOT)
    output = tmp_path / "reports" / "summary.txt"
    assert main(["data/input.csv", str(output)]) == EXIT_OK
    assert output.read_text(encoding="utf-8") == EXPECTED
    assert capsys.readouterr().out == EXPECTED


def test_report_file_uses_utf8_and_lf(tmp_path: Path) -> None:
    path = tmp_path / "a" / "b" / "report.txt"
    write_report(path, "рядок 1\nрядок 2\n")
    assert path.read_bytes() == "рядок 1\nрядок 2\n".encode()


def test_empty_input_report() -> None:
    text = format_report(make_summary([]))
    assert "Коректних записів: 0" in text
    assert "Немає жодного запису" in text


def test_cli_header_only_file_is_success(tmp_path: Path) -> None:
    output = tmp_path / "empty.txt"
    assert main([str(ROOT / "data" / "empty.csv"), str(output)]) == EXIT_OK
    assert "Коректних записів: 0" in output.read_text(encoding="utf-8")


def test_cli_broken_csv_gives_nonzero_code_and_message(tmp_path: Path, capsys) -> None:
    output = tmp_path / "broken.txt"
    assert main([str(ROOT / "data" / "broken.csv"), str(output)]) == EXIT_DATA_ERROR
    err = capsys.readouterr().err
    assert "Помилка даних: Рядок 3" in err
    assert "причина" in err
    assert not output.exists()


def test_cli_missing_file_gives_nonzero_code(tmp_path: Path) -> None:
    assert main([str(tmp_path / "немає.csv"), str(tmp_path / "r.txt")]) == EXIT_DATA_ERROR


def test_cli_without_arguments_exits_with_usage_error() -> None:
    with pytest.raises(SystemExit) as info:
        main([])
    assert info.value.code == 2


def test_importing_cli_does_not_run_it(capsys) -> None:
    import importlib

    import kzp_lab06.cli as cli

    importlib.reload(cli)
    assert capsys.readouterr().out == ""
