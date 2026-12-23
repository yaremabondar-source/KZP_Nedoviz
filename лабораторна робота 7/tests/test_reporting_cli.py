"""Тести звіту, сумісності з ЛР 6, контекстного менеджера та CLI."""

from pathlib import Path

import pytest

from kzp_lab07.analysis import make_summary
from kzp_lab07.cli import EXIT_DATA_ERROR, EXIT_OK, main
from kzp_lab07.reporting import SafeReportWriter, format_report, write_report

ROOT = Path(__file__).resolve().parent.parent

#: Повний звіт ЛР 6 (словникова модель) на тих самих даних.
LAB6_REPORT = """Звіт: доставлення посилок (варіант 15)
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

LAB7_SECTION = """Середня вартість доставлення за містом (ЛР 7):
  Івано-Франківськ: 194.00 грн (1 шт.)
  Київ: 159.95 грн (2 шт.)
  Київ, Оболонь: 56.00 грн (1 шт.)
  Львів: 77.00 грн (2 шт.)
  Одеса: 180.50 грн (1 шт.)
  Тернопіль: 68.40 грн (1 шт.)
"""


def test_report_keeps_lab6_part_and_adds_lab7_section(tmp_path: Path, monkeypatch, capsys) -> None:
    monkeypatch.chdir(ROOT)
    output = tmp_path / "summary.txt"
    assert main(["data/input.csv", str(output)]) == EXIT_OK
    text = output.read_text(encoding="utf-8")
    assert text == LAB6_REPORT + LAB7_SECTION
    assert text.startswith(LAB6_REPORT)
    assert capsys.readouterr().out == text


def test_empty_report() -> None:
    assert "Немає жодного запису" in format_report(make_summary([]))


def test_write_report_utf8_lf(tmp_path: Path) -> None:
    path = tmp_path / "a" / "r.txt"
    write_report(path, "рядок\n")
    assert path.read_bytes() == "рядок\n".encode()
    assert not (tmp_path / "a" / "r.txt.tmp").exists()


def test_safe_writer_closes_file_and_keeps_old_report_on_error(tmp_path: Path) -> None:
    path = tmp_path / "r.txt"
    path.write_text("старий звіт\n", encoding="utf-8")
    writer = SafeReportWriter(path)
    with pytest.raises(RuntimeError), writer as stream:
        stream.write("напівготовий")
        raise RuntimeError("збій під час формування")
    assert writer.stream is not None and writer.stream.closed
    assert path.read_text(encoding="utf-8") == "старий звіт\n"
    assert not writer.temporary.exists()


def test_cli_broken_csv_nonzero_code(tmp_path: Path, capsys) -> None:
    output = tmp_path / "broken.txt"
    assert main([str(ROOT / "data" / "broken.csv"), str(output)]) == EXIT_DATA_ERROR
    assert "Помилка даних: Рядок 3" in capsys.readouterr().err
    assert not output.exists()


def test_cli_header_only_and_missing_file(tmp_path: Path) -> None:
    assert main([str(ROOT / "data" / "empty.csv"), str(tmp_path / "e.txt")]) == EXIT_OK
    assert main([str(tmp_path / "немає.csv"), str(tmp_path / "m.txt")]) == EXIT_DATA_ERROR


def test_cli_without_arguments() -> None:
    with pytest.raises(SystemExit) as info:
        main([])
    assert info.value.code == 2
