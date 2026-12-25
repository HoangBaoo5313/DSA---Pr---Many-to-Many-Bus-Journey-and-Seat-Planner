package com.busplanner.ds;
import java.util.Arrays;

public class ArrayStack<T> {
    private Object[] data = new Object[16];
    private int size = 0;
    
    public void push(T value) {
        if (size == data.length) data = Arrays.copyOf(data, data.length * 2);
        data[size++] = value;
    }

    public T pop() {
        if (size == 0) throw new RuntimeException("Stack is empty");
        size--;
        T value = (T) data[size];
        data[size] = null;
        return value;
    }

    public T peek() {
        if (size == 0) throw new RuntimeException("Stack is empty");
        return (T) data[size - 1];
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public static void main(String[] args) {
        ArrayStack<Integer> s = new ArrayStack<>();
        for (int i = 1; i <= 20; i++) s.push(i);
        while (!s.isEmpty()) System.out.print(s.pop() + " ");
    }
}
