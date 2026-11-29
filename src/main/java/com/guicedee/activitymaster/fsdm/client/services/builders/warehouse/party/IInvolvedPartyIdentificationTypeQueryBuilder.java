package com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party;

import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderClassifications;
import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderDefault;
import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderEnterprise;
import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderFlags;

import java.util.UUID;

/**
 * Query builder for Involved Party Identification Types.
 *
 * @param <J> The type of the query builder
 * @param <E> The type of the identification type entity
 */
public interface IInvolvedPartyIdentificationTypeQueryBuilder<
                J extends IInvolvedPartyIdentificationTypeQueryBuilder<J, E>,
                E extends IInvolvedPartyIdentificationType<E, J>>
        extends IQueryBuilderDefault<J, E, UUID>,
                IQueryBuilderFlags<J, E, UUID>,
                IQueryBuilderEnterprise<J, E, UUID>,
                IQueryBuilderClassifications<J, E, UUID> {}
