package ma.emsi.logsentinel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import ma.emsi.logsentinel.dao.LogDao;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.parser.ParserRegistry;
import ma.emsi.logsentinel.persistence.TransactionRunner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LogServiceTest {
    @Mock private LogDao logDao;
    @Mock private DetectionEngine detectionEngine;

    @TempDir Path tempDir;

    private final AtomicInteger transactionsStarted = new AtomicInteger();
    private LogService service;

    @BeforeEach
    void setup() {
        TransactionRunner transactions =
                new TransactionRunner() {
                    @Override
                    public <T> T inTransaction(java.util.function.Supplier<T> operation) {
                        transactionsStarted.incrementAndGet();
                        return operation.get();
                    }
                };
        service = new LogService(logDao, new ParserRegistry(), detectionEngine, transactions);
    }

    @Test
    void storesAndEvaluatesEachLogInChronologicalOrderInOneTransaction() throws IOException {
        Path file = tempDir.resolve("auth.log");
        Files.write(
                file,
                List.of(
                        "Dec  5 10:02:00 web01 sshd[2]: Failed password for root from 203.0.113.7 port 22 ssh2",
                        "",
                        "Dec  5 10:01:00 web01 sshd[1]: Failed password for root from 203.0.113.7 port 22 ssh2",
                        "Dec  5 10:03:00 web01 CRON[3]: session opened for user root"));
        SecurityEvent event = new SecurityEvent();
        when(detectionEngine.evaluate(any(SecurityLog.class)))
                .thenReturn(List.of())
                .thenReturn(List.of(event));

        LogService.ImportResult result = service.importFile(admin(), file, "ssh");

        assertEquals(2, result.logs().size());
        assertEquals(1, result.skippedLines());
        assertEquals(List.of(event), result.events());
        assertEquals(1, transactionsStarted.get());
        Instant first = result.logs().get(0).getOccurredAt();
        Instant second = result.logs().get(1).getOccurredAt();
        assertEquals(60, second.getEpochSecond() - first.getEpochSecond());
        InOrder order = inOrder(logDao, detectionEngine);
        order.verify(logDao).save(result.logs().get(0));
        order.verify(detectionEngine).evaluate(result.logs().get(0));
        order.verify(logDao).save(result.logs().get(1));
        order.verify(detectionEngine).evaluate(result.logs().get(1));
    }

    @Test
    void rejectsUnsupportedSource() {
        assertThrows(
                ValidationException.class,
                () -> service.importFile(admin(), tempDir.resolve("x.log"), "windows"));
    }

    @Test
    void refusesImportByAnalyst() {
        AppUser analyst = admin();
        analyst.getRole().setName(RoleName.ANALYST);

        assertThrows(
                ForbiddenException.class,
                () -> service.importFile(analyst, tempDir.resolve("x.log"), "ssh"));
        verify(logDao, never()).save(any());
    }

    private AppUser admin() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setUsername("admin");
        user.setActive(true);
        Role role = new Role();
        role.setId(1L);
        role.setName(RoleName.ADMIN);
        user.setRole(role);
        return user;
    }
}
