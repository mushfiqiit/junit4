package junit.framework;

import org.checkerframework.checker.index.qual.NonNegative;
import org.checkerframework.checker.index.qual.LTEqLengthOf;
import org.checkerframework.checker.index.qual.IndexOrHigh;


public class ComparisonCompactor {

    private static final String ELLIPSIS = "...";
    private static final String DELTA_END = "]";
    private static final String DELTA_START = "[";

    private @NonNegative int fContextLength;
    private String fExpected;
    private String fActual;
    private @LTEqLengthOf({"fExpected", "fActual"}) @NonNegative int fPrefix;
    private int fSuffix;
    private @IndexOrHigh("fExpected") int fExpectedEnd;
    private @IndexOrHigh("fActual") int fActualEnd;

    public ComparisonCompactor(@NonNegative int contextLength, String expected, String actual) {
        fContextLength = contextLength;
        fExpected = expected;
        fActual = actual;
    }

    @SuppressWarnings("deprecation")
    public String compact(String message) {
        if (fExpected == null || fActual == null || areStringsEqual()) {
            return Assert.format(message, fExpected, fActual);
        }

        findCommonPrefix();
        findCommonSuffix();
        String expected = compactString(fExpected, fPrefix, fExpectedEnd);
        String actual = compactString(fActual, fPrefix, fActualEnd);
        return Assert.format(message, expected, actual);
    }

    private String compactString(String source, @IndexOrHigh("#1") int begin, @IndexOrHigh("#1") int end) {
        String result = DELTA_START + source.substring(begin, end) + DELTA_END;

        if (fPrefix > 0) {
            result = computeCommonPrefix() + result;
        }
        if (fSuffix > 0) {
            result = result + computeCommonSuffix();
        }
        return result;
    }

    private void findCommonPrefix() {
        fPrefix = 0;
        int end = Math.min(fExpected.length(), fActual.length());
        for (; fPrefix < end; fPrefix++) {
            if (fExpected.charAt(fPrefix) != fActual.charAt(fPrefix)) {
                break;
            }
        }
    }

    
    private void findCommonSuffix() {
        int expectedSuffix = fExpected.length() - 1;
        int actualSuffix = fActual.length() - 1;
        for (; actualSuffix >= fPrefix && expectedSuffix >= fPrefix; actualSuffix--, expectedSuffix--) {
            if (fExpected.charAt(expectedSuffix) != fActual.charAt(actualSuffix)) {
                break;
            }
        }
        fSuffix = fExpected.length() - expectedSuffix;
        fExpectedEnd = expectedSuffix + 1;
        fActualEnd = actualSuffix + 1;
    }

    private String computeCommonPrefix() {
        int prefix = fPrefix;
        int context = fContextLength;
        if (prefix > context) {
            return ELLIPSIS + fExpected.substring(prefix - context, prefix);
        }
        return fExpected.substring(0, prefix);
    }

    private String computeCommonSuffix() {
        int start = fExpectedEnd;
        int end = Math.min(start + fContextLength, fExpected.length());
        return fExpected.substring(start, end) + (start < fExpected.length() - fContextLength ? ELLIPSIS : "");
    }

    private boolean areStringsEqual() {
        return fExpected.equals(fActual);
    }
}
