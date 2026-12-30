package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.guicedee.activitymaster.fsdm.client.services.ApplicableTokenQuery;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems;
import com.guicedee.activitymaster.fsdm.client.services.administration.ActivityMasterConfiguration;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base.IWarehouseBaseTable;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;
import java.util.Collection;
import java.util.UUID;

/**
 * Default query builder interface for Activity Master entities.
 * Extends SCD capabilities for standard warehouse tables.
 *
 * @param <J> The type of the query builder
 * @param <E> The type of the warehouse entity
 * @param <I> The type of the entity identifier (usually UUID)
 */
public interface IQueryBuilderDefault<
                J extends IQueryBuilderDefault<J, E, I>, E extends IWarehouseBaseTable<E, J, I>, I extends UUID>
        extends IQueryBuilderSCD<J, E, I> {

    /** Apply direct and inherited read grants before pagination when security is enabled. */
    J canRead(ISystems<?, ?> system, UUID... credentials);

    /** Require create or update permission through a direct or inherited grant when security is enabled. */
    J canWrite(ISystems<?, ?> system, UUID... credentials);

    /** Always restrict reads to the prepared actor, using the supplied visible flag IDs. */
    J canRead(ApplicableTokenQuery actor);

    /** Always restrict writes to the prepared actor, using the supplied visible flag IDs. */
    J canWrite(ApplicableTokenQuery actor);

    /** Compatibility filter for callers that already have readable IDs. Prefer the actor overloads. */
    @NotNull
    @SuppressWarnings("unchecked")
    default J canRead(Collection<UUID> readableEntityIds) {
        if (!ActivityMasterConfiguration.get().isSecurityEnabled()) {
            return (J) this;
        }
        if (readableEntityIds == null) {
            return (J) this;
        }
        if (readableEntityIds.isEmpty()) {
            // Deny-all: an all-zero sentinel id that cannot collide with a real (random) UUID.
            where("id", com.entityassist.enumerations.Operand.InList, java.util.List.of(new UUID(0L, 0L)));
            return (J) this;
        }
        where("id", com.entityassist.enumerations.Operand.InList, readableEntityIds);
        return (J) this;
    }
}
