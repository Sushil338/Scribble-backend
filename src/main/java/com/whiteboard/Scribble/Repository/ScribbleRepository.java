package com.whiteboard.Scribble.Repository;

import com.whiteboard.Scribble.Models.Scribble;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ScribbleRepository extends JpaRepository<Scribble, Long> {
    List<Scribble> findByTitleContainingIgnoreCase(String title);
    List<Scribble> findByOwnerId(Long ownerId);
    List<Scribble> findByCollaboratorsId(Long collaboratorId);

    @Query("""
            select distinct s from Scribble s
            left join s.collaborators c
            where s.owner.id = :userId or c.id = :userId
            """)
    List<Scribble> findAccessibleByUserId(Long userId);

    Optional<Scribble> findById(Long id);
    Optional<Scribble> findByRoomCode(String roomCode);
}
