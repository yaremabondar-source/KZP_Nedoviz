"""Тести завантаження й перетворення CSV."""

from pathlib import Path

import pytest

from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records, parse_row

DATA = Path(__file__).resolve().parent.parent / "data"


def test_valid_file_is_converted_to_typed_records() -> None:
    records = load_records(DATA / "input.csv")
    assert len(records) == 8
    first = records[0]
    assert first == {
        "tracking": "RG-001",
        "weight": 2.5,
        "city": "Львів",
        "status": "in_transit",
        "days": 3,
    }
    assert isinstance(first["weight"], float)
    assert isinstance(first["days"], int)


def test_quoted_text_with_comma_is_one_field() -> None:
    records = load_records(DATA / "input.csv")
    assert records[-1]["city"] == "Київ, Оболонь"


def test_values_are_normalized(write_csv) -> None:
    path = write_csv(" RG-1 , 2.50 , Львів , IN_TRANSIT , 0 \n")
    record = load_records(path)[0]
    assert record["tracking"] == "RG-1"
    assert record["status"] == "in_transit"
    assert record["days"] == 0


def test_header_only_file_gives_empty_list() -> None:
    assert load_records(DATA / "empty.csv") == []


def test_completely_empty_file_is_rejected(write_csv) -> None:
    path = write_csv("", header="")
    with pytest.raises(DataError, match="порожній"):
        load_records(path)


def test_missing_column_is_reported(write_csv) -> None:
    path = write_csv("RG-1,2.5,Львів,in_transit\n", header="tracking,weight,city,status\n")
    with pytest.raises(DataError, match="немає стовпців: days"):
        load_records(path)


def test_wrong_number_keeps_line_field_and_cause() -> None:
    with pytest.raises(DataError) as info:
        load_records(DATA / "broken.csv")
    assert "Рядок 3" in str(info.value)
    assert "weight" in str(info.value)
    assert isinstance(info.value.__cause__, ValueError)


def test_missing_value_in_row_is_reported(write_csv) -> None:
    path = write_csv("RG-1,2.5,,in_transit,3\n")
    with pytest.raises(DataError, match="Рядок 2: порожнє поле city"):
        load_records(path)


def test_short_row_is_reported(write_csv) -> None:
    # DictReader заповнює відсутні значення None.
    path = write_csv("RG-1,2.5,Львів\n")
    with pytest.raises(DataError, match="порожнє поле status"):
        load_records(path)


def test_extra_values_are_reported(write_csv) -> None:
    path = write_csv("RG-1,2.5,Львів,in_transit,3,зайве\n")
    with pytest.raises(DataError, match="зайві значення"):
        load_records(path)


@pytest.mark.parametrize(
    ("line", "message"),
    [
        ("RG-1,0,Львів,in_transit,3", "більшим за нуль"),
        ("RG-1,-1.5,Львів,in_transit,3", "більшим за нуль"),
        ("RG-1,nan,Львів,in_transit,3", "скінченним"),
        ("RG-1,1.0,Львів,in_transit,-1", "від'ємним"),
        ("RG-1,1.0,Львів,in_transit,два", "цілим числом"),
        ("RG-1,1.0,Львів,lost,3", "status"),
    ],
)
def test_invalid_values_are_rejected(write_csv, line: str, message: str) -> None:
    with pytest.raises(DataError, match=message):
        load_records(write_csv(line + "\n"))


def test_boundary_values_are_accepted() -> None:
    record = parse_row(
        {"tracking": "R", "weight": "0.001", "city": "Київ", "status": "accepted", "days": "0"}, 2
    )
    assert record["weight"] == 0.001
    assert record["days"] == 0


def test_duplicate_tracking_is_rejected(write_csv) -> None:
    path = write_csv("RG-1,1,Київ,accepted,1\nRG-1,2,Львів,accepted,2\n")
    with pytest.raises(DataError, match="Рядок 3: дубльований номер посилки RG-1"):
        load_records(path)


def test_missing_file_is_data_error(tmp_path: Path) -> None:
    with pytest.raises(DataError, match="Не вдалося прочитати") as info:
        load_records(tmp_path / "немає.csv")
    assert isinstance(info.value.__cause__, FileNotFoundError)
