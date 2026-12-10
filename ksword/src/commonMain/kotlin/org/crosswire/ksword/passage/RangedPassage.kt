/**
 * Distribution License:
 * KSword is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License, version 2.1 or later
 * as published by the Free Software Foundation. This program is distributed
 * in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU Lesser General Public License for more details.
 *
 * The License is available on the internet at:
 * http://www.gnu.org/copyleft/lgpl.html
 * or by writing to:
 * Free Software Foundation, Inc.
 * 59 Temple Place - Suite 330
 * Boston, MA 02111-1307, USA
 *
 * © CrossWire Bible Society, 2005 - 2016
 *
 */
package org.crosswire.ksword.passage

import org.crosswire.common.util.Locale
import org.crosswire.ksword.versification.Versification

/**
 * A Passage implementation that stores a list of VerseRanges.
 * This implementation is optimized for storing biblical references
 * in a compact form by merging adjacent verse ranges.
 *
 * Based on JSword's RangedPassage but simplified for minimal functionality.
 *
 * @author Joe Walker (original JSword implementation)
 * @author DM Smith (original JSword implementation)
 * @author Martin Denham (KSword port)
 */
class RangedPassage(
    v11n: Versification,
    ref: String? = null,
    basis: Key? = null,
    language: Locale? = null
) : AbstractPassage(v11n, ref) {

    /**
     * Internal storage of non-overlapping, sorted verse ranges
     */
    private val store: MutableList<VerseRange> = mutableListOf()

    init {
        // Parse the reference string if provided
        if (!ref.isNullOrBlank()) {
            addVerses(ref, basis, language)
            normalizeRanges()
        }
    }

    override fun getVersification(): Versification {
        return v11n
    }

    override fun isWhole(): Boolean {
        return store.all { it.isWhole() }
    }

    override fun countVerses(): Int {
        return store.sumOf { it.getCardinality() }
    }

    override fun hasRanges(restrict: RestrictionType): Boolean {
        return countRanges(restrict) > 1
    }

    override fun countRanges(restrict: RestrictionType): Int {
        if (restrict == RestrictionType.NONE) {
            return store.size
        }

        // For other restriction types, count by iterating
        var count = 0
        val iter = rangeIterator(restrict)
        while (iter.hasNext()) {
            iter.next()
            count++
        }
        return count
    }

    override fun trimVerses(count: Int): Passage? {
        throw UnsupportedOperationException("trimVerses not implemented")
    }

    override fun trimRanges(count: Int, restrict: RestrictionType?): Passage? {
        throw UnsupportedOperationException("trimRanges not implemented")
    }

    override fun booksInPassage(): Int {
        val books = store.map { it.start.book }.toSet()
        return books.size
    }


    override fun rangeIterator(restrict: RestrictionType): Iterator<VerseRange> {
        if (restrict == RestrictionType.NONE) {
            return store.iterator()
        }

        // For other restriction types, split the stored ranges, expanding only one that crosses a boundary
        return VerseRangeIterator(store.iterator(), restrict)
    }

    override fun contains(key: Key): Boolean {
        if (key is Verse) {
            return store.any { it.contains(key) }
        }

        if (key is VerseRange) {
            return store.any { it.contains(key) }
        }

        if (key is Passage) {
            // Check if all verses in the passage are contained
            val iter = key.iterator()
            while (iter.hasNext()) {
                val verse = iter.next()
                if (!contains(verse)) {
                    return false
                }
            }
            return true
        }

        return false
    }

    override fun add(that: Key?) {
        if (that == null) {
            return
        }

        when (that) {
            is Verse -> {
                addRange(VerseRange(v11n, that, that))
            }
            is VerseRange -> {
                addRange(that)
            }
            is Passage -> {
                val iter = that.rangeIterator(RestrictionType.NONE)
                while (iter.hasNext()) {
                    addRange(iter.next())
                }
            }
            else -> {
                // Try iterating over it
                val iter = that.iterator()
                while (iter.hasNext()) {
                    add(iter.next())
                }
            }
        }
    }

    /**
     * Add a VerseRange to the internal store and normalize
     */
    private fun addRange(range: VerseRange) {
        store.add(range)
        normalizeRanges()
    }

    override fun remove(that: Key?) {
        if (that == null) {
            return
        }

        when (that) {
            is Verse -> {
                removeRange(VerseRange(v11n, that, that))
            }
            is VerseRange -> {
                removeRange(that)
            }
            is Passage -> {
                val iter = that.rangeIterator(RestrictionType.NONE)
                while (iter.hasNext()) {
                    removeRange(iter.next())
                }
            }
            else -> {
                // Try iterating over it
                val iter = that.iterator()
                while (iter.hasNext()) {
                    remove(iter.next())
                }
            }
        }
    }

    /**
     * Remove a VerseRange from the internal store
     */
    private fun removeRange(range: VerseRange) {
        val toRemove = mutableListOf<VerseRange>()
        val toAdd = mutableListOf<VerseRange>()

        for (existing in store) {
            if (existing.overlaps(range)) {
                toRemove.add(existing)
                val remainders = VerseRange.remainder(existing, range)
                toAdd.addAll(remainders)
            }
        }

        store.removeAll(toRemove)
        store.addAll(toAdd)
        normalizeRanges()
    }

    override fun containsAll(that: Passage?): Boolean {
        if (that == null) {
            return false
        }
        return contains(that as Key)
    }

    override fun iterator(): Iterator<Key> = iterator {
        store.forEach { range ->
            repeat(range.getCardinality()) { offset ->
                yield(v11n.decodeOrdinal(range.start.ordinal + offset))
            }
        }
    }

    override fun isEmpty(): Boolean {
        return store.isEmpty()
    }

    override fun clear() {
        store.clear()
    }

    override fun indexOf(that: Key): Int {
        // Optimized implementation for RangedPassage
        if (that is Verse) {
            var index = 0
            for (range in store) {
                if (range.contains(that)) {
                    return index + v11n.distance(range.start, that)
                }
                index += range.getCardinality()
            }
        }
        return -1
    }

    override val overview: String
        get() {
            val verses = countVerses()
            val books = booksInPassage()
            return "$verses verses in $books books"
        }

    /**
     * Normalize the store by merging adjacent verse ranges.
     * This keeps the storage compact and efficient.
     */
    private fun normalizeRanges() {
        if (store.size <= 1) {
            return
        }

        // Sort the ranges
        store.sortBy { it.start.ordinal }

        // Merge adjacent ranges
        val merged = mutableListOf<VerseRange>()
        var current: VerseRange? = null

        for (range in store) {
            if (current == null) {
                current = range
            } else if (current.adjacentTo(range)) {
                // Merge the ranges
                current = VerseRange(current, range)
            } else {
                merged.add(current)
                current = range
            }
        }

        if (current != null) {
            merged.add(current)
        }

        store.clear()
        store.addAll(merged)
    }

    /**
     * Passes stored ranges through, chopping any that crosses a [RestrictionType] boundary.
     */
    private class VerseRangeIterator(
        private val real: Iterator<VerseRange>,
        private val restrict: RestrictionType,
    ) : Iterator<VerseRange> {
        private var next: VerseRange? = null

        override fun hasNext(): Boolean = next != null || real.hasNext()

        override fun next(): VerseRange {
            val current = next ?: real.next()
            if (restrict.isSameScope(current.getVersification(), current.start, current.end)) {
                next = null
                return current
            }
            return splitNext(current)
        }

        /** Return the first in-scope chunk of [current] and keep the remainder for next time. */
        private fun splitNext(current: VerseRange): VerseRange {
            val first = current.rangeIterator(restrict).next()
            next = VerseRange.remainder(current, first).single()
            return first
        }
    }
}
