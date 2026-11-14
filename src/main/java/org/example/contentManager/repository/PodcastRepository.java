package org.example.contentManager.repository;

import org.example.contentManager.entity.Podcast;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PodcastRepository extends JpaRepository<Podcast, Long> {

    @Query("SELECT p FROM Podcast p LEFT JOIN FETCH p.episodes WHERE p.id = :id")
    Optional<Podcast> findWithEpisodesById(@Param("id") Long id);

    @Modifying
    @Query(value = "INSERT INTO podcasts (id, title) " +
            "VALUES (:id, :title) " +
            "ON CONFLICT (id) DO UPDATE SET " +
            "title = EXCLUDED.title",
            nativeQuery = true)
    void upsertWithId(@Param("id") Long id, @Param("title") String title);
}
