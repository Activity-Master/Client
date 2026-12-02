package com.guicedee.activitymaster.fsdm.client.services.capabilities;

import com.entityassist.services.querybuilders.IQueryBuilder;
import com.google.common.base.Strings;
import com.guicedee.activitymaster.fsdm.client.services.*;
import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderRelationships;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.IWarehouseRelationshipTable;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base.IWarehouseBaseTable;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.classifications.IClassification;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party.IInvolvedPartyType;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems;
import com.guicedee.activitymaster.fsdm.client.services.classifications.DefaultClassifications;
import io.smallrye.mutiny.Uni;
import org.hibernate.reactive.mutiny.Mutiny;

import java.io.Serializable;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import jakarta.persistence.NoResultException;

import static com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderSCD.EndOfTime;
import static com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderSCD.convertToUTCDateTime;
import static com.guicedee.client.IGuiceContext.*;

@SuppressWarnings({"DuplicatedCode", "unused"})
public interface IManagePartyTypes<J extends IWarehouseBaseTable<J, ?, ? extends Serializable>> {
    private String getInvolvedPartyTypesRelationshipTable() {
        return getClass().getCanonicalName() + "XInvolvedPartyType";
    }

    private Class<? extends IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?>>
            getInvolvedPartyTypeRelationshipClass() {
        String joinTableName = getInvolvedPartyTypesRelationshipTable();
        try {
            //noinspection unchecked
            return (Class<? extends IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?>>)
                    Class.forName(joinTableName);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Cannot find involvedPartyType linked class - " + joinTableName, e);
        }
    }

    /**
     * Configures an involved party type.
     *
     * This method is non-reactive as it simply sets properties on the linkTable and doesn't perform any actions.
     * It doesn't need to return a Uni as it's a synchronous operation.
     */
    @SuppressWarnings("rawtypes")
    void configureInvolvedPartyTypeAddable(
            IWarehouseRelationshipTable linkTable,
            J primary,
            IInvolvedPartyType<?, ?> secondary,
            IClassification<?, ?> classificationValue,
            String value,
            ISystems<?, ?> system);

    // ---- Stateless find-or-insert (Uni<Void>): scalar getCount existence gate + session.insert + stateless default
    // security ----

    /** String-name stateless variant — resolves the secondary type via the stateless party finder, then delegates. */
    default Uni<Void> addOrReuseInvolvedPartyType(
            Mutiny.StatelessSession session,
            String classificationValue,
            String involvedPartyType,
            String searchValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IInvolvedPartyService<?> service = get(IInvolvedPartyService.class);
        return service.findType(session, involvedPartyType, system, identityToken)
                .chain(secondary -> addOrReuseInvolvedPartyType(
                        session, classificationValue, secondary, searchValue, system, identityToken));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    default Uni<Void> addOrReuseInvolvedPartyType(
            Mutiny.StatelessSession session,
            String classificationValue,
            IInvolvedPartyType<?, ?> secondary,
            String searchValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> tableForClassification =
                get(getInvolvedPartyTypeRelationshipClass());
        IClassificationService<?> classificationService = get(IClassificationService.class);
        final com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.enterprise.IEnterprise<?, ?>
                enterprise = system.getEnterprise();
        return tableForClassification
                .builder(session)
                .findLink((J) this, secondary, null)
                .withValue(searchValue)
                .inActiveRange()
                .inDateRange()
                .withClassification(classificationValue, system)
                .exists()
                .chain(exists -> {
                    if (exists) {
                        return Uni.createFrom().voidItem();
                    }
                    return classificationService
                            .find(session, classificationValue, system, identityToken)
                            .chain(classification -> {
                                IActiveFlagService<?> activeFlagSvc = get(IActiveFlagService.class);
                                return activeFlagSvc
                                        .getActiveFlag(session, enterprise, identityToken)
                                        .chain(activeFlag -> {
                                            tableForClassification.setValue(Strings.nullToEmpty(searchValue));
                                            tableForClassification.setSystemID(system);
                                            tableForClassification.setOriginalSourceSystemID(system.getId());
                                            tableForClassification.setEffectiveFromDate(
                                                    convertToUTCDateTime(com.entityassist.RootEntity.getNow()));
                                            tableForClassification.setEffectiveToDate(
                                                    EndOfTime.atOffset(java.time.ZoneOffset.UTC));
                                            tableForClassification.setActiveFlagID(activeFlag);
                                            tableForClassification.setClassificationID(classification);
                                            tableForClassification.setEnterpriseID(enterprise);
                                            configureInvolvedPartyTypeAddable(
                                                    tableForClassification,
                                                    (J) this,
                                                    secondary,
                                                    classification,
                                                    searchValue,
                                                    system);
                                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base
                                                            .IWarehouseCoreTable
                                                    core = (com.guicedee.activitymaster.fsdm.client.services.builders
                                                                    .warehouse.base.IWarehouseCoreTable)
                                                            tableForClassification;
                                            ISecurityTokenService<?> sts = get(ISecurityTokenService.class);
                                            if (tableForClassification.getId() == null) {
                                                tableForClassification.setId(java.util.UUID.randomUUID());
                                            }
                                            return session.insert(tableForClassification)
                                                    .chain(() -> sts.resolveDefaultGroupFolderTokens(
                                                                    session, system, identityToken)
                                                            .chain(tokens -> core.createDefaultSecurity(
                                                                    session,
                                                                    system,
                                                                    enterprise,
                                                                    activeFlag,
                                                                    tokens,
                                                                    identityToken))
                                                            .onFailure()
                                                            .recoverWithItem(0L)
                                                            .replaceWithVoid());
                                        });
                            });
                });
    }

    // ---- Stateless add (always-insert) + add-or-update party-type link ----

    /** Stateless add involved-party type (String name with classification) — resolves the secondary via the stateless party finder. */
    default Uni<IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>> addInvolvedPartyType(
            Mutiny.StatelessSession session,
            String involvedPartyType,
            String classificationName,
            String value,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IInvolvedPartyService<?> partyService = get(IInvolvedPartyService.class);
        return partyService
                .findType(session, involvedPartyType, system, identityToken)
                .chain(type -> addInvolvedPartyType(session, type, classificationName, value, system, identityToken));
    }

    /** Stateless add involved-party type (resolved secondary) — always inserts via session.insert + stateless default security. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    default Uni<IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>> addInvolvedPartyType(
            Mutiny.StatelessSession session,
            IInvolvedPartyType<?, ?> involvedPartyType,
            String classificationName,
            String value,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> tableForClassification =
                get(getInvolvedPartyTypeRelationshipClass());
        IClassificationService<?> classificationService = get(IClassificationService.class);
        final com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.enterprise.IEnterprise<?, ?>
                enterprise = system.getEnterprise();
        IActiveFlagService<?> activeFlagSvc = get(IActiveFlagService.class);
        ISecurityTokenService<?> sts = get(ISecurityTokenService.class);
        return classificationService
                .find(session, classificationName, system, identityToken)
                .chain(classification -> activeFlagSvc
                        .getActiveFlag(session, enterprise, identityToken)
                        .chain(activeFlag -> {
                            tableForClassification.setValue(Strings.nullToEmpty(value));
                            tableForClassification.setSystemID(system);
                            tableForClassification.setOriginalSourceSystemID(system.getId());
                            tableForClassification.setEffectiveFromDate(
                                    convertToUTCDateTime(com.entityassist.RootEntity.getNow()));
                            tableForClassification.setEffectiveToDate(EndOfTime.atOffset(java.time.ZoneOffset.UTC));
                            tableForClassification.setActiveFlagID(activeFlag);
                            tableForClassification.setClassificationID(classification);
                            tableForClassification.setEnterpriseID(enterprise);
                            configureInvolvedPartyTypeAddable(
                                    tableForClassification, (J) this, involvedPartyType, classification, value, system);
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base.IWarehouseCoreTable
                                    core = (com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base
                                                    .IWarehouseCoreTable)
                                            tableForClassification;
                            if (tableForClassification.getId() == null) {
                                tableForClassification.setId(java.util.UUID.randomUUID());
                            }
                            return session.insert(tableForClassification)
                                    .chain(() -> sts.resolveDefaultGroupFolderTokens(session, system, identityToken)
                                            .chain(tokens -> core.createDefaultSecurity(
                                                    session, system, enterprise, activeFlag, tokens, identityToken))
                                            .onFailure()
                                            .recoverWithItem(0L)
                                            .replaceWithVoid())
                                    .replaceWith((IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>)
                                            tableForClassification);
                        }));
    }

    /** String-name stateless add-or-update — resolves the secondary type via the stateless party finder, then delegates. */
    default Uni<Void> addOrUpdateInvolvedPartyType(
            Mutiny.StatelessSession session,
            String classificationValue,
            String involvedPartyType,
            String searchValue,
            String storeValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IInvolvedPartyService<?> partyService = get(IInvolvedPartyService.class);
        return partyService
                .findType(session, involvedPartyType, system, identityToken)
                .chain(secondary -> addOrUpdateInvolvedPartyType(
                        session, classificationValue, secondary, searchValue, storeValue, system, identityToken));
    }

    /** Stateless add-or-update party type (SCD retire + reinsert on value change). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    default Uni<Void> addOrUpdateInvolvedPartyType(
            Mutiny.StatelessSession session,
            String classificationValue,
            IInvolvedPartyType<?, ?> secondary,
            String searchValue,
            String storeValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> tableForClassification =
                get(getInvolvedPartyTypeRelationshipClass());
        IClassificationService<?> classificationService = get(IClassificationService.class);
        final com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.enterprise.IEnterprise<?, ?>
                enterprise = system.getEnterprise();
        ISecurityTokenService<?> sts = get(ISecurityTokenService.class);
        IActiveFlagService<?> flagService = get(IActiveFlagService.class);
        return classificationService
                .find(session, classificationValue, system, identityToken)
                .chain(classification -> tableForClassification
                        .builder(session)
                        .findLink((J) this, secondary, null)
                        .withValue(searchValue)
                        .inActiveRange()
                        .inDateRange()
                        .withClassification(classificationValue, system)
                        .get()
                        .map(r -> (Object) r)
                        .onFailure(NoResultException.class)
                        .recoverWithItem((Object) null)
                        .chain(existingObj -> {
                            IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> existing =
                                    (IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?>)
                                            existingObj;
                            if (existing != null
                                    && SCDLinkMaintenance.unchangedBySameSystem(
                                            existing.getValue(),
                                            storeValue,
                                            existing.getOriginalSourceSystemID(),
                                            system.getId())) {
                                return Uni.createFrom().voidItem();
                            }
                            Uni<Void> retire = (existing == null)
                                    ? Uni.createFrom().voidItem()
                                    : flagService
                                            .getArchivedFlag(session, enterprise, identityToken)
                                            .chain(archivedFlag -> {
                                                existing.setActiveFlagID(archivedFlag);
                                                existing.setEffectiveToDate(
                                                        convertToUTCDateTime(com.entityassist.RootEntity.getNow()));
                                                return session.update(existing).replaceWithVoid();
                                            });
                            return retire.chain(() -> flagService
                                    .getActiveFlag(session, enterprise, identityToken)
                                    .chain(activeFlag -> {
                                        tableForClassification.setId(java.util.UUID.randomUUID());
                                        tableForClassification.setValue(storeValue == null ? "" : storeValue);
                                        tableForClassification.setSystemID(system);
                                        tableForClassification.setOriginalSourceSystemID(system.getId());
                                        tableForClassification.setEffectiveFromDate(
                                                convertToUTCDateTime(com.entityassist.RootEntity.getNow()));
                                        tableForClassification.setEffectiveToDate(
                                                EndOfTime.atOffset(java.time.ZoneOffset.UTC));
                                        tableForClassification.setActiveFlagID(activeFlag);
                                        tableForClassification.setClassificationID(classification);
                                        tableForClassification.setEnterpriseID(enterprise);
                                        configureInvolvedPartyTypeAddable(
                                                tableForClassification,
                                                (J) this,
                                                secondary,
                                                classification,
                                                storeValue,
                                                system);
                                        com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base
                                                        .IWarehouseCoreTable
                                                core = (com.guicedee.activitymaster.fsdm.client.services.builders
                                                                .warehouse.base.IWarehouseCoreTable)
                                                        tableForClassification;
                                        return session.insert(tableForClassification)
                                                .chain(() -> sts.resolveDefaultGroupFolderTokens(
                                                                session, system, identityToken)
                                                        .chain(tokens -> core.createDefaultSecurity(
                                                                session,
                                                                system,
                                                                enterprise,
                                                                activeFlag,
                                                                tokens,
                                                                identityToken))
                                                        .onFailure()
                                                        .recoverWithItem(0L)
                                                        .replaceWithVoid());
                                    }));
                        }));
    }

    // ---- Stateless relationship-read twins (verbatim; secondary resolved via the stateless party finder) ----

    @SuppressWarnings("unchecked")
    default Uni<IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>> findInvolvedPartyType(
            Mutiny.StatelessSession session,
            String classification,
            String ipType,
            String searchValue,
            ISystems<?, ?> system,
            boolean first,
            boolean latest,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> relationshipTable =
                get(getInvolvedPartyTypeRelationshipClass());
        IInvolvedPartyService<?> partyService = get(IInvolvedPartyService.class);
        return partyService.findType(session, ipType, system, identityToken).chain(type -> {
            IQueryBuilderRelationships<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID> q = relationshipTable
                    .builder(session)
                    .findLink((J) this, type, null)
                    .inActiveRange()
                    .withClassification(classification, system)
                    .withValue(searchValue)
                    .inDateRange()
                    .withEnterprise(system.getEnterprise())
                    .canRead(system, identityToken);
            if (first) {
                q.setMaxResults(1);
            }
            if (latest) {
                q.orderBy(q.getAttribute("effectiveFromDate"));
            }
            return q.get()
                    .onItem()
                    .ifNull()
                    .failWith(() -> new NoSuchElementException("Involved party type not found"))
                    .map(item -> (IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>) item);
        });
    }

    @SuppressWarnings("unchecked")
    default Uni<List<IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>>> findInvolvedPartyTypesAll(
            Mutiny.StatelessSession session,
            String classification,
            String ipType,
            String searchValue,
            ISystems<?, ?> system,
            boolean latest,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> relationshipTable =
                get(getInvolvedPartyTypeRelationshipClass());
        IInvolvedPartyService<?> partyService = get(IInvolvedPartyService.class);
        return partyService.findType(session, ipType, system, identityToken).chain(type -> {
            IQueryBuilderRelationships<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID> q = relationshipTable
                    .builder(session)
                    .findLink((J) this, type, null)
                    .inActiveRange()
                    .withClassification(classification, system)
                    .withValue(searchValue)
                    .inDateRange()
                    .withEnterprise(system.getEnterprise())
                    .canRead(system, identityToken);
            if (latest) {
                q.orderBy(q.getAttribute("effectiveFromDate"));
            }
            return q.getAll().map(list -> (List<IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>>) list);
        });
    }

    /** Active links for a type, regardless of their selected value. */
    @SuppressWarnings("unchecked")
    default Uni<List<IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>>> findInvolvedPartyTypesByType(
            Mutiny.StatelessSession session,
            String classification,
            String ipType,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> table =
                get(getInvolvedPartyTypeRelationshipClass());
        IInvolvedPartyService<?> service = get(IInvolvedPartyService.class);
        return service.findType(session, ipType, system, identityToken)
                .chain(type -> table.builder(session)
                        .findLink((J) this, type, null)
                        .withClassification(classification, system)
                        .inActiveRange()
                        .inDateRange()
                        .withEnterprise(system.getEnterprise())
                        .canRead(system, identityToken)
                        .getAll()
                        .map(rows -> (List<IRelationshipValue<J, IInvolvedPartyType<?, ?>, ?>>) rows));
    }

    default Uni<Long> numberOfInvolvedPartyTypes(
            Mutiny.StatelessSession session,
            String classificationValue,
            String ipType,
            String value,
            ISystems<?, ?> system,
            UUID... identityToken) {
        return involvedPartyTypesQuery(session, classificationValue, ipType, value, system, identityToken)
                .chain(IQueryBuilder::getCount);
    }

    @SuppressWarnings("unchecked")
    private Uni<IQueryBuilder<?, ?, ?>> involvedPartyTypesQuery(
            Mutiny.StatelessSession session,
            String classificationValue,
            String ipType,
            String value,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IInvolvedPartyType<?, ?>, java.util.UUID, ?> relationshipTable =
                get(getInvolvedPartyTypeRelationshipClass());
        IInvolvedPartyService<?> partyService = get(IInvolvedPartyService.class);
        final String finalClassificationValue = classificationValue == null
                ? DefaultClassifications.NoClassification.classificationValue()
                : classificationValue;
        return partyService
                .findType(session, ipType, system, identityToken)
                .map(type -> relationshipTable
                        .builder(session)
                        .findLink((J) this, type, null)
                        .withValue(value)
                        .withClassification(finalClassificationValue, system)
                        .inActiveRange()
                        .inDateRange()
                        .canRead(system, identityToken));
    }

    default Uni<Boolean> hasInvolvedPartyTypes(
            Mutiny.StatelessSession session,
            String classificationName,
            String ipType,
            String searchValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        return involvedPartyTypesQuery(session, classificationName, ipType, searchValue, system, identityToken)
                .chain(IQueryBuilder::exists);
    }
}
