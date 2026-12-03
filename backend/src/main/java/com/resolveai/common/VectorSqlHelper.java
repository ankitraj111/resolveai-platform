package com.resolveai.common;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Formats float/double embedding lists into pgvector literal syntax (e.g. "[0.1,0.2,...]").
 */
public final class VectorSqlHelper {

    private VectorSqlHelper() {
    }

    public static String toPgVectorLiteral(List<Double> vector) {
        if (vector == null || vector.isEmpty()) {
            throw new IllegalArgumentException("Embedding vector must not be empty");
        }
        return vector.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(",", "[", "]"));
    }
}
