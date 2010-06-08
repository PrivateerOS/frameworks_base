package com.android.unit_tests;

import android.database.Cursor;
import android.database.CursorJoiner;
import android.database.MatrixCursor;

import java.util.Comparator;
import java.util.Iterator;

import junit.framework.TestCase;

public class CursorJoinerTest extends TestCase {
    /**
     * Tests joining on integer columns.
     */
    public void testIntegerColumn() {
        final String[] columnNames = { "key1" };

        MatrixCursor cursorLeft = new MatrixCursor(columnNames);
        cursorLeft.newRow().add(4);
        cursorLeft.newRow().add(32);
        cursorLeft.newRow().add(200);

        MatrixCursor cursorRight = new MatrixCursor(columnNames);
        cursorRight.newRow().add(5);
        cursorRight.newRow().add(32);
        cursorRight.newRow().add(200);
        cursorRight.newRow().add(1000);

        CursorJoiner.Result[] expectedResults = {
            CursorJoiner.Result.LEFT,
            CursorJoiner.Result.RIGHT,
            CursorJoiner.Result.BOTH,
            CursorJoiner.Result.BOTH,
            CursorJoiner.Result.RIGHT,
        };

        CursorJoiner joiner = new CursorJoiner(cursorLeft, cursorRight, new Comparator<Cursor>() {
            public int compare(Cursor a, Cursor b) {
                return compareLong(a.getLong(0), b.getLong(0));
            }
        });

        compareResults(joiner, expectedResults);
    }

    /**
     * Tests a custom comparator using two integer join columns; key1,
     * sorted in a descending fashion; key2, ascending.
     */
    public void testCustomComparator() {
        final String[] columnNamesLeft = { "key1", "key2", "foo" };
        final String[] columnNamesRight = { "foo", "bar", "key2", "key1" };

        MatrixCursor cursorLeft = new MatrixCursor(columnNamesLeft);
        cursorLeft.newRow().add(234).add(10).add("234-10");
        cursorLeft.newRow().add(230).add(100).add("230-100");
        cursorLeft.newRow().add(89).add(999).add("89-999");
        cursorLeft.newRow().add(9).add(1000).add("9-1000");

        MatrixCursor cursorRight = new MatrixCursor(columnNamesRight);
        cursorRight.newRow().add("dummy1").add("234-9").add(9).add(234);
        cursorRight.newRow().add("dummy2").add("230-100").add(100).add(230);
        cursorRight.newRow().add("dummy3").add("100-100").add(100).add(100);
        cursorRight.newRow().add("dummy4").add("1-1").add(1).add(1);

        CursorJoiner.Result[] expectedResults = {
            CursorJoiner.Result.RIGHT,
            CursorJoiner.Result.LEFT,
            CursorJoiner.Result.BOTH,
            CursorJoiner.Result.RIGHT,
            CursorJoiner.Result.LEFT,
            CursorJoiner.Result.LEFT,
            CursorJoiner.Result.RIGHT,
        };

        CursorJoiner joiner = new CursorJoiner(cursorLeft, cursorRight, new Comparator<Cursor>() {
            public int compare(Cursor leftCursor, Cursor rightCursor) {
                int resultKey1 = compareLong(leftCursor.getLong(0), rightCursor.getLong(3));
                if (resultKey1 != 0) {
                    return -resultKey1;
                }
                int resultKey2 = compareLong(leftCursor.getLong(1), rightCursor.getLong(2));
                if (resultKey2 != 0) {
                    return resultKey2;
                }
                return 0;
            }
        });

        compareResults(joiner, expectedResults);
    }

    private static int compareLong(long a, long b) {
        if (a < b) {
            return -1;
        } else if (a > b) {
            return 1;
        } else {
            return 0;
        }
    }

    private static void compareResults(CursorJoiner joiner, CursorJoiner.Result[] expectedResults) {
        Iterator<CursorJoiner.Result> iterator = joiner.iterator();
        int n = expectedResults.length;
        for (int i = 0; i < n; i++) {
            CursorJoiner.Result expectedResult = expectedResults[i];
            assertTrue("Insufficient results from joiner at position " + i, iterator.hasNext());
            CursorJoiner.Result actualResult = iterator.next();
            assertEquals("Mismatch at position " + i, expectedResult, actualResult);
        }
        assertFalse("Too many results from joiner", iterator.hasNext());
    }
}
