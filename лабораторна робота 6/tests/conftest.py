"""Спільні фікстури тестів."""

from pathlib import Path

import pytest

HEADER = "tracking,weight,city,status,days\n"


@pytest.fixture
def write_csv(tmp_path: Path):
    """Повертає функцію, яка записує CSV-текст у тимчасовий файл і повертає шлях."""

    def _write(body: str, header: str = HEADER, name: str = "input.csv") -> Path:
        path = tmp_path / name
        path.write_text(header + body, encoding="utf-8", newline="")
        return path

    return _write
