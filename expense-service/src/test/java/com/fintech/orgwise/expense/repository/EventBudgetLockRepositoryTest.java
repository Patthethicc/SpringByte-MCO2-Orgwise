package com.fintech.orgwise.expense.repository;

import com.fintech.orgwise.expense.client.*;
import com.fintech.orgwise.expense.client.dto.*;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.exception.*;
import com.fintech.orgwise.expense.repository.*;
import com.fintech.orgwise.expense.security.*;
import com.fintech.orgwise.expense.service.*;
import com.fintech.orgwise.expense.support.Fixtures;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.util.*;
import static com.fintech.orgwise.expense.support.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
class EventBudgetLockRepositoryTest {
    @org.springframework.beans.factory.annotation.Autowired EventBudgetLockRepository locks;
    @org.springframework.beans.factory.annotation.Autowired RetiredTransferRepository retired;

    @ParameterizedTest(name = "lockByEventId finds row {0} only")
    @ValueSource(longs = {1, 2, 3})
    void lockByEventId(long id) {
        locks.saveAndFlush(new EventBudgetLock(id));
        assertEquals(id, locks.lockByEventId(id).orElseThrow().eventId);
        assertTrue(locks.lockByEventId(id + 100).isEmpty());
        retired.saveAndFlush(new RetiredTransfer("r" + id));
        assertTrue(retired.existsById("r" + id));
    }
}
