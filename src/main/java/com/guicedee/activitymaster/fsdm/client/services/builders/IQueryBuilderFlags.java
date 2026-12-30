package com.guicedee.activitymaster.fsdm.client.services.builders;

import com.entityassist.enumerations.ActiveFlag;
import com.entityassist.enumerations.Operand;
import com.entityassist.enumerations.OrderByType;
import com.entityassist.querybuilder.PermissionCte;
import com.entityassist.querybuilder.Projection;
import com.guicedee.activitymaster.fsdm.client.services.IActiveFlagService;
import com.guicedee.activitymaster.fsdm.client.services.IEnterpriseService;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.activeflag.IActiveFlag;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.base.IWarehouseBaseTable;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.enterprise.IEnterprise;
import com.guicedee.client.IGuiceContext;
import io.smallrye.mutiny.Uni;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.SingularAttribute;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.hibernate.reactive.mutiny.Mutiny;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static com.entityassist.enumerations.Operand.*;

/**
 * Query builder interface for entities with active flags.
 * Provides methods for filtering based on active and visible ranges.
 *
 * @param <J> The type of the query builder
 * @param <E> The type of the warehouse entity
 * @param <I> The type of the entity identifier
 */
public interface IQueryBuilderFlags<
                J extends IQueryBuilderFlags<J, E, I>, E extends IWarehouseBaseTable<E, J, I>, I extends UUID>
        extends IQueryBuilderDefault<J, E, I> {

    /** Access eligibility for a flag itself. This is independent of the named visibility ranges. */
    static <T extends Comparable<? super T>> Predicate accessibleFlag(CriteriaBuilder cb, Path<?> flag,
            Expression<UUID> enterprise, Expression<T> statementTime) {
        return cb.and(cb.equal(flag.get("enterpriseID").get("id"), enterprise),
                cb.isTrue(flag.get("allowAccess")), IQueryBuilderSCD.effectiveAt(cb, flag, statementTime));
    }

    /** Shared flag keys for a single enterprise. The owning row still needs its own scope and date checks. */
    static <T extends Comparable<? super T>> PermissionCte<UUID> currentAccessFlags(Projection<?> p, String name,
            Expression<UUID> enterprise, Expression<T> statementTime) {
        return p.permissions(name, UUID.class, flags -> {
            var flag = flags.from(p.model().entity("ActiveFlag").getJavaType());
            flags.where(accessibleFlag(p.cb(), flag, enterprise, statementTime));
            return flag.get("id");
        });
    }

    /**
     * Converts a collection of strings to a SQL-safe comma-separated string for IN clauses.
     *
     * @param values The values to convert
     * @return The formatted SQL string
     */
    static String listToSqlString(Collection<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            sb.append("'").append(value.replace("'", "''")).append("',");
        }
        sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    /**
     * Converts a collection of strings to a SQL-safe string for PostgreSQL cross-table definitions.
     *
     * @param values The values to convert
     * @return The formatted SQL string
     */
    static String listToSqlPostgresCrossTableString(Collection<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            sb.append("").append(value.replace("'", "''")).append(" varchar,");
        }
        sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    /**
     * Builds a CASE WHEN string for SQL pivot operations.
     *
     * @param columnName      The name of the column to check
     * @param searchName      The value to search for
     * @param valueColumnName The name of the value column to return
     * @return The CASE statement string
     */
    static String buildCaseString(String columnName, String searchName, String valueColumnName) {
        return "\t\t\tCASE WHEN " + columnName + " = '" + searchName + "' THEN " + valueColumnName + " END AS \""
                + searchName + "\",";
    }

    /**
     * Builds an aggregate function string for SQL queries.
     *
     * @param aggregate       The aggregate function (e.g., MAX, SUM)
     * @param valueColumnName The column to aggregate
     * @return The aggregate expression string
     */
    static String buildAggregrateString(String aggregate, String valueColumnName) {
        return "" + aggregate + "(" + valueColumnName + ") AS \"" + valueColumnName + "\",";
    }

    /**
     * Converts a collection of values to an aggregate select string.
     *
     * @param aggregrate The aggregate function
     * @param values     The column values to aggregate
     * @return The formatted SELECT expressions
     */
    static String listToAggregateSelect(String aggregrate, Collection<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            sb.append(buildAggregrateString(aggregrate, value));
        }
        sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    /**
     * Converts a collection of values to a CASE statement select string for PostgreSQL.
     *
     * @param columnName      The column name
     * @param valueColumnName The value column name
     * @param values          The values to generate cases for
     * @return The formatted CASE expressions
     */
    static String listToCaseSqlPostgresCrossTableString(
            String columnName, String valueColumnName, Collection<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            sb.append(buildCaseString(columnName, value, valueColumnName));
        }
        sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    /**
     * Converts a collection of strings to a SQL-safe pivot column string.
     *
     * @param values The values to convert
     * @return The formatted pivot string
     */
    static String listToPivotString(Collection<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            sb.append("[").append(value.replace("'", "''")).append("],");
        }
        sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    /**
     * Filters the query to only include records within the active range.
     *
     * @return This builder
     */
    @jakarta.validation.constraints.NotNull
    default J inActiveRange() {
        return inFlagRange(ActiveFlag.getActiveRangeAndUp());
    }

    /**
     * Filters the query to only include records within the visible range.
     *
     * @return This builder
     */
    @jakarta.validation.constraints.NotNull
    default J inVisibleRange() {
        return inFlagRange(ActiveFlag.getVisibleRangeAndUp());
    }

    /** A warehouse row references a flag. A builder for the flag itself overrides this path. */
    default Path<?> flagForRange() {
        return getRoot().join("activeFlagID", JoinType.INNER);
    }

    @SuppressWarnings("unchecked")
    private J inFlagRange(Collection<ActiveFlag> range) {
        var names = range.stream().map(ActiveFlag::toString).toList();
        getFilters().add(flagForRange().get("name").in(names));
        return (J) this;
    }

    /**
     * Orders the results by effective from date descending (latest first).
     *
     * @return This builder
     */
    default J latestFirst() {
        orderBy(getAttribute("effectiveFromDate"), OrderByType.DESC);
        //noinspection unchecked
        return (J) this;
    }
}
