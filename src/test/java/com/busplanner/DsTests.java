package com.busplanner;

import static com.busplanner.AllTests.check;

import com.busplanner.ds.ArrayStack;
import com.busplanner.ds.LinkedQueue;

import java.util.ArrayDeque;
import java.util.Random;

/** Compares our own data structures with ArrayDeque from the Java library. */
public class DsTests {
    private static final int OPERATIONS = 10000;

    static void register() {
        AllTests.test("ArrayStack matches ArrayDeque", DsTests::stackMatchesArrayDeque);
        AllTests.test("LinkedQueue matches ArrayDeque", DsTests::queueMatchesArrayDeque);
    }

    static void stackMatchesArrayDeque() {
        Random random = new Random(1);
        ArrayStack<Integer> stack = new ArrayStack<>();
        ArrayDeque<Integer> expected = new ArrayDeque<>();

        for (int i = 0; i < OPERATIONS; i++) {
            if (expected.isEmpty() || random.nextInt(5) < 3) {
                stack.push(i);
                expected.push(i);
            } else {
                check(stack.peek().equals(expected.peek()), "wrong peek at operation " + i);
                check(stack.pop().equals(expected.pop()), "wrong pop at operation " + i);
            }
            check(stack.size() == expected.size(), "wrong size at operation " + i);
        }
    }

    static void queueMatchesArrayDeque() {
        Random random = new Random(2);
        LinkedQueue<Integer> queue = new LinkedQueue<>();
        ArrayDeque<Integer> expected = new ArrayDeque<>();

        for (int i = 0; i < OPERATIONS; i++) {
            if (expected.isEmpty() || random.nextBoolean()) {
                queue.enqueue(i);
                expected.addLast(i);
            } else {
                check(queue.peek().equals(expected.peekFirst()), "wrong peek at operation " + i);
                check(queue.dequeue().equals(expected.pollFirst()), "wrong dequeue at operation " + i);
            }
            check(queue.size() == expected.size(), "wrong size at operation " + i);
        }
    }
}
