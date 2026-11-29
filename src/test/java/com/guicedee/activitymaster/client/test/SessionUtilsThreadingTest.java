package com.guicedee.activitymaster.client.test;

import com.guicedee.activitymaster.fsdm.client.services.SessionUtils;
import io.smallrye.mutiny.Uni;
import io.vertx.core.Context;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.spi.context.storage.ContextLocal;
import org.hibernate.reactive.mutiny.Mutiny;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class SessionUtilsThreadingTest {
    private static final ContextLocal<String> CONTEXT_MARKER = ContextLocal.registerLocal(String.class);
    private Vertx vertx;
    private Mutiny.SessionFactory factory;
    private final AtomicInteger closed = new AtomicInteger();

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        vertx = Vertx.vertx();
        Mutiny.StatelessSession session = (Mutiny.StatelessSession) Proxy.newProxyInstance(
                Mutiny.StatelessSession.class.getClassLoader(),
                new Class<?>[] {Mutiny.StatelessSession.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "withTransaction" -> {
                        assertEventLoopAndContext();
                        yield ((Function<Object, Uni<?>>) args[0]).apply(null);
                    }
                    case "close" ->
                        Uni.createFrom().item(() -> {
                            assertEventLoopAndContext();
                            closed.incrementAndGet();
                            return null;
                        });
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        factory = (Mutiny.SessionFactory) Proxy.newProxyInstance(
                Mutiny.SessionFactory.class.getClassLoader(),
                new Class<?>[] {Mutiny.SessionFactory.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "openStatelessSession" ->
                        Uni.createFrom().item(() -> {
                            assertEventLoopAndContext();
                            return session;
                        });
                    case "withStatelessSession" ->
                        Uni.createFrom().deferred(() -> {
                            assertEventLoopAndContext();
                            return ((Function<Mutiny.StatelessSession, Uni<?>>) args[0]).apply(session);
                        });
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @AfterEach
    void tearDown() throws Exception {
        vertx.close().toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
    }

    @Test
    void workerInvocationRunsTransactionOnItsEventLoopAndClosesSession() throws Exception {
        assertEquals(
                "ok",
                invoke(
                        true,
                        () -> SessionUtils.withStatelessSessionTx(factory, session -> {
                            assertEventLoopAndContext();
                            return Uni.createFrom().item("ok");
                        })));
        assertEquals(1, closed.get());
    }

    @Test
    void transactionFailureStillClosesAndReachesWorkerCaller() {
        IllegalStateException failure = new IllegalStateException("work failed");
        ExecutionException thrown = assertThrows(
                ExecutionException.class,
                () -> invoke(
                        true,
                        () -> SessionUtils.withStatelessSessionTx(
                                factory, session -> Uni.createFrom().failure(failure))));
        assertSame(failure, thrown.getCause());
        assertEquals(1, closed.get());
    }

    @Test
    void existingEventLoopInvocationPreservesContext() throws Exception {
        assertEquals(
                "ok",
                invoke(
                        false,
                        () -> SessionUtils.withStatelessSessionTx(
                                factory, session -> Uni.createFrom().item("ok"))));
        assertEquals(1, closed.get());
    }

    @Test
    void workerReadOnlyInvocationAlsoRunsOnEventLoop() throws Exception {
        assertEquals(
                "read",
                invoke(
                        true,
                        () -> SessionUtils.withSessionReadOnly(
                                factory, session -> Uni.createFrom().item("read"))));
    }

    private String invoke(boolean worker, Supplier<Uni<String>> work) throws Exception {
        Promise<String> result = Promise.promise();
        vertx.runOnContext(ignored -> {
            Vertx.currentContext().putLocal(CONTEXT_MARKER, "preserved");
            if (worker) {
                vertx.executeBlocking(
                                () -> {
                                    assertFalse(Context.isOnEventLoopThread());
                                    assertTrue(Vertx.currentContext().isEventLoopContext());
                                    return work.get().await().atMost(Duration.ofSeconds(5));
                                },
                                false)
                        .onComplete(result);
            } else {
                work.get().subscribe().with(result::complete, result::fail);
            }
        });
        return result.future().toCompletionStage().toCompletableFuture().get(10, TimeUnit.SECONDS);
    }

    private static void assertEventLoopAndContext() {
        assertTrue(Context.isOnEventLoopThread(), "Hibernate Reactive requires the actual event-loop thread");
        assertEquals("preserved", Vertx.currentContext().getLocal(CONTEXT_MARKER));
    }
}
