package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.entityassist.querybuilder.Projection;
import com.entityassist.querybuilder.builders.Mutation;
import com.guicedee.activitymaster.fsdm.client.services.builders.WarehouseMutation.Right;
import io.smallrye.mutiny.Uni;
import jakarta.persistence.criteria.AbstractQuery;
import jakarta.persistence.criteria.Expression;
import org.hibernate.reactive.mutiny.Mutiny;
import org.jspecify.annotations.NonNull;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Supplier;

/**
 * Replace a parent's complete grant set under the caller's ownership lock and transaction.
 * The writer stamps replacements. Existing grants for this parent include every writer.
 */
public final class GrantReconciliation {
    public record Target(@NonNull String parent, @NonNull String grants) {}

    public static final Target RESOURCE = new Target("ResourceItem", "ResourceItemSecurityToken");
    public static final Target RESOURCE_DATA = new Target("ResourceItemData", "ResourceItemDataSecurityToken");

    private enum Audience { EMPTY, SINGLE, MANY }
    private record Shape(Target target, Set<Right> rights, Audience audience) {}

    private static final int MATCH = 0, INSERT = 1, REPLACE = 2;

    private final Mutiny.StatelessSession session;
    private final UUID enterprise, writer;
    private final Set<Right> rights;
    private final List<UUID> recipients;
    private final Set<UUID> distinct;

    private GrantReconciliation(Mutiny.StatelessSession session, UUID enterprise, UUID writer,
            Set<Right> rights, List<UUID> recipients) {
        this.session = Objects.requireNonNull(session);
        this.enterprise = Objects.requireNonNull(enterprise);
        this.writer = Objects.requireNonNull(writer);
        this.rights = Set.copyOf(rights);
        this.recipients = List.copyOf(recipients);
        this.distinct = Set.copyOf(this.recipients);
    }

    public static GrantReconciliation forRecipients(Mutiny.StatelessSession session, UUID enterprise, UUID writer,
            List<UUID> recipients, Right first, Right... remaining) {
        return new GrantReconciliation(session, enterprise, writer, EnumSet.of(first, remaining), recipients);
    }

    /** Caller authorizes the parent before invoking this method. Empty recipients revoke all unexpired grants. */
    public Uni<Void> replaceAll(Target target, UUID parent, Supplier<? extends RuntimeException> failure) {
        var query = Projection.select(session, Integer.class, shape(target), (p, shape) ->
                p.query().select(comparison(p, p.query(), shape, p.cb().parameter(UUID.class, "parent"))));
        return bind(query, parent).getSingleResult().chain(state -> apply(target, parent, state, failure));
    }

    /**
     * Reconcile an authorized resource and its sole data row under the same ownership lock.
     * Compare both grant sets at one statement time and reject missing or ambiguous data before writing.
     */
    public Uni<Void> replaceResourceAndData(UUID resource, Supplier<? extends RuntimeException> failure) {
        var query = Projection.select(session, Object[].class, shape(RESOURCE), GrantReconciliation::resourceAndData);
        return bind(query, resource).setMaxResults(2).getResultList().chain(rows -> {
            if (rows.size() != 1) throw failure.get();
            var row = rows.getFirst();
            return apply(RESOURCE, resource, (int) row[1], failure)
                    .chain(() -> apply(RESOURCE_DATA, (UUID) row[0], (int) row[2], failure));
        });
    }

    private Shape shape(Target target) {
        return new Shape(target, rights, switch (recipients.size()) {
            case 0 -> Audience.EMPTY;
            case 1 -> Audience.SINGLE;
            default -> Audience.MANY;
        });
    }

    private <T> Mutiny.SelectionQuery<T> bind(Mutiny.SelectionQuery<T> query, UUID parent) {
        query.setParameter("enterprise", enterprise).setParameter("parent", Objects.requireNonNull(parent));
        if (recipients.size() == 1) query.setParameter("token", recipients.getFirst());
        if (recipients.size() > 1) {
            query.setParameter("recipients", distinct).setParameter("total", (long) recipients.size())
                    .setParameter("distinctTokens", (long) distinct.size());
        }
        return query;
    }

    private static void resourceAndData(Projection<Object[]> p, Shape shape) {
        var cb = p.cb();
        var data = p.query().from(p.model().entity(RESOURCE_DATA.parent()).getJavaType());
        var resource = cb.parameter(UUID.class, "parent");
        var dataId = data.<UUID>get("id");
        var parentCheck = p.query().subquery(Integer.class);
        var dataCheck = p.query().subquery(Integer.class);
        parentCheck.select(comparison(p, parentCheck, shape, resource));
        dataCheck.select(comparison(p, dataCheck, new Shape(RESOURCE_DATA, shape.rights(), shape.audience()), dataId));
        p.query().select(cb.array(List.of(dataId, parentCheck, dataCheck)))
                .where(p.where(data).eq("resource.id", resource)
                        .eqParameter("enterpriseID.id", UUID.class, "enterprise").build());
    }

    private static Expression<Integer> comparison(Projection<?> p, AbstractQuery<?> scope, Shape shape,
            Expression<UUID> parent) {
        var cb = p.cb();
        var row = scope.from(p.model().entity(shape.target().grants()).getJavaType());
        if (row.get("base").getJavaType() != p.model().entity(shape.target().parent()).getJavaType()) {
            throw new IllegalArgumentException("Grant target does not reference the requested parent type");
        }
        var now = p.statementTime(OffsetDateTime.class);
        scope.where(p.where(row).eqParameter("enterpriseID.id", UUID.class, "enterprise")
                .eq("base.id", parent).gt("effectiveToDate", now).build());
        // Count all unexpired rows, including future rows and rows with incorrect rights.
        var total = cb.count(row);
        var empty = cb.equal(total, 0L);
        if (shape.audience() == Audience.EMPTY) {
            return cb.<Integer>selectCase().when(empty, MATCH).otherwise(REPLACE);
        }
        var token = row.get("securityTokenID").<UUID>get("id");
        var matches = p.where(row).le("effectiveFromDate", now);
        for (var right : Right.values()) {
            var bit = row.<Boolean>get(attribute(right));
            matches.require(shape.rights().contains(right) ? cb.isTrue(bit) : cb.isFalse(bit));
        }
        var complete = p.where(row);
        if (shape.audience() == Audience.SINGLE) {
            // One matching row out of one already proves distinct membership.
            matches.eq(token, cb.parameter(UUID.class, "token"));
            complete.eq(total, 1L);
        } else {
            matches.require(token.in(cb.listParameter(UUID.class, "recipients")));
            complete.eq(total, cb.parameter(Long.class, "total"))
                    .eq(cb.countDistinct(token), cb.parameter(Long.class, "distinctTokens"));
        }
        complete.eq(p.countWhere(row.get("id"), matches.build()), total);
        return cb.<Integer>selectCase().when(empty, INSERT).when(complete.build(), MATCH).otherwise(REPLACE);
    }

    private Uni<Void> apply(Target target, UUID parent, int state, Supplier<? extends RuntimeException> failure) {
        if (state == MATCH) return Uni.createFrom().voidItem();
        var db = Mutation.on(session);
        if (state == INSERT) return insert(db, target, parent, failure);
        if (state != REPLACE) throw failure.get();
        var now = db.cb().function("statement_timestamp", OffsetDateTime.class);
        return db.update(target.grants())
                .setExpression("effectiveToDate", now)
                .setExpression("warehouseLastUpdatedTimestamp", now)
                .where(filters -> filters.eq("base.id", parent).eq("enterpriseID.id", enterprise)
                        .gt("effectiveToDate", now))
                .execute().chain(() -> insert(db, target, parent, failure));
    }

    private Uni<Void> insert(Mutation db, Target target, UUID parent, Supplier<? extends RuntimeException> failure) {
        if (recipients.isEmpty()) return Uni.createFrom().voidItem();
        var cb = db.cb();
        var insert = db.insertFrom(target.grants(), target.parent());
        // A row per input position preserves repeated recipients. Only the cardinality is structural.
        var token = cb.value(recipients.getLast());
        if (recipients.size() > 1) {
            var position = insert.query().from(cb.generateSeries(cb.literal(1), cb.literal(recipients.size())));
            var choice = cb.<Integer, UUID>selectCase(position);
            for (int i = 1; i < recipients.size(); i++) choice.when(i, cb.value(recipients.get(i - 1)));
            // A typed ELSE also gives PostgreSQL the type of each bound CASE result.
            token = choice.otherwise(cb.cast(token, UUID.class));
        }
        insert.value("id", cb.function("gen_random_uuid", UUID.class))
                .from("base.id", "id").keep("enterpriseID.id", "activeFlagID.id")
                .value("systemID.id", writer).value("securityTokenID.id", token)
                .value("originalSourceSystemID", writer).value("originalSourceSystemUniqueID", new UUID(0, 0));
        // INSERT SELECT projections bypass the numeric flag converter.
        for (var right : Right.values()) insert.value(attribute(right), cb.literal(rights.contains(right) ? 1 : 0));
        return insert.byId(parent).where(filters -> filters.eq("enterpriseID.id", enterprise))
                .expect(recipients.size(), failure);
    }

    private static String attribute(Right right) {
        return right.name().toLowerCase(Locale.ROOT) + "Allowed";
    }
}
