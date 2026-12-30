package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.entityassist.querybuilder.Projection;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Selection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.hibernate.query.criteria.JpaExpression;
import org.hibernate.query.criteria.JpaPredicate;
import org.jspecify.annotations.NonNull;

import java.time.Instant;

/**
 * Text values keyed by a prefixed classification name. Supply the existing link
 * and classification paths so the caller controls join type and ownership.
 * This projection does not filter rows or grant access.
 */
public record ClassificationValues(@NonNull Projection<?> projection, @NonNull Expression<String> prefix) {
    /** Suffixes are structural constants. Bind the prefix on each execution. */
    public Expression<String> name(String suffix) {
        var cb = projection.cb();
        return cb.concat(prefix, cb.literal(suffix));
    }

    public JpaPredicate named(Path<?> classification, String suffix) {
        return projection.cb().equal(classification.get("name"), name(suffix));
    }

    public JpaExpression<? extends String> max(Path<?> link, Path<?> classification, String suffix) {
        return projection.maxWhere(link.<String>get("value"), named(classification, suffix));
    }

    /** Project prefixed text fields with lower-case aliases for a derived table. */
    public List<Selection<?>> columns(
            Path<?> link, Path<?> classification, String... suffixes) {
        var columns = new ArrayList<Selection<?>>(suffixes.length);
        for (String suffix : suffixes) {
            columns.add(max(link, classification, suffix).alias(suffix.toLowerCase(Locale.ROOT)));
        }
        return columns;
    }

    /** Count non-null values, preserving duplicates. */
    public JpaExpression<Long> count(Path<?> link, Path<?> classification, String suffix) {
        return projection.countWhere(link.get("value"), named(classification, suffix));
    }

    /** For scoped names only. Removing the prefix length does not verify the prefix. */
    public JpaExpression<Long> countSuffixes(Path<?> link, Path<?> classification, String... suffixes) {
        if (suffixes.length == 0) throw new IllegalArgumentException("Missing classification suffixes");
        var cb = projection.cb();
        var suffix = cb.substring(classification.get("name"), cb.sum(cb.length(prefix), cb.literal(1)));
        return projection.countWhere(link.get("value"), cb.and(suffix.in((Object[]) suffixes)));
    }

    public Expression<Instant> instant(Path<?> link, String suffix) {
        return projection.instantWhen(named(link.get("classificationID"), suffix), link.get("value"));
    }
}
