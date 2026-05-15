package com.whiteboard.Scribble.Repository;

import com.whiteboard.Scribble.Models.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByRoomCode(String roomCode);

    @Query("""
            select distinct r from Room r
            left join r.members m
            where r.owner.id = :userId or m.id = :userId
            """)
    List<Room> findAccessibleByUserId(Long userId);
}
