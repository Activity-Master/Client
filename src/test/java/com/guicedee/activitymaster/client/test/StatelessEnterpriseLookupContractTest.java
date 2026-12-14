package com.guicedee.activitymaster.client.test;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Provider;
import com.guicedee.activitymaster.fsdm.client.services.IActivityMasterService;
import com.guicedee.activitymaster.fsdm.client.services.IEnterpriseService;
import com.guicedee.activitymaster.fsdm.client.services.builders.warehouse.enterprise.IEnterprise;
import com.guicedee.client.IGuiceContext;
import io.smallrye.mutiny.Uni;
import org.hibernate.reactive.mutiny.Mutiny;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StatelessEnterpriseLookupContractTest {
    @Test
    void distinctlyRejectsMissingServiceAndMissingReactiveResult() {
        var noService = withEnterpriseProvider(
                () -> null,
                () -> assertThrows(
                        IllegalStateException.class,
                        () -> IActivityMasterService.getIEnterprise(inertSession(), "offline-missing-service")));
        assertEquals("ActivityMaster stateless enterprise service unavailable", noService.getMessage());
        assertEquals("requireStatelessEnterpriseService", noService.getStackTrace()[0].getMethodName());

        var noLookup = withEnterpriseProvider(
                () -> serviceReturning(null),
                () -> assertThrows(
                        IllegalStateException.class,
                        () -> IActivityMasterService.getIEnterprise(inertSession(), "offline-null-lookup")));
        assertEquals("ActivityMaster stateless enterprise lookup unavailable", noLookup.getMessage());
        assertEquals("requireStatelessEnterpriseLookup", noLookup.getStackTrace()[0].getMethodName());
    }

    @Test
    void preservesEnterpriseAndAnAdmittedEmptyResult() {
        UUID id = UUID.randomUUID();
        String foundKey = "offline-enterprise-" + id;
        var enterprise = proxy(IEnterprise.class, (self, method, args) -> {
            if ("getId".equals(method.getName())) return id;
            throw new AssertionError("Unexpected enterprise call");
        });
        try {
            var found = withEnterpriseProvider(
                    () -> serviceReturning(Uni.createFrom().item(enterprise)),
                    () -> IActivityMasterService.getIEnterprise(inertSession(), foundKey)
                            .await()
                            .atMost(Duration.ofSeconds(2)));
            assertSame(enterprise, found);
            var empty = withEnterpriseProvider(
                    () -> serviceReturning(Uni.createFrom().nullItem()),
                    () -> IActivityMasterService.getIEnterprise(inertSession(), "offline-empty-result")
                            .await()
                            .atMost(Duration.ofSeconds(2)));
            assertNull(empty);
        } finally {
            IActivityMasterService.ENTERPRISE_CACHE.remove(foundKey);
        }
    }

    private static IEnterpriseService<?> serviceReturning(Uni<?> lookup) {
        return proxy(IEnterpriseService.class, (self, method, args) -> {
            if ("getEnterprise".equals(method.getName())) return lookup;
            throw new AssertionError("Unexpected enterprise service call");
        });
    }

    private static Mutiny.StatelessSession inertSession() {
        return proxy(Mutiny.StatelessSession.class, (self, method, args) -> {
            throw new AssertionError("This control must not access a database");
        });
    }

    private static <T> T withEnterpriseProvider(
            Provider<IEnterpriseService<?>> provider, java.util.function.Supplier<T> body) {
        synchronized (IGuiceContext.contexts) {
            var injector = Guice.createInjector(new AbstractModule() {
                @Override
                protected void configure() {
                    bind(IEnterpriseService.class).toProvider(provider::get);
                }
            });
            var temporary = proxy(IGuiceContext.class, (self, method, args) -> switch (method.getName()) {
                case "inject", "injectorForLookup" -> injector;
                case "existingInjector" -> Optional.empty();
                default -> throw new AssertionError("This control must not start a global Guice context");
            });
            var prior = IGuiceContext.contexts.put("default", temporary);
            try {
                return body.get();
            } finally {
                if (prior == null) IGuiceContext.contexts.remove("default", temporary);
                else IGuiceContext.contexts.replace("default", temporary, prior);
            }
        }
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        Object instance = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> "InertEnterpriseContractFixture";
                    case "hashCode" -> System.identityHashCode(self);
                    case "equals" -> self == args[0];
                    default -> throw new AssertionError("Unexpected Object method");
                };
            }
            return handler.invoke(self, method, args);
        });
        return type.cast(instance);
    }
}
