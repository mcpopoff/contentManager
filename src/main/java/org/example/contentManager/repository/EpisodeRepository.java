package org.example.contentManager.repository;

import org.example.contentManager.entity.Episode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EpisodeRepository extends JpaRepository<Episode, Long> {

    List<Episode> findAllByPodcastIdOrderByEpisodeNumberAsc(Long podcastId);

    @Modifying
    @Query(value = "INSERT INTO episodes (id, podcast_id, episode_number, title, audio_url, duration_seconds) " +
            "VALUES (:id, :podcastId, :episodeNumber, :title, :audioUrl, :durationSeconds) " +
            "ON CONFLICT (id) DO UPDATE SET " +
            "podcast_id = EXCLUDED.podcast_id, episode_number = EXCLUDED.episode_number, " +
            "title = EXCLUDED.title, audio_url = EXCLUDED.audio_url, duration_seconds = EXCLUDED.duration_seconds",
            nativeQuery = true)
    void upsertWithId(@Param("id") Long id,
                      @Param("podcastId") Long podcastId,
                      @Param("episodeNumber") Integer episodeNumber,
                      @Param("title") String title,
                      @Param("audioUrl") String audioUrl,
                      @Param("durationSeconds") Integer durationSeconds);
}
