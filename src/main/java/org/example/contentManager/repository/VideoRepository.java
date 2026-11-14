package org.example.contentManager.repository;

import org.example.contentManager.entity.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface VideoRepository extends JpaRepository<Video, Long> {

    @Modifying
    @Query(value = "INSERT INTO videos (id, title, url, duration_seconds) " +
            "VALUES (:id, :title, :url, :durationSeconds) " +
            "ON CONFLICT (id) DO UPDATE SET " +
            "title = EXCLUDED.title, url = EXCLUDED.url, duration_seconds = EXCLUDED.duration_seconds",
            nativeQuery = true)
    void upsertWithId(@Param("id") Long id,
                      @Param("title") String title,
                      @Param("url") String url,
                      @Param("durationSeconds") Integer durationSeconds);
}
