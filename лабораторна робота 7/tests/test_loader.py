"""Тести loader: CSV → об'єкти, помилки з номером рядка."""

from pathlib import Path

import pytest

from kzp_lab07.errors import DataError
from kzp_lab07.loader import create_parcel, load_parcels
from kzp_lab07.models import ExpressParcel, RegularParcel

DATA = Path(__file__).resolve().parent.parent / "data"


def test_loader_creates_both_subtypes() -> None:
    parcels = load_parcels(DATA / "input.csv")
    assert len(parcels) == 8
    assert isinstance(parcels[0], RegularParcel)
    assert isinstance(parcels[1], ExpressParcel)
    assert [type(p).__name__ for p in parcels].count("ExpressParcel") == 3
    assert parcels[-1].city == "Київ, Оболонь"


def test_subtype_is_chosen_by_prefix_case_insensitive() -> None:
    row = {"tracking": "ex-9", "weight": "1", "city": "Київ", "status": "accepted", "days": "1"}
    assert isinstance(create_parcel(row, 2), ExpressParcel)


def test_header_only_file_gives_empty_list() -> None:
    assert load_parcels(DATA / "empty.csv") == []


def test_completely_empty_file_is_rejected(write_csv) -> None:
    with pytest.raises(DataError, match="порожній"):
        load_parcels(write_csv("", header=""))


def test_missing_column_is_reported(write_csv) -> None:
    path = write_csv("RG-1,2.5,Львів,in_transit\n", header="tracking,weight,city,status\n")
    with pytest.raises(DataError, match="немає стовпців: days"):
        load_parcels(path)


def test_broken_number_reports_row_and_cause() -> None:
    with pytest.raises(DataError) as info:
        load_parcels(DATA / "broken.csv")
    assert "Рядок 3" in str(info.value)
    assert isinstance(info.value.__cause__, ValueError)


@pytest.mark.parametrize(
    ("line", "message"),
    [
        ("RG-1,0,Львів,in_transit,3", "weight"),
        ("RG-1,1.0,Львів,in_transit,-1", "від'ємним"),
        ("RG-1,1.0,Львів,in_transit,два", "цілим числом"),
        ("RG-1,1.0,Львів,lost,3", "status"),
        ("RG-1,1.0,,in_transit,3", "порожнє поле city"),
        ("RG-1,1.0,Львів,in_transit,3,зайве", "зайві значення"),
    ],
)
def test_invalid_rows_are_rejected_by_setters_or_loader(write_csv, line: str, message: str) -> None:
    with pytest.raises(DataError, match=message) as info:
        load_parcels(write_csv(line + "\n"))
    assert "Рядок 2" in str(info.value)


def test_duplicate_tracking_is_rejected(write_csv) -> None:
    with pytest.raises(DataError, match="дубльований"):
        load_parcels(write_csv("RG-1,1,Київ,accepted,1\nRG-1,2,Львів,accepted,2\n"))


def test_missing_file_is_data_error(tmp_path: Path) -> None:
    with pytest.raises(DataError) as info:
        load_parcels(tmp_path / "немає.csv")
    assert isinstance(info.value.__cause__, FileNotFoundError)
