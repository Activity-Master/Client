package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.entityassist.querybuilder.Projection;
import com.entityassist.querybuilder.ProjectionRows;
import jakarta.persistence.criteria.AbstractQuery;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Subquery;
import jakarta.persistence.metamodel.Metamodel;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

/**
 * Enterprise and system ownership for mapped warehouse rows in an EntityAssist projection.
 * Use the same parameter expressions throughout the statement. Lifecycle and actor grants
 * are separate checks, so ranked queries can keep denied rows until after ranking.
 */
public record WarehouseProjection(@NonNull Projection<?> projection, @NonNull Expression<UUID> enterprise,
                                  @NonNull Expression<UUID> system) {
    /** Declare the scope once and share the same parameter expressions across nested queries. */
    public static WarehouseProjection named(Projection<?> p, String enterpriseParameter, String systemParameter) {
        if (enterpriseParameter.equals(systemParameter)) throw new IllegalArgumentException("Distinct scope parameters required");
        return new WarehouseProjection(p, p.cb().parameter(UUID.class, enterpriseParameter),
                p.cb().parameter(UUID.class, systemParameter));
    }

    /** Resolve the shared taxonomy owner. A duplicate core system must fail the scalar lookup. */
    public static Subquery<UUID> coreSystem(CriteriaBuilder cb, Metamodel model,
            CommonAbstractCriteria scope, Expression<UUID> enterprise) {
        var core = scope.subquery(UUID.class);
        var owner = core.from(model.entity("Systems").getJavaType());
        return core.select(owner.get("id")).where(cb.equal(owner.get("enterpriseID").get("id"), enterprise),
                cb.equal(owner.get("name"), cb.literal("Activity Master System")));
    }

    public Predicate inScope(Path<?> row) {
        return ownedBy(row, enterprise, system);
    }

    /** Scope the root and require every associated row to share its ownership. */
    public Predicate inScope(Path<?> root, Path<?>... related) {
        var cb = projection.cb();
        var checks = new Predicate[related.length + 1];
        checks[0] = inScope(root);
        for (int i = 0; i < related.length; i++) checks[i + 1] = sameScope(related[i], root);
        return cb.and(checks);
    }

    /** Lookups from a scoped event key, including a key projected by a derived table. */
    public EventProjection event(AbstractQuery<?> scope, Expression<UUID> id) {
        return new EventProjection(this, scope, id);
    }

    /** Correlate to the event's own enterprise and system. Scope the outer event separately. */
    public EventProjection eventRow(AbstractQuery<?> scope, Path<?> row) {
        return new WarehouseProjection(projection, row.get("enterpriseID").get("id"), row.get("systemID").get("id"))
                .event(scope, row.get("id"));
    }

    /** All links to a parent, before optional validity or grant filters. */
    public ProjectionRows<?> links(AbstractQuery<?> scope, String entity, String association, Path<?> parent) {
        return projection.rows(scope, projection.model().entity(entity).getJavaType())
                .where(link -> linkedTo(link, association, parent));
    }

    public Predicate sameScope(Path<?> row, Path<?> owner) {
        return ownedBy(row, owner.get("enterpriseID").get("id"), owner.get("systemID").get("id"));
    }

    private Predicate ownedBy(Path<?> row, Expression<UUID> tenant, Expression<UUID> owner) {
        var cb = projection.cb();
        return cb.and(cb.equal(row.get("enterpriseID").get("id"), tenant),
                cb.equal(row.get("systemID").get("id"), owner));
    }

    /** Keep the parent when the association is missing or belongs to a different owner. */
    public Join<?, ?> leftJoinInScope(From<?, ?> row, String association) {
        var joined = row.join(association, JoinType.LEFT);
        joined.on(sameScope(joined, row));
        return joined;
    }

    /** Match a warehouse link to a specific parent, including both ownership keys. */
    public Predicate linkedTo(Path<?> link, String association, Path<?> parent) {
        var cb = projection.cb();
        return cb.and(cb.equal(link.get(association).get("id"), parent.get("id")), sameScope(link, parent));
    }
}
