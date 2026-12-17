package org.junit;

import org.checkerframework.checker.index.qual.IndexOrHigh;
import org.checkerframework.checker.index.qual.NonNegative;

/**
 * Thrown when an {@link org.junit.Assert#assertEquals(Object, Object) assertEquals(String, String)} fails.
 * Create and throw a <code>ComparisonFailure</code> manually if you want to show users the
 * difference between two complex strings.
 * <p/>
 * Inspired by a patch from Alex Chaffee (alex@purpletech.com)
 *
 * @since 4.0
 */
public class ComparisonFailure extends AssertionError {
    /**
     * The maximum length for expected and actual strings. If it is exceeded, the strings should be shortened.
     *
     * @see ComparisonCompactor
     */
    private static final int MAX_CONTEXT_LENGTH = 20;
    private static final long serialVersionUID = 1L;

    /*
     * We have to use the f prefix until the next major release to ensure
     * serialization compatibility. 
     * See https://github.com/junit-team/junit4/issues/976
     */
    private String fExpected;
    private String fActual;

    /**
     * Constructs a comparison failure.
     *
     * @param message the identifying message or null
     * @param expected the expected string value
     * @param actual the actual string value
     */
    public ComparisonFailure(String message, String expected, String actual) {
        super(message);
        this.fExpected = expected;
        this.fActual = actual;
    }

    /**
     * Returns "..." in place of common prefix and "..." in place of common suffix between expected and actual.
     *
     * @see Throwable#getMessage()
     */
    @Override
    public String getMessage() {
        return new ComparisonCompactor(MAX_CONTEXT_LENGTH, fExpected, fActual).compact(super.getMessage());
    }

    /**
     * Returns the actual string value
     *
     * @return the actual string value
     */
    public String getActual() {
        return fActual;
    }

    /**
     * Returns the expected string value
     *
     * @return the expected string value
     */
    public String getExpected() {
        return fExpected;
    }

    private static class ComparisonCompactor {
        private static final String ELLIPSIS = "...";
        private static final String DIFF_END = "]";
        private static final String DIFF_START = "[";

        /**
         * The maximum length for <code>expected</code> and <code>actual</code> strings to show. When
         * <code>contextLength</code> is exceeded, the Strings are shortened.
         */
        private final @NonNegative int contextLength;
        private final String expected;
        private final String actual;

        /**
         * @param contextLength the maximum length of context surrounding the difference between the compared strings.
         * When context length is exceeded, the prefixes and suffixes are compacted.
         * @param expected the expected string value
         * @param actual the actual string value
         */
        public ComparisonCompactor(@NonNegative int contextLength, String expected, String actual) {
            this.contextLength = contextLength;
            this.expected = expected;
            this.actual = actual;
        }

        public String compact(String message) {
            if (expected == null || actual == null || expected.equals(actual)) {
                return Assert.format(message, expected, actual);
            } else {
                DiffExtractor extractor = new DiffExtractor();
                String compactedPrefix = extractor.compactPrefix();
                String compactedSuffix = extractor.compactSuffix();
                return Assert.format(message,
                        compactedPrefix + extractor.expectedDiff() + compactedSuffix,
                        compactedPrefix + extractor.actualDiff() + compactedSuffix);
            }
        }

        // Same loop as the old sharedPrefix(), but returns where the shared prefix ends instead of the prefix.
        private @IndexOrHigh({"expected", "actual"}) int sharedPrefixEnd() {
            int end = Math.min(expected.length(), actual.length());
            for (int i = 0; i < end; i++) {
                if (expected.charAt(i) != actual.charAt(i)) {
                    return i;
                }
            }
            return end;
        }

        // Same loop as the old sharedSuffix(), but returns where the shared suffix starts in source instead of the suffix.
        private @IndexOrHigh("#1") int sharedSuffixStart(String source, String other, @IndexOrHigh({"#1", "#2"}) int prefixEnd) {
            int sourceIndex = source.length() - 1;
            int otherIndex = other.length() - 1;
            while (sourceIndex >= prefixEnd && otherIndex >= prefixEnd
                    && source.charAt(sourceIndex) == other.charAt(otherIndex)) {
                sourceIndex--;
                otherIndex--;
            }
            return sourceIndex + 1;
        }

        private class DiffExtractor {
            private final String sharedPrefix;
            private final String sharedSuffix;
            private final @IndexOrHigh({"expected", "actual"}) int prefixEnd;
            private final @IndexOrHigh("expected") int expectedSuffixStart;
            private final @IndexOrHigh("actual") int actualSuffixStart;

            /**
             * Can not be instantiated outside {@link org.junit.ComparisonFailure.ComparisonCompactor}.
             */
            private DiffExtractor() {
                // Semantics preserving: sharedPrefix and sharedSuffix are the same strings as before. The indexes
                // kept alongside them are exactly the begin and end that extractDiff used to compute.
                prefixEnd = sharedPrefixEnd();
                expectedSuffixStart = sharedSuffixStart(expected, actual, prefixEnd);
                actualSuffixStart = sharedSuffixStart(actual, expected, prefixEnd);
                sharedPrefix = expected.substring(0, prefixEnd);
                sharedSuffix = expected.substring(expectedSuffixStart);
            }

            public String expectedDiff() {
                return extractDiff(expected, prefixEnd, expectedSuffixStart);
            }

            public String actualDiff() {
                return extractDiff(actual, prefixEnd, actualSuffixStart);
            }

            public String compactPrefix() {
                int begin = sharedPrefix.length() - contextLength;
                if (begin <= 0) {
                    return sharedPrefix;
                }
                return ELLIPSIS + sharedPrefix.substring(begin);
            }

            public String compactSuffix() {
                if (sharedSuffix.length() <= contextLength) {
                    return sharedSuffix;
                }
                return sharedSuffix.substring(0, contextLength) + ELLIPSIS;
            }

            private String extractDiff(String source, @IndexOrHigh("#1") int begin, @IndexOrHigh("#1") int end) {
                return DIFF_START + source.substring(begin, end) + DIFF_END;
            }
        }
    }
}
