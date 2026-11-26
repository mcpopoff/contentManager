package org.example.contentManager.repository;

import org.example.contentManager.entity.Podcast;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PodcastRepository extends JpaRepository<Podcast, Long> {

    @Query("SELECT p FROM Podcast p LEFT JOIN FETCH p.episodes WHERE p.id = :id")
    Optional<Podcast> findWithEpisodesById(@Param("id") Long id);
}
