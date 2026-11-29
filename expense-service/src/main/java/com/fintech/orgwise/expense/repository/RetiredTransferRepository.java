package com.fintech.orgwise.expense.repository;

import com.fintech.orgwise.expense.entity.RetiredTransfer;
import org.springframework.data.jpa.repository.JpaRepository;

/** Storage for reverted transfer references. */
public interface RetiredTransferRepository extends JpaRepository<RetiredTransfer, String> {
}
