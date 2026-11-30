package com.fintech.orgwise.expense.support;

import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.common.security.JwtPrincipal;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

public final class Fixtures {
    public static final String SECRET = "dGVzdC1vbmx5LXNlY3JldC1mb3ItZXhwZW5zZS1zZXJ2aWNlLXRlc3RzISEhIQ==";
    public static final JwtPrincipal ANA = new JwtPrincipal(7L, "ana", "ASSOCIATE");
    public static final JwtPrincipal FINANCE = new JwtPrincipal(2L, "finance", "FINANCE_HEAD");
    public static final JwtPrincipal OPS = new JwtPrincipal(3L, "ops", "OPERATIONS_HEAD");
    public static final JwtPrincipal PRES = new JwtPrincipal(4L, "pres", "PRESIDENT");

    private Fixtures() {
    }

    public static BigDecimal money(String v) {
        return new BigDecimal(v);
    }

    /** Unsaved expense owned by ana. */
    public static ExpenseRequest expense(ExpenseType type, ExpenseStatus status, String amount) {
        ExpenseRequest e = new ExpenseRequest();
        e.requesterId = 7L;
        e.requesterUsername = "ana";
        e.requesterName = "Ana Reyes";
        e.type = type;
        e.status = status;
        e.amount = money(amount);
        e.description = "Venue";
        e.createdAt = LocalDateTime.now();
        if (type == ExpenseType.EVENT_EXPENSE) {
            e.eventId = 3L;
            e.level = e.amount.compareTo(money("5000")) < 0 ? ExpenseLevel.MINOR : ExpenseLevel.MAJOR;
            e.operationsStatus = ApprovalStatus.PENDING;
            e.presidentStatus = e.level == ExpenseLevel.MAJOR ? ApprovalStatus.PENDING : ApprovalStatus.NOT_REQUIRED;
        }
        return e;
    }

    public static String token(String user, String role, Long officerId) {
        return token(user, role, officerId, SECRET, 60_000);
    }

    public static String token(String user, String role, Long officerId, String secret, long ttlMillis) {
        JwtBuilder b = Jwts.builder().setSubject(user)
                .setExpiration(new Date(System.currentTimeMillis() + ttlMillis))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret)), SignatureAlgorithm.HS256);
        if (role != null) {
            b.claim("role", role);
        }
        if (officerId != null) {
            b.claim("officerId", officerId);
        }
        return b.compact();
    }

    public static String bearer(String user, String role, Long officerId) {
        return "Bearer " + token(user, role, officerId);
    }
}
