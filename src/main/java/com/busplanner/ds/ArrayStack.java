package com.busplanner.ds;

import java.util.Arrays;
import java.util.NoSuchElementException;

/** LIFO stack backed by an array that doubles in size when it is full. */
public class ArrayStack<T> {
    private Object[] data = new Object[8];
    private int size = 0;

    public void push(T value) {
        if (size == data.length) {
            data = Arrays.copyOf(data, size * 2);
        }
        data[size] = value;
        size++;
    }

    public T pop() {
        T value = peek();
        size--;
        data[size] = null;
        return value;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("stack is empty");
        }
        return (T) data[size - 1];
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }
}
