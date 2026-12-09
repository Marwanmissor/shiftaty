package com.marwan.shifts;

import java.util.ArrayList;
import java.util.List;

/**
 * The screens standing on top of a tab, in the order they were opened. Back pops one and that screen closes
 * itself, so back walks up a step at a time instead of leaving the app from the third screen down.
 *
 * A tab is not on the stack: the four tabs are peers, and اليوم is where back comes to rest. The stack holds
 * what is above them, which today is the settings board and the page open on it.
 */
final class Nav {
    private final List<String> stack = new ArrayList<>();

    /** Opening the screen that is already on top is not a second step. */
    void push(String k) {
        if (k == null || k.length() == 0) return;
        if (k.equals(top())) return;
        stack.add(k);
    }

    String top() { return stack.isEmpty() ? null : stack.get(stack.size() - 1); }

    String pop() { return stack.isEmpty() ? null : stack.remove(stack.size() - 1); }

    boolean has(String k) { return stack.contains(k); }

    /** Pages sit on the board, never on each other: opening one replaces the one that was open. */
    void dropPrefix(String prefix) {
        for (int i = stack.size() - 1; i >= 0; i--) if (stack.get(i).startsWith(prefix)) stack.remove(i);
    }

    void clear() { stack.clear(); }

    int depth() { return stack.size(); }

    String[] snapshot() { return stack.toArray(new String[0]); }

    /** Put the stack back the way a saved instance left it, so a rotation does not close the pages he opened. */
    void restore(String[] s) {
        stack.clear();
        if (s == null) return;
        for (String k : s) push(k);
    }
}
