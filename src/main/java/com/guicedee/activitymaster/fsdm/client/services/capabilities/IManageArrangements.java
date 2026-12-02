package com.guicedee.activitymaster.fsdm.client.services.capabilities;

import com.entityassist.services.querybuilders.IQueryBuilder;
import com.entityassist.RootEntity;
import com.google.common.base.Strings;
import com.guicedee.activitymaster.fsdm.client.services.*;
import com.guicedee.activitymaster.fsdm.client.services.builders.IQueryBuilderRelationships;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.IWarehouseRelationshipTable;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party.IInvolvedParty;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.resourceitem.IResourceItem;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.rules.IRulesType;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base.IWarehouseBaseTable;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.classifications.IClassification;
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

@SuppressWarnings("DuplicatedCode")
public interface IManageArrangements<J extends IWarehouseBaseTable<J, ?, ? extends Serializable>> {
    private String getArrangementsRelationshipTable() {
        String className = getClass().getCanonicalName() + "XArrangement";
        return className;
    }

    private Class<? extends IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?>>
            getArrangementRelationshipClass() {
        String joinTableName = getArrangementsRelationshipTable();
        try {
            //noinspection unchecked
            return (Class<? extends IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?>>)
                    Class.forName(joinTableName);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Cannot find arrangement linked class - " + joinTableName, e);
        }
    }

    void configureArrangementAddable(
            IWarehouseRelationshipTable linkTable,
            J primary,
            IArrangement<?, ?> secondary,
            IClassification<?, ?> classificationValue,
            String value,
            ISystems<?, ?> system);

    /// /@Transactional()
    // =============================================================================================
    // Stateless (Mutiny.StatelessSession) twins of the core relationship methods. Reads verbatim;
    // writes use session.insert + system.getEnterprise() + the stateless default-security path. The
    // IArrangementsService pass-throughs below are not twinned (the service has no stateless overloads).
    // =============================================================================================

    @SuppressWarnings("unchecked")
    default Uni<IRelationshipValue<J, IArrangement<?, ?>, ?>> findArrangement(
            Mutiny.StatelessSession session,
            String classification,
            String searchValue,
            ISystems<?, ?> system,
            boolean first,
            boolean latest,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?> relationshipTable =
                get(getArrangementRelationshipClass());
        IQueryBuilderRelationships<?, ?, J, IArrangement<?, ?>, java.util.UUID> q = relationshipTable
                .builder(session)
                .findLink((J) this, null, null)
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
                .failWith(() -> new NoSuchElementException("Arrangement not found"))
                .map(item -> (IRelationshipValue<J, IArrangement<?, ?>, ?>) item);
    }

    @SuppressWarnings("unchecked")
    default Uni<List<IRelationshipValue<J, IArrangement<?, ?>, ?>>> findArrangementsAll(
            Mutiny.StatelessSession session,
            String classification,
            String searchValue,
            ISystems<?, ?> system,
            boolean latest,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?> relationshipTable =
                get(getArrangementRelationshipClass());
        IQueryBuilderRelationships<?, ?, J, IArrangement<?, ?>, java.util.UUID> q = relationshipTable
                .builder(session)
                .findLink((J) this, null, null)
                .inActiveRange()
                .withClassification(classification, system)
                .withValue(searchValue)
                .inDateRange()
                .withEnterprise(system.getEnterprise())
                .canRead(system, identityToken);
        if (latest) {
            q.orderBy(q.getAttribute("effectiveFromDate"));
        }
        return q.getAll().map(list -> (List<IRelationshipValue<J, IArrangement<?, ?>, ?>>) list);
    }

    default Uni<Long> numberOfArrangements(
            Mutiny.StatelessSession session,
            String classificationValue,
            String value,
            ISystems<?, ?> system,
            UUID... identityToken) {
        return arrangementsQuery(session, classificationValue, value, system, identityToken).getCount();
    }

    @SuppressWarnings("unchecked")
    private IQueryBuilder<?, ?, ?> arrangementsQuery(
            Mutiny.StatelessSession session,
            String classificationValue,
            String value,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?> relationshipTable =
                get(getArrangementRelationshipClass());
        final String finalClassificationValue = classificationValue == null
                ? DefaultClassifications.NoClassification.classificationValue()
                : classificationValue;
        return relationshipTable
                .builder(session)
                .findLink((J) this, null, value)
                .withClassification(finalClassificationValue, system)
                .inActiveRange()
                .inDateRange()
                .canRead(system, identityToken);
    }

    default Uni<Boolean> hasArrangements(
            Mutiny.StatelessSession session,
            String arrangementTypeName,
            String searchValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        return arrangementsQuery(session, arrangementTypeName, searchValue, system, identityToken).exists();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    default Uni<IRelationshipValue<J, IArrangement<?, ?>, ?>> addArrangement(
            Mutiny.StatelessSession session,
            IArrangement<?, ?> arrangement,
            String classificationName,
            String value,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?> tableForClassification =
                get(getArrangementRelationshipClass());
        IClassificationService<?> classificationService = get(IClassificationService.class);
        final var enterprise = system.getEnterprise();
        IActiveFlagService<?> activeFlagSvc = get(IActiveFlagService.class);
        ISecurityTokenService<?> sts = get(ISecurityTokenService.class);
        return classificationService
                .find(session, classificationName, system, identityToken)
                .chain(classification -> activeFlagSvc
                        .getActiveFlag(session, enterprise, identityToken)
                        .chain(activeFlag -> {
                            tableForClassification.setEnterpriseID(enterprise);
                            tableForClassification.setValue(Strings.nullToEmpty(value));
                            tableForClassification.setSystemID(system);
                            tableForClassification.setOriginalSourceSystemID(system.getId());
                            tableForClassification.setEffectiveFromDate(convertToUTCDateTime(RootEntity.getNow()));
                            tableForClassification.setEffectiveToDate(EndOfTime.atOffset(java.time.ZoneOffset.UTC));
                            tableForClassification.setActiveFlagID(activeFlag);
                            tableForClassification.setClassificationID(classification);
                            configureArrangementAddable(
                                    tableForClassification, (J) this, arrangement, classification, value, system);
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
                                            .recoverWithItem(0L))
                                    .replaceWith((IRelationshipValue<J, IArrangement<?, ?>, ?>) tableForClassification);
                        }));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    default Uni<IRelationshipValue<J, IArrangement<?, ?>, ?>> addOrReuseArrangement(
            Mutiny.StatelessSession session,
            String classificationValue,
            IArrangement<?, ?> arrangementType,
            String searchValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?> tableForClassification =
                get(getArrangementRelationshipClass());
        return tableForClassification
                .builder(session)
                .findLink((J) this, null, null)
                .withValue(searchValue)
                .inActiveRange()
                .inDateRange()
                .withClassification(classificationValue, system)
                .get()
                .onFailure(NoResultException.class)
                .recoverWithUni(() -> (Uni) addArrangement(
                        session, arrangementType, classificationValue, searchValue, system, identityToken))
                .chain(result -> Uni.createFrom().item((IRelationshipValue<J, IArrangement<?, ?>, ?>) result));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    default Uni<IRelationshipValue<J, IArrangement<?, ?>, ?>> addOrUpdateArrangement(
            Mutiny.StatelessSession session,
            String classificationValue,
            IArrangement<?, ?> arrangementType,
            String searchValue,
            String storeValue,
            ISystems<?, ?> system,
            UUID... identityToken) {
        final IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?> tableForClassification =
                get(getArrangementRelationshipClass());
        IClassificationService<?> classificationService = get(IClassificationService.class);
        final var enterprise = system.getEnterprise();
        return classificationService
                .find(session, classificationValue, system, identityToken)
                .chain(classification -> tableForClassification
                        .builder(session)
                        .findLink((J) this, null, null)
                        .withValue(searchValue)
                        .inActiveRange()
                        .inDateRange()
                        .withClassification(classificationValue, system)
                        .get()
                        .onFailure(NoResultException.class)
                        .recoverWithUni(() -> (Uni) addArrangement(
                                session, arrangementType, classificationValue, storeValue, system, identityToken))
                        .chain(result -> {
                            IRelationshipValue<J, IArrangement<?, ?>, ?> existingRelation =
                                    (IRelationshipValue<J, IArrangement<?, ?>, ?>) result;
                            if (SCDLinkMaintenance.unchangedBySameSystem(
                                    existingRelation.getValue(),
                                    storeValue,
                                    ((com.guicedee.activitymaster.fsdm.client.services.capabilities.contains
                                                                    .IContainsRowRecordInformation<
                                                            ?>)
                                                    existingRelation)
                                            .getOriginalSourceSystemID(),
                                    system.getId())) {
                                return Uni.createFrom().item(existingRelation);
                            }
                            final IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?>
                                    existingTable =
                                            (IWarehouseRelationshipTable<
                                                            ?, ?, J, IArrangement<?, ?>, java.util.UUID, ?>)
                                                    result;
                            IActiveFlagService<?> flagService = get(IActiveFlagService.class);
                            ISecurityTokenService<?> sts = get(ISecurityTokenService.class);
                            return flagService
                                    .getArchivedFlag(session, enterprise, identityToken)
                                    .chain(archivedFlag -> SCDLinkMaintenance.retireActiveRow(
                                            session,
                                            existingTable,
                                            existingTable.getId(),
                                            archivedFlag,
                                            convertToUTCDateTime(RootEntity.getNow())))
                                    .chain(() -> {
                                        IWarehouseRelationshipTable<?, ?, J, IArrangement<?, ?>, java.util.UUID, ?>
                                                newTableForClassification = get(getArrangementRelationshipClass());
                                        newTableForClassification.setId(null);
                                        newTableForClassification.setClassificationID(
                                                existingTable.getClassificationID());
                                        newTableForClassification.setSystemID(system);
                                        newTableForClassification.setOriginalSourceSystemID(system.getId());
                                        newTableForClassification.setOriginalSourceSystemUniqueID(
                                                existingTable.getId());
                                        newTableForClassification.setWarehouseCreatedTimestamp(
                                                convertToUTCDateTime(RootEntity.getNow()));
                                        newTableForClassification.setWarehouseLastUpdatedTimestamp(
                                                convertToUTCDateTime(RootEntity.getNow()));
                                        newTableForClassification.setEffectiveFromDate(
                                                convertToUTCDateTime(RootEntity.getNow()));
                                        newTableForClassification.setEffectiveToDate(
                                                EndOfTime.atOffset(java.time.ZoneOffset.UTC));
                                        return flagService
                                                .getActiveFlag(session, enterprise, identityToken)
                                                .chain(activeFlag -> {
                                                    newTableForClassification.setActiveFlagID(activeFlag);
                                                    newTableForClassification.setValue(
                                                            storeValue == null ? "" : storeValue);
                                                    newTableForClassification.setEnterpriseID(enterprise);
                                                    configureArrangementAddable(
                                                            newTableForClassification,
                                                            existingTable.getPrimary(),
                                                            existingTable.getSecondary(),
                                                            classification,
                                                            storeValue,
                                                            system);
                                                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse
                                                                    .base.IWarehouseCoreTable
                                                            core = (com.guicedee.activitymaster.fsdm.client.services
                                                                            .builders.warehouse.base
                                                                            .IWarehouseCoreTable)
                                                                    newTableForClassification;
                                                    return SCDLinkMaintenance.insertReplacement(
                                                                    session, newTableForClassification)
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
                                                                    .recoverWithItem(0L))
                                                            .replaceWith((IRelationshipValue<J, IArrangement<?, ?>, ?>)
                                                                    newTableForClassification);
                                                });
                                    });
                        }));
    }

    // Convenience pass-throughs to ArrangementsService searches
    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByClassification(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    String classificationName,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByClassification(session, classificationName, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByClassification(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    String arrangementType,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>
                            withParent,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByClassification(
                session, arrangementType, withParent, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByClassificationGT(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    String arrangementType,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>
                            withParent,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByClassificationGT(
                session, arrangementType, withParent, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByClassificationGTE(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    String arrangementType,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>
                            withParent,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByClassificationGTE(
                session, arrangementType, withParent, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByClassificationLT(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    String arrangementType,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>
                            withParent,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByClassificationLT(
                session, arrangementType, withParent, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByClassificationLTE(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    String arrangementType,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>
                            withParent,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByClassificationLTE(
                session, arrangementType, withParent, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>>
            findArrangementByResourceItem(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.resourceitem.IResourceItem<?, ?>
                            resourceItem,
                    String classificationName,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementByResourceItem(
                session, resourceItem, classificationName, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>>
            findArrangementByInvolvedParty(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party.IInvolvedParty<?, ?>
                            involvedParty,
                    String classificationName,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementByInvolvedParty(
                session, involvedParty, classificationName, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByInvolvedParty(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party.IInvolvedParty<?, ?>
                            involvedParty,
                    String classificationName,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByInvolvedParty(
                session, involvedParty, classificationName, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByInvolvedParty(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party.IInvolvedParty<?, ?>
                            involvedParty,
                    String classificationName,
                    String value,
                    java.time.LocalDateTime startDate,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByInvolvedParty(
                session, involvedParty, classificationName, value, startDate, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByInvolvedParty(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party.IInvolvedParty<?, ?>
                            involvedParty,
                    String classificationName,
                    String value,
                    java.time.LocalDateTime startDate,
                    java.time.LocalDateTime endDate,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByInvolvedParty(
                session, involvedParty, classificationName, value, startDate, endDate, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements
                                            .IArrangement<
                                    ?, ?>>>
            findArrangementsByRulesType(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.rules.IRulesType<?, ?> ruleType,
                    String classificationName,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementsByRulesType(
                session, ruleType, classificationName, value, system, identityToken);
    }

    default io.smallrye.mutiny.Uni<
                    java.util.List<
                            com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.party.IInvolvedParty<
                                    ?, ?>>>
            findArrangementInvolvedParties(
                    org.hibernate.reactive.mutiny.Mutiny.StatelessSession session,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.arrangements.IArrangement<?, ?>
                            arrangement,
                    String classificationName,
                    String value,
                    com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.systems.ISystems<?, ?> system,
                    java.util.UUID... identityToken) {
        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService<?> arrangements =
                com.guicedee.client.IGuiceContext.get(
                        com.guicedee.activitymaster.fsdm.client.services.IArrangementsService.class);
        return arrangements.findArrangementInvolvedParties(
                session, arrangement, classificationName, value, system, identityToken);
    }
}
