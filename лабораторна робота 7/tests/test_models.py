"""Тести моделі: властивості, setter-и, спеціальні методи, підтипи, протокол і dataclass."""

import dataclasses

import pytest

from kzp_lab07.models import CityCost, Costed, ExpressParcel, Parcel, RegularParcel


def regular(tracking: str = "RG-1", weight: float = 2.0, days: int = 3) -> RegularParcel:
    return RegularParcel(tracking, weight, "Львів", "in_transit", days)


def express(tracking: str = "EX-1", weight: float = 2.0, days: int = 1) -> ExpressParcel:
    return ExpressParcel(tracking, weight, "Київ", "accepted", days)


# ---- @property і setter-и ----


def test_properties_return_constructor_values() -> None:
    parcel = RegularParcel(" RG-1 ", 2.5, " Львів ", "IN_TRANSIT", 3)
    assert (parcel.tracking, parcel.city, parcel.weight, parcel.status, parcel.days) == (
        "RG-1",
        "Львів",
        2.5,
        "in_transit",
        3,
    )


def test_weight_setter_accepts_valid_and_boundary_values() -> None:
    parcel = regular()
    parcel.weight = 0.001
    assert parcel.weight == 0.001
    parcel.weight = "4.5"
    assert parcel.weight == 4.5


@pytest.mark.parametrize("value", [0, 0.0, -1.0, float("nan"), float("inf")])
def test_weight_setter_rejects_zero_negative_and_non_finite(value: float) -> None:
    parcel = regular()
    with pytest.raises(ValueError, match="weight"):
        parcel.weight = value
    assert parcel.weight == 2.0, "хибне значення не змінює стан"


def test_days_setter_accepts_zero_and_rejects_negative_or_non_int() -> None:
    parcel = regular()
    parcel.days = 0
    assert parcel.days == 0
    with pytest.raises(ValueError):
        parcel.days = -1
    with pytest.raises(ValueError):
        parcel.days = 2.5
    with pytest.raises(ValueError):
        parcel.days = True


def test_status_setter_normalizes_and_rejects_unknown() -> None:
    parcel = regular()
    parcel.status = " Delivered "
    assert parcel.status == "delivered"
    with pytest.raises(ValueError, match="status"):
        parcel.status = "lost"


def test_read_only_properties_and_blank_text() -> None:
    parcel = regular()
    with pytest.raises(AttributeError):
        parcel.tracking = "інший"
    with pytest.raises(ValueError):
        RegularParcel("  ", 1.0, "Львів", "accepted", 1)
    with pytest.raises(ValueError):
        RegularParcel("RG-1", 1.0, "", "accepted", 1)


def test_base_class_is_abstract() -> None:
    with pytest.raises(TypeError):
        Parcel("X", 1.0, "Київ", "accepted", 1)


# ---- спеціальні методи ----


def test_str_and_repr() -> None:
    parcel = regular()
    assert str(parcel) == "RG-1: Львів, 2.00 кг, 3 дн., звичайна"
    assert repr(parcel) == (
        "RegularParcel(tracking='RG-1', weight=2.0, city='Львів', status='in_transit', days=3)"
    )
    assert str(express()).endswith("експрес")


def test_equality_by_subtype_and_tracking() -> None:
    assert regular("RG-1", weight=1.0) == regular("RG-1", weight=9.0)
    assert regular("RG-1") != regular("RG-2")
    assert RegularParcel("X-1", 1, "Київ", "accepted", 1) != ExpressParcel(
        "X-1", 1, "Київ", "accepted", 1
    )


def test_eq_with_incompatible_type_returns_not_implemented() -> None:
    parcel = regular()
    assert parcel.__eq__("RG-1") is NotImplemented
    assert parcel != "RG-1"
    assert parcel != None  # noqa: E711


def test_duplicate_objects_collapse_in_set() -> None:
    assert len({regular("RG-1"), regular("RG-1", weight=5), regular("RG-2")}) == 2


def test_sorting_by_key() -> None:
    parcels = [regular("RG-3", 3.0), regular("RG-1", 1.0), regular("RG-2", 2.0)]
    ordered = sorted(parcels, key=lambda parcel: (parcel.weight, parcel.tracking))
    assert [parcel.tracking for parcel in ordered] == ["RG-1", "RG-2", "RG-3"]


# ---- підтипи й протокол ----


def test_subtypes_have_different_cost_formulas() -> None:
    # Звичайна: 40 + 12 × 2 + 2 × 3 = 70. Експрес: (40 + 24) × 1.5 + 25 + 10 × (3 − 1) = 141.
    assert regular().delivery_cost() == pytest.approx(70.0)
    assert express().delivery_cost() == pytest.approx(141.0)


def test_express_speed_fee_boundaries() -> None:
    # 3 дні і більше – без доплати за швидкість; 0 днів – максимальна доплата.
    assert express(days=3).delivery_cost() == pytest.approx(64 * 1.5 + 25)
    assert express(days=7).delivery_cost() == pytest.approx(64 * 1.5 + 25)
    assert express(days=0).delivery_cost() == pytest.approx(64 * 1.5 + 25 + 30)


def test_both_subtypes_satisfy_protocol() -> None:
    assert isinstance(regular(), Costed)
    assert isinstance(express(), Costed)


def test_duck_typed_object_satisfies_protocol() -> None:
    class Letter:
        city = "Рівне"

        def delivery_cost(self) -> float:
            return 15.0

    assert isinstance(Letter(), Costed)


# ---- dataclass ----


def test_frozen_dataclass_is_created_compared_and_immutable() -> None:
    first = CityCost("Київ", 2, 159.95)
    assert first == CityCost("Київ", 2, 159.95)
    assert first != CityCost("Київ", 1, 159.95)
    assert repr(first) == "CityCost(city='Київ', count=2, average_cost=159.95)"
    with pytest.raises(dataclasses.FrozenInstanceError):
        first.count = 3
    assert hash(first) == hash(CityCost("Київ", 2, 159.95))
