package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.entityassist.querybuilder.ProjectionRows;
import jakarta.persistence.criteria.AbstractQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.hibernate.query.criteria.JpaFrom;
import org.hibernate.query.criteria.JpaPredicate;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

/**
 * Correlated event links within one enterprise and system. These probes identify
 * candidate events only. Apply lifecycle, concept and permission checks separately.
 */
public record EventProjection(@NonNull WarehouseProjection warehouse, @NonNull AbstractQuery<?> scope,
                              @NonNull Expression<UUID> id) {
    public Predicate linked(Path<?> link) {
        return warehouse.projection().where(link).require(warehouse.inScope(link)).eq("eventID.id", id).build();
    }

    private ProjectionRows<?> links(String table) {
        var p = warehouse.projection();
        return p.rows(scope, p.model().entity(table).getJavaType()).where(this::linked);
    }

    public ProjectionRows<?> participants() {
        return links("EventXInvolvedParty");
    }

    public Predicate involves(Expression<UUID> party) {
        return participants().matching(link -> link.eq("involvedPartyID.id", party)).exists();
    }

    /** All supplied names must match the same type. Use this to pin a computed name to a parameter. */
    @SafeVarargs
    public final ProjectionRows<?> typeNamed(Expression<String> expected, Expression<String>... constraints) {
        var pins = constraints.clone();
        return links("EventXEventType").where(link -> {
            var type = link.join("eventTypeID");
            var checks = warehouse.projection().where(type).require(warehouse.inScope(type)).eq("name", expected);
            for (var constraint : pins) checks.eq("name", constraint);
            return checks.build();
        });
    }

    @SafeVarargs
    public final ProjectionRows<?> fieldsNamed(Expression<String>... names) {
        if (names.length == 0) throw new IllegalArgumentException("Missing field names");
        var labels = names.clone();
        return links("EventXClassification").where(link -> {
            var kind = link.join("classificationID");
            var checks = warehouse.projection().where(kind).require(warehouse.inScope(kind));
            return labels.length == 1 ? checks.eq("name", labels[0]).build()
                    : checks.in("name", (Object[]) labels).build();
        });
    }

    /** Keep missing and malformed fields visible when aggregating event history. */
    public static Fields leftFields(WarehouseProjection warehouse, JpaFrom<?, ?> event) {
        var field = event.join(warehouse.projection().model().entity("EventXClassification").getJavaType(), JoinType.LEFT);
        field.on(warehouse.linkedTo(field, "eventID", event));
        return new Fields(warehouse, field, warehouse.leftJoinInScope(field, "classificationID"));
    }

    public record Fields(@NonNull WarehouseProjection warehouse, @NonNull Path<?> field, @NonNull Path<?> kind) {
        private JpaPredicate named(String name) {
            var cb = warehouse.projection().cb();
            return cb.equal(kind.get("name"), cb.literal(name));
        }

        public Expression<? extends String> max(String name) {
            return warehouse.projection().maxWhere(field.<String>get("value"), named(name));
        }

        /** Count the matching rows even if the value is null. */
        public Expression<Long> countRows(String name) {
            return warehouse.projection().countWhere(warehouse.projection().cb().literal(1), named(name));
        }
    }
}
