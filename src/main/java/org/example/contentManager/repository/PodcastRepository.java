package org.example.contentManager.repository;

import org.example.contentManager.entity.Podcast;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PodcastRepository extends JpaRepository<Podcast, Long> {

    @EntityGraph(attributePaths = {"episodes"})
    Optional<Podcast> findWithEpisodesById(Long id);
}
