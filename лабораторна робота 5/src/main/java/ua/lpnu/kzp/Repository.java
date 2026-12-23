package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Типобезпечне сховище об'єктів у пам'яті.
 *
 * <p>Параметр типу {@code T} фіксує, які об'єкти можна додати: компілятор не дасть
 * покласти в {@code Repository<Parcel>} рядок, а читання не потребує приведення типів.</p>
 *
 * @param <T> тип записів
 */
public final class Repository<T> {
    private final List<T> items = new ArrayList<>();

    /**
     * Створює порожнє сховище.
     */
    public Repository() {
        // Порожнє сховище; записи додаються через add.
    }

    /**
     * Додає запис.
     *
     * @param item запис, не {@code null}
     * @throws NullPointerException якщо запис дорівнює {@code null}
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "Запис не може бути null"));
    }

    /**
     * Додає всі записи з колекції.
     *
     * @param newItems записи, жоден не може бути {@code null}
     */
    public void addAll(List<? extends T> newItems) {
        newItems.forEach(this::add);
    }

    /**
     * Повертає незмінний знімок усіх записів.
     *
     * <p>Зміни сховища після виклику не впливають на знімок, а знімок не можна змінити ззовні.</p>
     *
     * @return копія списку записів
     */
    public List<T> all() {
        return List.copyOf(items);
    }

    /**
     * Шукає записи за умовою.
     *
     * <p>{@code Predicate<? super T>} дозволяє передати умову для супертипу, наприклад
     * {@code Predicate<Object>} або {@code Predicate<Parcel>} для {@code Repository<ExpressParcel>}.</p>
     *
     * @param condition умова відбору
     * @return незмінний список записів, що задовольняють умову, у порядку додавання
     */
    public List<T> find(Predicate<? super T> condition) {
        Objects.requireNonNull(condition, "Умова не може бути null");
        return items.stream().filter(condition).toList();
    }

    /**
     * Повертає кількість записів.
     *
     * @return розмір сховища
     */
    public int size() {
        return items.size();
    }
}
