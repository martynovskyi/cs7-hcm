package com.cs7.hcm.config;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A {@code postgresql://user:password@host:port/db} URL split into what JDBC needs. */
record DatabaseUrl(String jdbcUrl, String username, String password) {

    private static final Pattern FORMAT = Pattern.compile("postgres(?:ql)?://([^:/@]+):(.*)@([^@/]+/[^@/]+)");

    static DatabaseUrl parse(String url) {
        Matcher m = FORMAT.matcher(url);
        if (!m.matches()) {
            throw new IllegalArgumentException("DATABASE_URL must look like postgresql://user:password@host:port/db");
        }
        return new DatabaseUrl("jdbc:postgresql://" + m.group(3), decode(m.group(1)), decode(m.group(2)));
    }

    private static String decode(String value) {
        // URLDecoder targets form encoding, where '+' means a space; in a URL it is literal.
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    @Override
    public String toString() {
        return "DatabaseUrl[" + jdbcUrl + "]";
    }
}
