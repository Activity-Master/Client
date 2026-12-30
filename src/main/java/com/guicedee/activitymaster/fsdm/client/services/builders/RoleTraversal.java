package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.entityassist.querybuilder.builders.PredicateBuilder;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.metamodel.Metamodel;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.hibernate.query.criteria.JpaCriteriaQuery;
import org.hibernate.query.criteria.JpaCteCriteria;
import org.hibernate.query.criteria.JpaQueryableCriteria;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * Bounded, statement-local traversal from eligible tokens to their parent roles.
 * The live predicate must enforce the enterprise, active flag and effective window
 * on every supplied row. Seal the seed with the caller's verified identity.
 */
public final class RoleTraversal {
    private final HibernateCriteriaBuilder cb;
    private final JpaQueryableCriteria<?> query;
    private final Metamodel model;
    private final BiFunction<JpaCriteriaQuery<Tuple>, Path<?>, Predicate> live;
    private List<String> seeds;
    private List<String> excluded;
    private int depth = -1;

    RoleTraversal(HibernateCriteriaBuilder cb, JpaQueryableCriteria<?> query, Metamodel model,
            BiFunction<JpaCriteriaQuery<Tuple>, Path<?>, Predicate> live) {
        this.cb = Objects.requireNonNull(cb);
        this.query = Objects.requireNonNull(query);
        this.model = Objects.requireNonNull(model);
        this.live = Objects.requireNonNull(live);
    }

    public RoleTraversal fromKinds(String... names) {
        if (names.length == 0) throw new IllegalArgumentException("At least one seed kind is required");
        seeds = List.of(names);
        return this;
    }

    /** These parent kinds cannot grant access or lead to higher roles. */
    public RoleTraversal excludingParentKinds(String... names) {
        if (names.length == 0) throw new IllegalArgumentException("Specify the excluded parent kinds");
        excluded = List.of(names);
        return this;
    }

    /** The seed is depth zero. UNION DISTINCT alone cannot stop a cycle with a changing depth. */
    public RoleTraversal maxDepth(int edges) {
        if (edges < 0) throw new IllegalArgumentException("Negative role depth");
        depth = edges;
        return this;
    }

    /**
     * Register one recursive CTE with columns origin, credential, member and depth.
     * For multiple actors, match both origin and credential when consuming member grants.
     */
    public JpaCteCriteria<Tuple> admit(String name, BiFunction<JpaCriteriaQuery<Tuple>, Path<?>, Predicate> eligible) {
        if (seeds == null || excluded == null || depth < 0) {
            throw new IllegalStateException("Specify seed kinds, excluded parent kinds and a depth bound");
        }
        var seed = cb.createTupleQuery();
        var token = seed.from(model.entity("SecurityToken").getJavaType());
        var kind = token.join("securityTokenClassificationID");
        // A distinct expression avoids assigning two aliases to the same Criteria path.
        var id = token.<UUID>get("id");
        seed.multiselect(id.alias("origin"), token.get("securityToken").alias("credential"),
                cb.coalesce(id, id).alias("member"), cb.literal(0).alias("depth"));
        seed.where(PredicateBuilder.on(cb, kind)
                .require(live.apply(seed, token))
                .require(live.apply(seed, kind))
                .in("name", seeds.toArray())
                .require(eligible.apply(seed, token)).build());

        return query.withRecursiveUnionDistinct(name, seed, previous -> {
            var step = cb.createTupleQuery();
            var prior = step.from(previous);
            var edge = step.from(model.entity("SecurityTokenXSecurityToken").getJavaType());
            var parent = edge.join("parentSecurityTokenID");
            var parentKind = parent.join("securityTokenClassificationID");
            var level = prior.<Integer>get("depth");
            step.multiselect(prior.get("origin").alias("origin"), prior.get("credential").alias("credential"),
                    parent.get("id").alias("member"), cb.sum(level, cb.literal(1)).alias("depth"));
            step.where(PredicateBuilder.on(cb, edge)
                    .eq("childSecurityTokenID.id", prior.get("member"))
                    .lt(level, cb.literal(depth))
                    .require(live.apply(step, edge))
                    .require(live.apply(step, parent))
                    .require(live.apply(step, parentKind))
                    .require(parentKind.get("name").in(excluded.toArray()).not())
                    .build());
            return step;
        });
    }
}
