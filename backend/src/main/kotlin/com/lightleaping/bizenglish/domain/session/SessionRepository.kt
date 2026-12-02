package com.lightleaping.bizenglish.domain.session

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface SessionRepository : JpaRepository<Session, Long> {
    
    @Query("SELECT s FROM Session s WHERE s.userId = :userId AND s.status = 'active' ORDER BY s.createdAt DESC")
    fun findActiveSessionByUserId(@Param("userId") userId: Long): Session?
    
    @Query("SELECT s FROM Session s WHERE s.userId = :userId ORDER BY s.createdAt DESC")
    fun findAllByUserId(@Param("userId") userId: Long): List<Session>
    
    fun findByUserIdOrderByCreatedAtDesc(userId: Long): List<Session>
    
    fun findByStatus(status: String): List<Session>
    
    fun findByMode(mode: String): List<Session>
    
    fun findByUserIdAndScenarioId(userId: Long, scenarioId: Long): List<Session>
}

@Repository
interface SessionTurnRepository : JpaRepository<SessionTurn, Long> {
    
    @Query("SELECT st FROM SessionTurn st WHERE st.sessionId = :sessionId ORDER BY st.createdAt ASC")
    fun findBySessionId(@Param("sessionId") sessionId: Long): List<SessionTurn>
    
    fun findBySessionIdOrderByTurnNumberAsc(sessionId: Long): List<SessionTurn>
    
    fun findBySessionIdOrderByCreatedAtAsc(sessionId: Long): List<SessionTurn>
    
    fun countBySessionId(sessionId: Long): Long
}
