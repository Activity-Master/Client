package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base.IWarehouseBaseTable;

import com.entityassist.querybuilder.builders.PredicateBuilder;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.metamodel.Metamodel;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.hibernate.query.criteria.JpaCriteriaQuery;
import org.hibernate.query.criteria.JpaQueryableCriteria;

import java.util.UUID;
import java.util.function.BiFunction;

/** Security-aware builders share the row filters declared on IQueryBuilderDefault. */
public interface IQueryBuilderSecurity<
                J extends IQueryBuilderSecurity<J, E, I>, E extends IWarehouseBaseTable<E, J, I>, I extends UUID>
        extends IQueryBuilderDefault<J, E, I> {
    /** Start a traversal on the enclosing selection or mutation using the caller's lifecycle policy. */
    static RoleTraversal roles(HibernateCriteriaBuilder cb, JpaQueryableCriteria<?> query, Metamodel model,
            BiFunction<JpaCriteriaQuery<Tuple>, Path<?>, Predicate> live) {
        return new RoleTraversal(cb, query, model, live);
    }

    /**
     * Match a warehouse grant to a base row, its owning system and an admitted token.
     * The caller provides the enterprise, flag and effective-date predicate for this grant.
     * Keep origin and credential restrictions when the role query has multiple seeds.
     */
    static PredicateBuilder matchingGrant(HibernateCriteriaBuilder cb, Path<?> grant,
            Expression<UUID> baseId, Expression<UUID> system, Predicate liveGrant,
            String permission, Expression<UUID> member) {
        return PredicateBuilder.on(cb, grant)
                .eq("base.id", baseId)
                .eq("systemID.id", system)
                .require(liveGrant)
                .isTrue(permission)
                .eq("securityTokenID.id", member);
    }
}
