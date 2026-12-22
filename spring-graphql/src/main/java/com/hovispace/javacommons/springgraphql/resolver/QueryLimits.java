package com.hovispace.javacommons.springgraphql.resolver;

/**
 * Defaults and limits of the query arguments. The defaults must match the ones in {@code actions.graphqls}.
 */
public final class QueryLimits {

    public static final int DEFAULT_COUNT = 10;
    public static final int MAX_COUNT = 100;
    public static final int DEFAULT_OFFSET = 0;

    private QueryLimits() {}
}
