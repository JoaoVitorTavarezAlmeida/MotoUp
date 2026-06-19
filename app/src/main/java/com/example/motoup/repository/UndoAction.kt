package com.example.motoup.repository

import com.example.motoup.model.TransactionEntity

sealed interface UndoAction {
    data class CreatedTransaction(val transactionId: Long) : UndoAction
    data class UpdatedTransaction(val previous: TransactionEntity) : UndoAction
    data class DeletedTransaction(val previous: TransactionEntity) : UndoAction
}
