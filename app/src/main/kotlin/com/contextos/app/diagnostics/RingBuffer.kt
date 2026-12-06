package com.contextos.app.diagnostics

/**
 * Fixed-capacity in-memory ring buffer (PLAN.md Fase 4): keeps the most recent
 * [capacity] items, thread-safe.
 */
class RingBuffer<T>(
    private val capacity: Int,
) {
    private val deque = ArrayDeque<T>(capacity)

    @Synchronized
    fun add(item: T) {
        if (capacity <= 0) return
        if (deque.size == capacity) deque.removeFirst()
        deque.addLast(item)
    }

    /** Oldest → newest snapshot. */
    @Synchronized
    fun snapshot(): List<T> = deque.toList()

    @Synchronized
    fun size(): Int = deque.size

    @Synchronized
    fun clear() = deque.clear()
}
