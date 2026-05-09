package com.whiteboard.Scribble.Models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "scribbles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Scribble {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 100, nullable = false)
    private String title;

    @Column(unique = true)
    private String roomCode;

    @ManyToOne
    @JoinColumn(name = "owner_id")
    private User owner;

    @ManyToMany
    @JoinTable(
            name = "scribble_collaborators",
            joinColumns = @JoinColumn(name = "scribble_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> collaborators = new HashSet<>();

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String canvasData;
}
