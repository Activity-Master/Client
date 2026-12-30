package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.entityassist.querybuilder.builders.Mutation;
import com.entityassist.querybuilder.builders.PredicateBuilder;
import org.jspecify.annotations.NonNull;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Warehouse ownership, provenance and effective dates for mapped mutations.
 * Callers must authorize the operation and supply their own business timestamp.
 */
public record WarehouseMutation(@NonNull Mutation db, @NonNull UUID enterprise, @NonNull UUID system) {
    public enum Right { CREATE, READ, UPDATE, DELETE }

    /** Mutable input for one mapped warehouse insert. The end date is a domain decision. */
    public Map<String, Object> row(UUID id, UUID source, UUID flag, Instant at, OffsetDateTime until) {
        var utc = at.atOffset(ZoneOffset.UTC);
        var values = new LinkedHashMap<String, Object>();
        values.put("id", id);
        values.put("enterpriseID", enterprise);
        values.put("systemID", system);
        values.put("activeFlagID", flag);
        values.put("originalSourceSystemID", system);
        values.put("originalSourceSystemUniqueID", source);
        values.put("effectiveFromDate", utc);
        values.put("effectiveToDate", until);
        values.put("warehouseCreatedTimestamp", utc);
        values.put("warehouseLastUpdatedTimestamp", utc);
        values.put("warehouseFromDate", utc.toLocalDate());
        return values;
    }

    /** Set all four flags explicitly, including denied permissions. */
    public static Map<String, Object> grant(Map<String, Object> row, UUID base, UUID token, Set<Right> rights) {
        row.put("base", base);
        row.put("securityTokenID", token);
        row.put("createAllowed", rights.contains(Right.CREATE));
        row.put("updateAllowed", rights.contains(Right.UPDATE));
        row.put("deleteAllowed", rights.contains(Right.DELETE));
        row.put("readAllowed", rights.contains(Right.READ));
        return row;
    }

    private void scope(PredicateBuilder checks) {
        checks.eq("enterpriseID.id", enterprise).eq("systemID.id", system);
    }

    public Mutation.Update touch(String entity, Instant at) {
        return db.update(entity).where(this::scope).set("warehouseLastUpdatedTimestamp", at.atOffset(ZoneOffset.UTC));
    }

    public Mutation.Update end(String entity, Instant at) {
        return touch(entity, at).set("effectiveToDate", at.atOffset(ZoneOffset.UTC));
    }

    public Mutation.Delete delete(String entity) {
        return db.delete(entity).where(this::scope);
    }

    /** Copy a fact's provenance and end date. Supply the new fact's own business columns. */
    public Mutation.Copy copyFact(String entity, UUID previous, UUID id, OffsetDateTime at) {
        return stamp(db.copy(entity).value("id", id).where(this::scope).byId(previous)
                .value("effectiveFromDate", at), id, at);
    }

    /** Retain every prior token, read flag and original validity window. Never clone write permissions. */
    public Mutation.Copy copyReadGrants(String entity, UUID previous, UUID id, OffsetDateTime at) {
        var cb = db.cb();
        var copy = db.copy(entity + "SecurityToken").where(this::scope)
                .where(row -> row.eq("base.id", previous))
                .value("id", cb.function("gen_random_uuid", UUID.class))
                .value("base.id", id).keep("securityTokenID.id")
                .value("createAllowed", cb.literal(0)).value("updateAllowed", cb.literal(0))
                .value("deleteAllowed", cb.literal(0)).keep("readAllowed", "effectiveFromDate");
        return stamp(copy, id, at);
    }

    private Mutation.Copy stamp(Mutation.Copy copy, UUID id, OffsetDateTime at) {
        return copy.keep("enterpriseID.id", "systemID.id", "activeFlagID.id")
                .from("originalSourceSystemID", "systemID.id").value("originalSourceSystemUniqueID", id)
                .keep("effectiveToDate").value("warehouseCreatedTimestamp", at)
                .value("warehouseLastUpdatedTimestamp", at).value("warehouseFromDate", at.toLocalDate());
    }
}
