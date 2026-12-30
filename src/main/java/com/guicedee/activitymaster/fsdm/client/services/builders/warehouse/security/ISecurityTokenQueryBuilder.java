package com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.security;

import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderNamesAndDescriptions;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.util.function.Function;
import static com.entityassist.enumerations.Operand.Equals;
import java.util.UUID;

/**
 * Query builder for Security Tokens.
 *
 * @param <J> The type of the query builder
 * @param <E> The type of the security token entity
 */
public interface ISecurityTokenQueryBuilder<J extends ISecurityTokenQueryBuilder<J, E>, E extends ISecurityToken<E, J>>
        extends IQueryBuilderNamesAndDescriptions<J, E, UUID> {
    /** Pin the mapped token key and its enterprise. The caller verifies the credential and grants. */
    default J withPrincipal(Expression<UUID> enterprise, Expression<UUID> tokenId) {
        return where("id", Equals, tokenId).where("enterpriseID.id", Equals, enterprise);
    }

    /** Apply both the allowed kind names and the caller's lifecycle policy to one classification join. */
    @SuppressWarnings("unchecked")
    default J withKinds(Function<Path<?>, Predicate> eligible, String... names) {
        if (names.length == 0) throw new IllegalArgumentException("Missing token kinds");
        var kind = getRoot().join("securityTokenClassificationID");
        getFilters().add(kind.get("name").in((Object[]) names));
        getFilters().add(java.util.Objects.requireNonNull(eligible.apply(kind)));
        return (J) this;
    }
}
