/*
 * Copyright (C) 2008 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.database;

import java.util.Comparator;
import java.util.Iterator;

/**
 * Does a join on two cursors using the specified columns or a custom
 * comparator. The cursors must already be sorted on each of the compared
 * columns. This joiner only supports the case where the tuple of key column
 * values is unique.
 * <p>
 * Typical usage:
 *
 * <pre>
 * CursorJoiner joiner = new CursorJoiner(cursorA, keyColumnsofA, cursorB, keyColumnsofB);
 * for (CursorJointer.Result joinerResult : joiner) {
 *     switch (joinerResult) {
 *         case LEFT:
 *             // handle case where a row in cursorA is unique
 *             break;
 *         case RIGHT:
 *             // handle case where a row in cursorB is unique
 *             break;
 *         case BOTH:
 *             // handle case where a row with the same key is in both cursors
 *             break;
 *     }
 * }
 * </pre>
 */
public final class CursorJoiner
        implements Iterator<CursorJoiner.Result>, Iterable<CursorJoiner.Result> {
    private final Cursor mCursorLeft;
    private final Cursor mCursorRight;
    private boolean mCompareResultIsValid;
    private Result mCompareResult;

    private final Comparator<Cursor> mComparator;

    /**
     * The result of a call to next().
     */
    public enum Result {
        /** The row currently pointed to by the left cursor is unique */
        RIGHT,
        /** The row currently pointed to by the right cursor is unique */
        LEFT,
        /** The rows pointed to by both cursors are the same */
        BOTH
    }

    /**
     * Initializes the CursorJoiner and resets the cursors to the first row. The left and right
     * column name arrays must have the same number of columns. Assumes the columns being compared
     * are strings and are sorted in ascending order.
     * @param cursorLeft The left cursor to compare
     * @param columnNamesLeft The column names to compare from the left cursor
     * @param cursorRight The right cursor to compare
     * @param columnNamesRight The column names to compare from the right cursor
     * @see #CursorJoiner(Cursor, Cursor, Comparator)
     */
    public CursorJoiner(
            Cursor cursorLeft, String[] columnNamesLeft,
            Cursor cursorRight, String[] columnNamesRight) {
        this(cursorLeft, cursorRight, new LegacyCursorComparator(cursorLeft, columnNamesLeft,
                cursorRight, columnNamesRight));
    }

    /**
     * Initializes the CursorJoiner and resets the cursors to the first row.
     * Sets a custom comparator to choose how to compare like cursors, allowing
     * control over sort order and support for data types other than string.
     * @param cursorLeft The left cursor to compare
     * @param cursorRight The right cursor to compare
     * @param comparator Comparator used to determine how to iterate through the sorted cursors.
     */
    public CursorJoiner(Cursor cursorLeft, Cursor cursorRight, Comparator<Cursor> comparator) {
        mCursorLeft = cursorLeft;
        mCursorRight = cursorRight;

        cursorLeft.moveToFirst();
        cursorRight.moveToFirst();

        mCompareResultIsValid = false;

        mComparator = comparator;
    }

    public Iterator<Result> iterator() {
        return this;
    }

    /**
     * Returns whether or not there are more rows to compare using next().
     * @return true if there are more rows to compare
     */
    public boolean hasNext() {
        if (mCompareResultIsValid) {
            switch (mCompareResult) {
                case BOTH:
                    return !mCursorLeft.isLast() || !mCursorRight.isLast();

                case LEFT:
                    return !mCursorLeft.isLast() || !mCursorRight.isAfterLast();

                case RIGHT:
                    return !mCursorLeft.isAfterLast() || !mCursorRight.isLast();

                default:
                    throw new IllegalStateException("bad value for mCompareResult, "
                            + mCompareResult);
            }
        } else {
            return !mCursorLeft.isAfterLast() || !mCursorRight.isAfterLast();
        }
    }

    /**
     * Returns the comparison result of the next row from each cursor. If one cursor
     * has no more rows but the other does then subsequent calls to this will indicate that
     * the remaining rows are unique.
     * <p>
     * The caller must check that hasNext() returns true before calling this.
     * <p>
     * Once next() has been called the cursors specified in the result of the call to
     * next() are guaranteed to point to the row that was indicated. Reading values
     * from the cursor that was not indicated in the call to next() will result in
     * undefined behavior.
     * @return LEFT, if the row pointed to by the left cursor is unique, RIGHT
     *   if the row pointed to by the right cursor is unique, BOTH if the rows in both
     *   cursors are the same.
     */
    public Result next() {
        if (!hasNext()) {
            throw new IllegalStateException("you must only call next() when hasNext() is true");
        }
        incrementCursors();
        assert hasNext();

        boolean hasLeft = !mCursorLeft.isAfterLast();
        boolean hasRight = !mCursorRight.isAfterLast();

        if (hasLeft && hasRight) {
            int result = mComparator.compare(mCursorLeft, mCursorRight);
            if (result < 0) {
                mCompareResult = Result.LEFT;
            } else if (result > 0) {
                mCompareResult = Result.RIGHT;
            } else {
                mCompareResult = Result.BOTH;
            }
        } else if (hasLeft) {
            mCompareResult = Result.LEFT;
        } else  {
            assert hasRight;
            mCompareResult = Result.RIGHT;
        }
        mCompareResultIsValid = true;
        return mCompareResult;
    }

    public void remove() {
        throw new UnsupportedOperationException("not implemented");
    }

    /**
     * Increment the cursors past the rows indicated in the most recent call to next().
     * This will only have an affect once per call to next().
     */
    private void incrementCursors() {
        if (mCompareResultIsValid) {
            switch (mCompareResult) {
                case LEFT:
                    mCursorLeft.moveToNext();
                    break;
                case RIGHT:
                    mCursorRight.moveToNext();
                    break;
                case BOTH:
                    mCursorLeft.moveToNext();
                    mCursorRight.moveToNext();
                    break;
            }
            mCompareResultIsValid = false;
        }
    }

    /**
     * Cursor comparator used with the original implementation of CursorJoiner.
     * By assuming that the values being compared are strings, this
     * implementation has some major flaws as the default implementation.
     */
    private static class LegacyCursorComparator implements Comparator<Cursor> {
        private final int[] mColumnsLeft;
        private final int[] mColumnsRight;
        private final String[] mValues;

        public LegacyCursorComparator(Cursor cursorLeft, String[] columnNamesLeft,
                Cursor cursorRight, String[] columnNamesRight) {
            if (columnNamesLeft.length != columnNamesRight.length) {
                throw new IllegalArgumentException(
                        "you must have the same number of columns on the left and right, "
                        + columnNamesLeft.length + " != " + columnNamesRight.length);
            }

            mColumnsLeft = buildColumnIndiciesArray(cursorLeft, columnNamesLeft);
            mColumnsRight = buildColumnIndiciesArray(cursorRight, columnNamesRight);

            mValues = new String[mColumnsLeft.length * 2];
        }

        /**
         * Lookup the indicies of the each column name and return them in an array.
         * @param cursor the cursor that contains the columns
         * @param columnNames the array of names to lookup
         * @return an array of column indices
         */
        private int[] buildColumnIndiciesArray(Cursor cursor, String[] columnNames) {
            int[] columns = new int[columnNames.length];
            for (int i = 0; i < columnNames.length; i++) {
                columns[i] = cursor.getColumnIndexOrThrow(columnNames[i]);
            }
            return columns;
        }

        public int compare(Cursor leftCursor, Cursor rightCursor) {
            /*
             * Why do we copy our values first into mValues then compare? We
             * could be more efficient by failing fast if we compared each
             * column one-at-time. For now, I'm leaving the original code in
             * tact though to more easily verify correctness of this patch.
             */
            populateValues(mValues, leftCursor, mColumnsLeft, 0 /* start filling at index 0 */);
            populateValues(mValues, rightCursor, mColumnsRight, 1 /* start filling at index 1 */);
            return compareStrings(mValues);
        }

        /**
         * Reads the strings from the cursor that are specifed in the columnIndicies
         * array and saves them in values beginning at startingIndex, skipping a slot
         * for each value. If columnIndicies has length 3 and startingIndex is 1, the
         * values will be stored in slots 1, 3, and 5.
         * @param values the String[] to populate
         * @param cursor the cursor from which to read
         * @param columnIndicies the indicies of the values to read from the cursor
         * @param startingIndex the slot in which to start storing values, and must be either 0 or 1.
         */
        private static void populateValues(String[] values, Cursor cursor, int[] columnIndicies,
                int startingIndex) {
            assert startingIndex == 0 || startingIndex == 1;
            for (int i = 0; i < columnIndicies.length; i++) {
                values[startingIndex + i*2] = cursor.getString(columnIndicies[i]);
            }
        }

        /**
         * Compare the values. Values contains n pairs of strings. If all the pairs of strings match
         * then returns 0. Otherwise returns the comparison result of the first non-matching pair
         * of values, -1 if the first of the pair is less than the second of the pair or 1 if it
         * is greater.
         * @param values the n pairs of values to compare
         * @return -1, 0, or 1 as described above.
         */
        private static int compareStrings(String... values) {
            if ((values.length % 2) != 0) {
                throw new IllegalArgumentException("you must specify an even number of values");
            }

            for (int index = 0; index < values.length; index+=2) {
                if (values[index] == null) {
                    if (values[index+1] == null) continue;
                    return -1;
                }

                if (values[index+1] == null) {
                    return 1;
                }

                int comp = values[index].compareTo(values[index+1]);
                if (comp != 0) {
                    return comp < 0 ? -1 : 1;
                }
            }

            return 0;
        }
    }
}
