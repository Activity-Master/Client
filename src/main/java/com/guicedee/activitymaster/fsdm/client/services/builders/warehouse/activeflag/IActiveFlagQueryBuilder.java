package com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.activeflag;

import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderEnterprise;
import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderNamesAndDescriptions;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import static com.entityassist.enumerations.Operand.Equals;
import java.util.UUID;

/**
 * Query builder for Active Flag entities.
 *
 * @param <Q> The type of the query builder
 * @param <E> The type of the Active Flag entity
 */
public interface IActiveFlagQueryBuilder<Q extends IActiveFlagQueryBuilder<Q, E>, E extends IActiveFlag<E, Q>>
        extends IQueryBuilderNamesAndDescriptions<Q, E, UUID>, IQueryBuilderEnterprise<Q, E, UUID> {
    @Override
    default Path<?> flagForRange() {
        return getRoot();
    }

    default Q withAllowAccess(boolean allowed) {
        return where("allowAccess", Equals, allowed);
    }

    /** Require this flag's enterprise, access bit and half-open validity window. Name is a separate policy. */
    default <T extends Comparable<? super T>> Q withAccess(
            Expression<UUID> flagId, Expression<UUID> enterprise, Expression<T> statementTime) {
        return where("id", Equals, flagId).where("enterpriseID.id", Equals, enterprise)
                .withAllowAccess(true).effectiveAt(statementTime);
    }
}
